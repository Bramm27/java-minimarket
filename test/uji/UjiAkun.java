package uji;

import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import minimarket.dao.PenggunaDAO;
import minimarket.db.Database;
import minimarket.db.Sql;
import minimarket.model.Pengguna;

/**
 * Uji akun & login (tabel pengguna) tanpa GUI.
 *
 * Jalankan: java -cp "lib/*:out" uji.UjiAkun
 *
 * Memakai username berawalan "uji-" dan menghapusnya sendiri di akhir (lewat
 * Sql.UJI_PENGGUNA_HAPUS, yang khusus dipakai berkas uji), jadi aman dijalankan
 * di database yang dipakai.
 * Exit code 0 kalau semua kasus lulus.
 */
public final class UjiAkun {

    private static final String AWALAN = "uji-";
    private static final String SANDI = "rahasia123";

    private static int lulus;
    private static final List<String> gagal = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        Database.init();
        PenggunaDAO dao = new PenggunaDAO();
        bersihkan();

        // ---- 1. AKUN OWNER AWAL ADA DAN BISA LOGIN ----
        PenggunaDAO.HasilMasuk owner = dao.masuk("owner", "owner123");
        cek("owner bawaan bisa login", owner.pengguna() != null
                && owner.pengguna().owner(), "pesan=" + owner.pesan());

        // ---- 2. SANDI SALAH DITOLAK ----
        PenggunaDAO.HasilMasuk salah = dao.masuk("owner", "sandi-asal");
        cek("sandi salah ditolak", salah.pengguna() == null, "malah masuk");
        cek("pesan sandi salah tidak membocorkan username",
                salah.pesan().toLowerCase().contains("username atau sandi salah"),
                "pesan=" + salah.pesan());

        // ---- 3. USERNAME TIDAK DIKENAL DITOLAK ----
        PenggunaDAO.HasilMasuk hantu = dao.masuk("tidak-ada-user", SANDI);
        cek("username tak dikenal ditolak", hantu.pengguna() == null, "malah masuk");
        cek("pesan username tak dikenal sama dengan sandi salah",
                hantu.pesan().equals(salah.pesan()), "pesan=" + hantu.pesan());

        // ---- 4. TAMBAH KASIR LALU BISA LOGIN ----
        String userKasir = AWALAN + "kasir";
        Pengguna kasir = dao.tambah(userKasir, "Kasir Uji", Pengguna.KASIR, SANDI);
        cek("tambah kasir -> peran kasir", kasir.peran().equals(Pengguna.KASIR), kasir.peran());
        PenggunaDAO.HasilMasuk masukKasir = dao.masuk(userKasir, SANDI);
        cek("kasir baru bisa login", masukKasir.pengguna() != null
                && !masukKasir.pengguna().owner(), "pesan=" + masukKasir.pesan());

        // ---- 5. SANDI DISIMPAN SEBAGAI HASH, BUKAN TEKS ASLI ----
        String hash = hashDari(userKasir);
        cek("sandi disimpan sebagai hash pbkdf2",
                hash != null && hash.startsWith("pbkdf2$"), "hash=" + hash);
        cek("sandi asli tidak ada di kolom hash",
                hash != null && !hash.contains(SANDI), "hash memuat sandi asli");

        // ---- 6. TIDAK BISA MENAMBAH OWNER BARU ----
        boolean ditolak = false;
        try {
            dao.tambah(AWALAN + "ownerkedua", "Owner Palsu", Pengguna.OWNER, SANDI);
        } catch (IllegalArgumentException ex) {
            ditolak = true;
        }
        cek("menambah owner ditolak", ditolak, "owner baru malah dibuat");

        // ---- 6b. USERNAME & NAMA TIDAK BOLEH BERISI ANGKA ----
        boolean userAngkaDitolak = false;
        String pesanUserAngka = "";
        try {
            dao.tambah(AWALAN + "kasir1", "Kasir Angka", Pengguna.KASIR, SANDI);
        } catch (IllegalArgumentException ex) {
            userAngkaDitolak = true;
            pesanUserAngka = ex.getMessage();
        }
        cek("username berangka ditolak", userAngkaDitolak, "username berangka diterima");
        cek("pesan username berangka jelas",
                pesanUserAngka.toLowerCase().contains("angka"), "pesan=" + pesanUserAngka);

        boolean namaAngkaDitolak = false;
        String pesanNamaAngka = "";
        try {
            dao.tambah(AWALAN + "kasirnama", "Kasir 2", Pengguna.KASIR, SANDI);
        } catch (IllegalArgumentException ex) {
            namaAngkaDitolak = true;
            pesanNamaAngka = ex.getMessage();
        }
        cek("nama lengkap berangka ditolak", namaAngkaDitolak, "nama berangka diterima");
        cek("pesan nama berangka jelas",
                pesanNamaAngka.toLowerCase().contains("angka"), "pesan=" + pesanNamaAngka);

        boolean ubahAngkaDitolak = false;
        try {
            dao.ubah(kasir.id(), AWALAN + "kasir9", "Kasir Uji");
        } catch (IllegalArgumentException ex) {
            ubahAngkaDitolak = true;
        }
        cek("ubah ke username berangka ditolak", ubahAngkaDitolak, "ubah diterima");

