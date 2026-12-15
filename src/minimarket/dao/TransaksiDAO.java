package minimarket.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import minimarket.db.Database;
import minimarket.db.Sql;
import minimarket.model.ItemKeranjang;
import minimarket.model.Transaksi;

/**
 * Simpan transaksi + rincian, dan baca riwayat dari database.
 * Semua perintah SQL diambil dari {@link Sql}.
 */
public class TransaksiDAO {

    /** Dipakai untuk memotong stok produk di dalam transaksi simpan. */
    private final ProdukDAO produkDAO = new ProdukDAO();

    /**
     * Simpan transaksi, rincian item, dan potong stok dalam SATU transaksi
     * database. Kalau salah satu langkah gagal, semuanya dibatalkan (rollback)
     * sehingga tidak ada transaksi/setengah data yang tersimpan.
     *
     * Urutan kerja:
     *   1. validasi input (ada item, uang bayar cukup),
     *   2. INSERT header transaksi, ambil id otomatisnya,
     *   3. INSERT semua rincian item (batch),
     *   4. kurangi stok tiap produk; kalau stok kurang -> SQLException,
     *   5. commit.
     *
     * @return id transaksi yang baru dibuat
     */
    public long simpan(Transaksi trx, List<ItemKeranjang> items) throws SQLException {
        // 1) Validasi awal sebelum menyentuh database.
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Transaksi tanpa item tidak bisa disimpan.");
        }
        if (trx.bayar() < trx.total()) {
            throw new IllegalArgumentException("Uang bayar kurang dari total: bayar " + trx.bayar()
                    + " < total " + trx.total() + ".");
        }
        String sqlTrx = Sql.TRX_SIMPAN;
        String sqlDetail = Sql.TRX_DETAIL_SIMPAN;

        try (Connection c = Database.connect()) {
            c.setAutoCommit(false);              // mulai mode transaksi manual
            try {
                // 2) Simpan header; ambil id hasil auto-increment.
                long id;
                try (PreparedStatement ps = c.prepareStatement(sqlTrx, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, trx.noStruk());
                    ps.setTimestamp(2, Timestamp.valueOf(trx.waktu()));
                    ps.setString(3, trx.kasir());
                    ps.setString(4, trx.metodeBayar());
                    ps.setInt(5, trx.subtotal());
                    ps.setInt(6, trx.diskon());
                    ps.setInt(7, trx.total());
                    ps.setInt(8, trx.bayar());
                    ps.setInt(9, trx.kembali());
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        rs.next();
                        id = rs.getLong(1);
                    }
                }
                // 3) Simpan semua rincian item sekaligus (batch).
                try (PreparedStatement ps = c.prepareStatement(sqlDetail)) {
                    for (ItemKeranjang it : items) {
                        ps.setLong(1, id);
                        ps.setString(2, it.kode());
                        ps.setString(3, it.nama());
                        ps.setInt(4, it.harga());
                        ps.setInt(5, it.qty());
                        ps.setInt(6, it.subtotal());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                // 4) Potong stok tiap item (lempar error kalau stok kurang).
                for (ItemKeranjang it : items) {
                    produkDAO.kurangiStok(c, it.kode(), it.qty());
                }
                // 5) Semua berhasil -> simpan permanen.
                c.commit();
                trx.setId(id);
                return id;
            } catch (SQLException e) {
                c.rollback();                    // ada yang gagal -> batalkan semua
                throw e;
            } finally {
                c.setAutoCommit(true);           // kembalikan mode normal
            }
        }
    }

