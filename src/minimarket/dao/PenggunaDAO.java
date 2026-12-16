package minimarket.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import minimarket.db.Database;
import minimarket.db.Sql;
import minimarket.model.Pengguna;
import minimarket.util.Sandi;

/**
 * Query tabel pengguna: login, daftar akun, tambah/ubah akun, ganti sandi, dan
 * aktif/nonaktif.
 *
 * Aturan yang ditegakkan di sini (bukan hanya di tampilan), supaya tidak bisa
 * dilewati kalau nanti ada pemanggil lain:
 *   - sandi selalu disimpan sebagai hash (util/Sandi), tidak pernah teks asli;
 *   - akun baru dari aplikasi hanya boleh berperan "kasir" (owner tidak bisa
 *     menambah owner lain); akun owner pertama hanya ditanam Database saat
 *     tabel masih kosong;
 *   - tidak ada operasi hapus akun - akun hanya dinonaktifkan.
 */
public class PenggunaDAO {

    /**
     * Hasil percobaan login.
     *
     * @param pengguna akun yang berhasil masuk, atau null kalau gagal
     * @param pesan    alasan kegagalan yang aman ditampilkan (kosong kalau sukses)
     */
    public record HasilMasuk(Pengguna pengguna, String pesan) {
    }

    /**
     * Periksa username + sandi.
     *
     * Pesan kegagalan sengaja tidak membedakan "username tidak ada" dan "sandi
     * salah" - keduanya "Username atau sandi salah" supaya tidak membocorkan
     * daftar username yang valid. Khusus akun nonaktif, pesannya dibedakan
     * karena pengguna sah perlu tahu harus menghubungi owner.
     */
    public HasilMasuk masuk(String username, String sandi) throws SQLException {
        String user = username == null ? "" : username.strip();
        if (user.isEmpty() || sandi == null || sandi.isEmpty()) {
            return new HasilMasuk(null, "Username dan sandi wajib diisi.");
        }
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(Sql.PENGGUNA_CARI_USERNAME)) {
            ps.setString(1, user);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return new HasilMasuk(null, "Username atau sandi salah.");
                }
                boolean aktif = rs.getBoolean("aktif");
                String hash = rs.getString("sandi_hash");
                if (!Sandi.cocok(sandi, hash)) {
                    return new HasilMasuk(null, "Username atau sandi salah.");
                }
                if (!aktif) {
                    return new HasilMasuk(null, "Akun ini dinonaktifkan. Hubungi owner toko.");
                }
                return new HasilMasuk(peta(rs), "");
            }
        }
    }

    /** Semua akun (owner dulu), untuk tabel di tab Data User. */
    public List<Pengguna> semua() throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(Sql.PENGGUNA_SEMUA);
             ResultSet rs = ps.executeQuery()) {
            List<Pengguna> hasil = new ArrayList<>();
            while (rs.next()) {
                hasil.add(peta(rs));
            }
            return hasil;
        }
    }

    /**
     * Tambah akun kasir baru.
     *
     * @throws IllegalArgumentException kalau peran bukan "kasir" atau sandi tidak sah
     * @throws SQLException             kalau username sudah dipakai (pesan ramah dari Sql)
     */
    public Pengguna tambah(String username, String nama, String peran, String sandi)
            throws SQLException {
        String periksaSandi = Sandi.periksa(sandi);
        if (periksaSandi != null) {
            throw new IllegalArgumentException(periksaSandi);
        }
        if (!Pengguna.KASIR.equals(peran)) {
            throw new IllegalArgumentException("Akun baru hanya boleh berperan kasir.");
        }
        return simpan(username, nama, peran, sandi);
    }

    /**
     * Tanam akun owner pertama. HANYA dipakai Database saat tabel pengguna masih
     * kosong, karena aplikasi sendiri tidak boleh membuat owner baru.
     */
    public void tanamOwnerAwal(String username, String nama, String sandi) throws SQLException {
        String periksaSandi = Sandi.periksa(sandi);
        if (periksaSandi != null) {
            throw new IllegalArgumentException(periksaSandi);
        }
        simpan(username, nama, Pengguna.OWNER, sandi);
    }

    /** Insert satu akun (dipakai tambah() dan tanamOwnerAwal()). */
    private Pengguna simpan(String username, String nama, String peran, String sandi)
            throws SQLException {
        String salahUser = Pengguna.periksaUsername(username);
        if (salahUser != null) {
            throw new IllegalArgumentException(salahUser);
        }
        String salahNama = Pengguna.periksaNama(nama);
        if (salahNama != null) {
            throw new IllegalArgumentException(salahNama);
        }
        String user = username.strip();
        String namaBersih = nama.strip();
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(Sql.PENGGUNA_TAMBAH,
                     new String[]{"id"})) {
            ps.setString(1, user);
            ps.setString(2, namaBersih);
            ps.setString(3, peran);
            ps.setString(4, Sandi.hash(sandi));
            ps.setBoolean(5, true);
            ps.setTimestamp(6, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();
            long id = 0;
            try (ResultSet kunci = ps.getGeneratedKeys()) {
                if (kunci.next()) {
                    id = kunci.getLong(1);
                }
            }
            return new Pengguna(id, user, namaBersih, peran, true);
        }
    }

    /**
     * Ubah username & nama akun. Aturan username/nama diperiksa lagi di sini
     * (bukan hanya di form) supaya tidak bisa dilewati dari jalur lain.
     *
     * @return false kalau akun sudah tidak ada (mis. dihapus manual di database)
     * @throws IllegalArgumentException kalau username/nama melanggar aturan
     */
    public boolean ubah(long id, String username, String nama) throws SQLException {
        String salahUser = Pengguna.periksaUsername(username);
        if (salahUser != null) {
            throw new IllegalArgumentException(salahUser);
        }
        String salahNama = Pengguna.periksaNama(nama);
        if (salahNama != null) {
            throw new IllegalArgumentException(salahNama);
        }
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(Sql.PENGGUNA_UBAH)) {
            ps.setString(1, username.strip());
            ps.setString(2, nama.strip());
            ps.setLong(3, id);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Ganti sandi satu akun (dipakai owner saat mengubah akun sendiri / mereset
     * sandi kasir).
     *
     * @throws IllegalArgumentException kalau sandi baru tidak memenuhi aturan
     */
    public boolean gantiSandi(long id, String sandiBaru) throws SQLException {
        String periksa = Sandi.periksa(sandiBaru);
        if (periksa != null) {
            throw new IllegalArgumentException(periksa);
        }
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(Sql.PENGGUNA_GANTI_SANDI)) {
            ps.setString(1, Sandi.hash(sandiBaru));
            ps.setLong(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    /** Aktifkan (true) atau nonaktifkan (false) sebuah akun. */
    public boolean setAktif(long id, boolean aktif) throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(Sql.PENGGUNA_SET_AKTIF)) {
            ps.setBoolean(1, aktif);
            ps.setLong(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    /** Jumlah owner yang masih aktif - penjaga agar owner terakhir tidak dinonaktifkan. */
    public int hitungOwnerAktif() throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(Sql.PENGGUNA_HITUNG_OWNER_AKTIF);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    /** Jumlah seluruh akun; dipakai Database untuk memutuskan apakah perlu menanam owner. */
    public int hitungSemua() throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(Sql.HITUNG_PENGGUNA);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    /** Ubah satu baris ResultSet menjadi objek Pengguna (tanpa hash sandi). */
    private Pengguna peta(ResultSet rs) throws SQLException {
        return new Pengguna(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("nama"),
                rs.getString("peran"),
                rs.getBoolean("aktif"));
    }
}