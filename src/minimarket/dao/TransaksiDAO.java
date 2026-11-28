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
import minimarket.model.ItemKeranjang;
import minimarket.model.Transaksi;

/** Simpan transaksi + rincian, dan baca riwayat dari database. */
public class TransaksiDAO {

    private final ProdukDAO produkDAO = new ProdukDAO();

    /**
     * Simpan transaksi, rincian item, dan potong stok dalam satu transaksi DB.
     * Kalau salah satu gagal, semuanya dibatalkan (rollback).
     *
     * @return id transaksi yang baru dibuat
     */
    public long simpan(Transaksi trx, List<ItemKeranjang> items) throws SQLException {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Transaksi tanpa item tidak bisa disimpan.");
        }
        if (trx.bayar() < trx.total()) {
            throw new IllegalArgumentException("Uang bayar kurang dari total: bayar " + trx.bayar()
                    + " < total " + trx.total() + ".");
        }
        String sqlTrx = """
            INSERT INTO transaksi
                (no_struk, waktu, kasir, metode_bayar, subtotal, diskon, total, bayar, kembali)
            VALUES (?,?,?,?,?,?,?,?,?)
            """;
        String sqlDetail = """
            INSERT INTO transaksi_detail (transaksi_id, kode, nama, harga, qty, subtotal)
            VALUES (?,?,?,?,?,?)
            """;

        try (Connection c = Database.connect()) {
            c.setAutoCommit(false);
            try {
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
                for (ItemKeranjang it : items) {
                    produkDAO.kurangiStok(c, it.kode(), it.qty());
                }
                c.commit();
                trx.setId(id);
                return id;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    /** Riwayat transaksi, opsional difilter rentang tanggal dan kata kunci no struk. */
    public List<Transaksi> riwayat(LocalDate dari, LocalDate sampai, String cari) throws SQLException {
        StringBuilder sql = new StringBuilder("""
            SELECT t.id, t.no_struk, t.waktu, t.kasir, t.metode_bayar, t.subtotal, t.diskon,
                   t.total, t.bayar, t.kembali,
                   (SELECT COUNT(*) FROM transaksi_detail d WHERE d.transaksi_id = t.id) AS jml_item,
                   (SELECT COALESCE(SUM(d.qty),0) FROM transaksi_detail d WHERE d.transaksi_id = t.id) AS jml_qty
            FROM transaksi t WHERE 1 = 1
            """);
        if (dari != null) {
            sql.append(" AND t.waktu >= ?");
        }
        if (sampai != null) {
            sql.append(" AND t.waktu < ?");
        }
        if (cari != null && !cari.isBlank()) {
            sql.append(" AND (LOWER(t.no_struk) LIKE ? OR LOWER(t.kasir) LIKE ?)");
        }
        sql.append(" ORDER BY t.waktu DESC, t.id DESC");

        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            int i = 1;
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
                    t.setJmlItem(rs.getInt("jml_item"));
                    t.setJmlQty(rs.getInt("jml_qty"));
                    hasil.add(t);
                }
                return hasil;
            }
        }
    }

    /** Ambil satu transaksi lengkap dengan rincian itemnya (untuk cetak ulang struk). */
    public Transaksi detail(long id) throws SQLException {
        String sql = """
            SELECT id, no_struk, waktu, kasir, metode_bayar, subtotal, diskon,
                   total, bayar, kembali
            FROM transaksi WHERE id = ?
            """;
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Transaksi t = map(rs);
                t.setItems(itemDari(c, id));
                return t;
            }
        }
    }

    private List<Transaksi.ItemStruk> itemDari(Connection c, long id) throws SQLException {
        String sql = """
            SELECT kode, nama, harga, qty, subtotal
            FROM transaksi_detail WHERE transaksi_id = ? ORDER BY id
            """;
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

    /** Nomor struk berikutnya: TRX-yyyyMMdd-0001 (reset tiap hari). */
    public String nomorStrukBaru(LocalDateTime waktu) throws SQLException {
        String prefix = "TRX-" + String.format("%tY%<tm%<td", waktu);
        String sql = "SELECT COUNT(*) FROM transaksi WHERE no_struk LIKE ?";
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, prefix + "-%");
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return prefix + "-" + String.format("%04d", rs.getInt(1) + 1);
            }
        }
    }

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