        boolean ubahNamaAngkaDitolak = false;
        try {
            dao.ubah(kasir.id(), AWALAN + "kasir", "Kasir Uji 3");
        } catch (IllegalArgumentException ex) {
            ubahNamaAngkaDitolak = true;
        }
        cek("ubah ke nama berangka ditolak", ubahNamaAngkaDitolak, "ubah diterima");
        cek("nama lama tetap dipakai setelah ubah ditolak",
                "Kasir Uji".equals(dao.masuk(userKasir, SANDI).pengguna().nama()),
                "nama berubah walau ditolak");

        // ---- 7. USERNAME KEMBAR DITOLAK DENGAN PESAN RAMAH ----
        boolean kembar = false;
        String pesanKembar = "";
        try {
            dao.tambah(userKasir, "Kasir Kembar", Pengguna.KASIR, SANDI);
        } catch (SQLException ex) {
            kembar = true;
            pesanKembar = Sql.pesanRamah(ex);
        }
        cek("username kembar ditolak", kembar, "tidak ada exception");
        cek("pesan username kembar ramah",
                pesanKembar.toLowerCase().contains("sudah ada"), "pesan=" + pesanKembar);

        // ---- 8. SANDI TERLALU PENDEK DITOLAK ----
        boolean pendekDitolak = false;
        try {
            dao.tambah(AWALAN + "pendek", "Sandi Pendek", Pengguna.KASIR, "123");
        } catch (IllegalArgumentException ex) {
            pendekDitolak = true;
        }
        cek("sandi kurang dari 6 karakter ditolak", pendekDitolak, "sandi pendek diterima");

        // ---- 9. GANTI SANDI ----
        dao.gantiSandi(kasir.id(), "sandibaru99");
        cek("sandi lama tidak berlaku setelah diganti",
                dao.masuk(userKasir, SANDI).pengguna() == null, "sandi lama masih bisa");
        cek("sandi baru berlaku",
                dao.masuk(userKasir, "sandibaru99").pengguna() != null, "sandi baru gagal");

        // ---- 10. UBAH USERNAME & NAMA ----
        String userBaru = AWALAN + "kasir-baru";
        dao.ubah(kasir.id(), userBaru, "Kasir Uji Diubah");
        PenggunaDAO.HasilMasuk setelahUbah = dao.masuk(userBaru, "sandibaru99");
        cek("login memakai username baru",
                setelahUbah.pengguna() != null
                        && setelahUbah.pengguna().nama().equals("Kasir Uji Diubah"),
                "pesan=" + setelahUbah.pesan());

        // ---- 11. NONAKTIFKAN LALU AKTIFKAN LAGI ----
        dao.setAktif(kasir.id(), false);
        PenggunaDAO.HasilMasuk nonaktif = dao.masuk(userBaru, "sandibaru99");
        cek("akun nonaktif tidak bisa login", nonaktif.pengguna() == null, "malah masuk");
        cek("pesan akun nonaktif menyebut hubungi owner",
                nonaktif.pesan().toLowerCase().contains("dinonaktifkan"),
                "pesan=" + nonaktif.pesan());
        dao.setAktif(kasir.id(), true);
        cek("akun aktif lagi bisa login",
                dao.masuk(userBaru, "sandibaru99").pengguna() != null, "gagal login");

        // ---- 12. OWNER AKTIF SELALU MINIMAL SATU ----
        cek("jumlah owner aktif >= 1", dao.hitungOwnerAktif() >= 1,
                "owner aktif=" + dao.hitungOwnerAktif());

        // ---- 13. TIDAK ADA OPERASI HAPUS AKUN DI DAO ----
        boolean adaHapus = false;
        for (Method m : PenggunaDAO.class.getDeclaredMethods()) {
            String n = m.getName().toLowerCase();
            if (n.equals("hapus") || n.equals("delete")) {
                adaHapus = true;
            }
        }
        cek("PenggunaDAO tidak punya method hapus akun", !adaHapus, "ada method hapus");

        // ---- 14. BERSIH-BERSIH: jumlah akun kembali seperti semula ----
        int sebelum = dao.hitungSemua();
        bersihkan();
        int sesudah = dao.hitungSemua();
        cek("tidak ada sisa akun uji", sesudah == sebelum - 1,
                "sebelum=" + sebelum + " sesudah=" + sesudah);

        System.out.println("\n=== RINGKASAN: " + lulus + " lulus, " + gagal.size() + " gagal ===");
        for (String g : gagal) {
            System.out.println("GAGAL: " + g);
        }
        System.exit(gagal.isEmpty() ? 0 : 1);
    }

    /** Baca kolom sandi_hash satu akun (untuk membuktikan yang disimpan hash). */
    private static String hashDari(String username) throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(Sql.PENGGUNA_CARI_USERNAME)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("sandi_hash") : null;
            }
        }
    }

    /** Hapus akun percobaan berawalan "uji-" (hanya dipakai berkas uji). */
    private static void bersihkan() throws SQLException {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(Sql.UJI_PENGGUNA_HAPUS)) {
            ps.setString(1, AWALAN + "%");
            ps.executeUpdate();
        }
    }

    /** Catat hasil satu kasus uji. */
    private static void cek(String nama, boolean kondisi, String detail) {
        if (kondisi) {
            lulus++;
            System.out.println("[OK]    " + nama);
        } else {
            gagal.add(nama + " -> " + detail);
            System.out.println("[GAGAL] " + nama + " -> " + detail);
        }
    }
}