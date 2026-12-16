package minimarket.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import minimarket.db.Database;
import minimarket.db.Sql;
import minimarket.model.Produk;

/**
 * Query tabel produk (data master barang).
 *
 * Semua perintah SQL diambil dari {@link Sql}; kelas ini hanya mengisi
 * parameter, menjalankan, dan mengubah hasil ResultSet menjadi objek Produk.
 */
public class ProdukDAO {

    /** Cari satu produk berdasarkan kode persis. Null kalau tidak ada. */
    public Produk cariKode(String kode) throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(Sql.PRODUK_CARI_KODE)) {
            ps.setString(1, kode.strip());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /**
     * Cari produk berdasarkan potongan nama (tidak peka huruf besar/kecil),
     * diurutkan menurut nama, maksimal {@code batas} hasil.
     */
    public List<Produk> cariNama(String kata, int batas) throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(Sql.PRODUK_CARI_NAMA)) {
            ps.setString(1, "%" + kata.strip().toLowerCase() + "%");
            ps.setInt(2, batas);
            try (ResultSet rs = ps.executeQuery()) {
                List<Produk> hasil = new ArrayList<>();
                while (rs.next()) {
                    hasil.add(map(rs));
                }
                return hasil;
            }
        }
    }

    /** Ambil semua produk, diurutkan per kategori lalu nama. */
    public List<Produk> semua() throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(Sql.PRODUK_SEMUA);
             ResultSet rs = ps.executeQuery()) {
            List<Produk> hasil = new ArrayList<>();
            while (rs.next()) {
                hasil.add(map(rs));
            }
            return hasil;
        }
    }

    /**
     * Kurangi stok produk sebanyak qty, TAPI hanya kalau stok mencukupi.
     * Dipakai di dalam transaksi database saat menyimpan penjualan
     * (lihat TransaksiDAO.simpan). Kalau update tidak mengubah baris apa pun
     * (stok kurang), lempar SQLException supaya transaksi di-rollback.
     */
    public void kurangiStok(Connection c, String kode, int qty) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(Sql.PRODUK_KURANGI_STOK)) {
            ps.setInt(1, qty);
            ps.setString(2, kode);
            ps.setInt(3, qty);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Stok tidak cukup untuk produk " + kode
                        + " (diminta " + qty + ").");
            }
        }
    }

    /**
     * Tambah produk baru. Kode TIDAK lagi diketik pengguna: model produk
     * dikirim dengan kode kosong, lalu:
     *
     *   1. baris disisipkan dengan kode sementara (kolom kode wajib unik),
     *   2. database menerbitkan kolom id otomatis,
     *   3. kode final dibentuk dari id itu (mis. "P0142") dan disimpan balik.
     *
     * Kalau pemanggil mengisi kode sendiri (mis. impor data), kode itu dipakai
     * apa adanya dan tidak ditimpa.
     *
     * @return kode produk yang akhirnya tersimpan
     */
    public String tambah(Produk p) throws SQLException {
        boolean kodeOtomatis = p.kode() == null || p.kode().isBlank();
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(Sql.PRODUK_TAMBAH,
                     Statement.RETURN_GENERATED_KEYS)) {
            isiKolom(ps, p, kodeOtomatis);
            ps.executeUpdate();
            if (!kodeOtomatis) {
                return p.kode();                  // kode dari pemanggil dipakai apa adanya
            }
            long id;
            try (ResultSet kunci = ps.getGeneratedKeys()) {
                if (!kunci.next()) {
                    throw new SQLException("Database tidak memberi nomor id produk baru.");
                }
                id = kunci.getLong(1);
            }
            String kode = String.format("P%04d", id);   // P0001, P0002, ...
            try (PreparedStatement up = c.prepareStatement(Sql.PRODUK_SET_KODE)) {
                up.setString(1, kode);
                up.setLong(2, id);
                up.executeUpdate();
            }
            return kode;
        }
    }

    /**
     * Daftar kategori yang sudah ada di tabel produk, untuk mengisi dropdown
     * di form (pengguna memilih, tidak mengetik).
     */
    public List<String> daftarKategori() throws SQLException {
        return daftarKolom(Sql.PRODUK_KATEGORI);
    }

    /**
     * Daftar satuan yang sudah ada di tabel produk (pcs, botol, kg, ...),
     * untuk mengisi dropdown di form.
     */
    public List<String> daftarSatuan() throws SQLException {
        return daftarKolom(Sql.PRODUK_SATUAN);
    }

    /**
     * Jalankan query "SELECT DISTINCT satu kolom" lalu kumpulkan hasilnya jadi
     * daftar teks. Dipakai untuk isi dropdown kategori dan satuan.
     */
    private List<String> daftarKolom(String sql) throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<String> hasil = new ArrayList<>();
            while (rs.next()) {
                hasil.add(rs.getString(1));
            }
            return hasil;
        }
    }

    /**
     * Ubah data produk berdasarkan kodenya (kode tidak ikut berubah).
     * Mengembalikan false kalau tidak ada baris dengan kode tersebut.
     */
    public boolean ubah(Produk p) throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(Sql.PRODUK_UBAH)) {
            // Urutan parameter mengikuti Sql.PRODUK_UBAH: nama..stok, lalu kode.
            ps.setString(1, p.nama());
            ps.setString(2, p.kategori());
            ps.setString(3, p.satuan());
            ps.setInt(4, p.hargaBeli());
            ps.setInt(5, p.hargaJual());
            ps.setInt(6, p.stok());
            ps.setString(7, p.kode());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Hapus produk berdasarkan kode. Mengembalikan false kalau produk tidak ada.
     * Riwayat penjualan tidak terpengaruh karena transaksi_detail menyimpan
     * salinan nama/harga saat transaksi dibuat.
     */
    public boolean hapus(String kode) throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(Sql.PRODUK_HAPUS)) {
            ps.setString(1, kode);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Isi 7 parameter INSERT produk sesuai urutan kolom di Sql.PRODUK_TAMBAH.
     * Kalau kodeOtomatis = true, kolom kode diisi nilai sementara yang unik;
     * kode final dipasang belakangan setelah database menerbitkan id.
     */
    private void isiKolom(PreparedStatement ps, Produk p, boolean kodeOtomatis) throws SQLException {
        ps.setString(1, kodeOtomatis ? kodeSementara() : p.kode());
        ps.setString(2, p.nama());
        ps.setString(3, p.kategori());
        ps.setString(4, p.satuan());
        ps.setInt(5, p.hargaBeli());
        ps.setInt(6, p.hargaJual());
        ps.setInt(7, p.stok());
    }

    /**
     * Kode sementara sebelum kode final dibuat. Harus unik dan maksimal 20
     * karakter (panjang kolom kode); dipakai hanya dalam hitungan milidetik,
     * jadi cukup memakai waktu sistem.
     */
    private String kodeSementara() {
        return "TMP" + (System.nanoTime() % 1_000_000_000_000L);
    }

    /** Ubah satu baris ResultSet menjadi objek Produk (pemetaan kolom). */
    private Produk map(ResultSet rs) throws SQLException {
        return new Produk(
                rs.getString("kode"),
                rs.getString("nama"),
                rs.getString("kategori"),
                rs.getString("satuan"),
                rs.getInt("harga_beli"),
                rs.getInt("harga_jual"),
                rs.getInt("stok"));
    }
}