    /**
     * Riwayat transaksi, opsional difilter rentang tanggal [dari, sampai] dan
     * kata kunci nomor struk/nama kasir. Klausa filter ditambahkan dinamis
     * hanya bila nilainya diisi, lalu diurutkan terbaru dulu.
     */
    public List<Transaksi> riwayat(LocalDate dari, LocalDate sampai, String cari) throws SQLException {
        // Susun SQL: dasar + filter yang dipakai + urutan.
        StringBuilder sql = new StringBuilder(Sql.TRX_RIWAYAT_DASAR);
        if (dari != null) {
            sql.append(Sql.TRX_RIWAYAT_FILTER_DARI);
        }
        if (sampai != null) {
            sql.append(Sql.TRX_RIWAYAT_FILTER_SAMPAI);
        }
        if (cari != null && !cari.isBlank()) {
            sql.append(Sql.TRX_RIWAYAT_FILTER_CARI);
        }
        sql.append(Sql.TRX_RIWAYAT_URUT);

        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            // Isi parameter sesuai filter yang tadi dipasang (urutan harus sama).
            int i = 1;
            // rentang mencakup seluruh hari 'dari' sampai 'sampai' (batas atas +1 hari)
            if (dari != null) {
                ps.setTimestamp(i++, Timestamp.valueOf(dari.atStartOfDay()));
            }
            if (sampai != null) {
                ps.setTimestamp(i++, Timestamp.valueOf(sampai.plusDays(1).atStartOfDay()));
            }
            if (cari != null && !cari.isBlank()) {
                ps.setString(i++, "%" + cari.strip().toLowerCase() + "%");
                ps.setString(i++, "%" + cari.strip().toLowerCase() + "%");
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Transaksi> hasil = new ArrayList<>();
                while (rs.next()) {
                    Transaksi t = map(rs);
                    t.setJmlItem(rs.getInt("jml_item"));   // ringkasan dari subquery
                    t.setJmlQty(rs.getInt("jml_qty"));
                    hasil.add(t);
                }
                return hasil;
            }
        }
    }

    /** Ambil satu transaksi lengkap dengan rincian itemnya (untuk cetak ulang struk). */
    public Transaksi detail(long id) throws SQLException {
        String sql = Sql.TRX_DETAIL_BY_ID;
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;                 // id tidak ada
                }
                Transaksi t = map(rs);
                t.setItems(itemDari(c, id));     // lengkapi dengan rincian barang
                return t;
            }
        }
    }

    /** Baca semua baris rincian (transaksi_detail) untuk satu transaksi. */
    private List<Transaksi.ItemStruk> itemDari(Connection c, long id) throws SQLException {
        String sql = Sql.TRX_ITEM_BY_ID;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                List<Transaksi.ItemStruk> items = new ArrayList<>();
                while (rs.next()) {
                    items.add(new Transaksi.ItemStruk(
                            rs.getString("kode"),
                            rs.getString("nama"),
                            rs.getInt("harga"),
                            rs.getInt("qty"),
                            rs.getInt("subtotal")));
                }
                return items;
            }
        }
    }

    /**
     * Nomor struk berikutnya: TRX-yyyyMMdd-0001 (reset tiap hari).
     * Dihitung dari jumlah transaksi hari itu + 1.
     */
    public String nomorStrukBaru(LocalDateTime waktu) throws SQLException {
        String prefix = "TRX-" + String.format("%tY%<tm%<td", waktu);   // mis. TRX-20261215
        String sql = Sql.TRX_HITUNG_NOMOR;
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, prefix + "-%");
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return prefix + "-" + String.format("%04d", rs.getInt(1) + 1);   // nomor urut 4 digit
            }
        }
    }

    /** Ubah satu baris ResultSet transaksi menjadi objek Transaksi (pemetaan kolom). */
    private Transaksi map(ResultSet rs) throws SQLException {
        Transaksi t = new Transaksi();
        t.setId(rs.getLong("id"));
        t.setNoStruk(rs.getString("no_struk"));
        t.setWaktu(rs.getTimestamp("waktu").toLocalDateTime());
        t.setKasir(rs.getString("kasir"));
        t.setMetodeBayar(rs.getString("metode_bayar"));
        t.setSubtotal(rs.getInt("subtotal"));
        t.setDiskon(rs.getInt("diskon"));
        t.setTotal(rs.getInt("total"));
        t.setBayar(rs.getInt("bayar"));
        t.setKembali(rs.getInt("kembali"));
        return t;
    }
}
