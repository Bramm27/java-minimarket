package uji;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import minimarket.dao.ProdukDAO;
import minimarket.db.Database;
import minimarket.db.Sql;
import minimarket.model.Produk;

/**
 * Uji CRUD data master produk (tambah, ubah, hapus) + kode otomatis tanpa GUI.
 *
 * Jalankan: java -cp "lib/*:out" uji.UjiCrud
 *
 * Memakai nama produk berawalan "Uji " dan membersihkannya sendiri di akhir,
 * jadi aman dijalankan di database yang dipakai (tidak menyisakan data).
 * Jumlah produk dibandingkan SEBELUM vs SESUDAH, bukan angka mati, supaya uji
 * tetap sah walau pengguna sudah menambah produk sendiri.
 * Exit code 0 kalau semua kasus lulus.
 */
public final class UjiCrud {

    private static int lulus;
    private static final List<String> gagal = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        Database.init();
        ProdukDAO dao = new ProdukDAO();
        int jumlahAwal = dao.semua().size();

        // ---- 1. TAMBAH TANPA MENGETIK KODE (kode dibuat sistem) ----
        String kodeBaru = dao.tambah(new Produk("", "Uji Produk A", "UJI", "pcs", 1000, 1500, 10));
        cek("tambah produk -> kode dibuat sistem (P####)",
                kodeBaru != null && kodeBaru.matches("P\\d{4,}"), "kode=" + kodeBaru);
        Produk dibaca = dao.cariKode(kodeBaru);
        cek("tambah produk lalu terbaca",
                dibaca != null && dibaca.nama().equals("Uji Produk A")
                        && dibaca.hargaJual() == 1500 && dibaca.stok() == 10,
                "hasil=" + dibaca);

        // ---- 2. KODE UNIK: produk berikutnya dapat kode berbeda ----
        String kodeBaru2 = dao.tambah(new Produk("", "Uji Produk B", "UJI", "pcs", 0, 2500, 3));
        cek("kode otomatis berikutnya berbeda", !kodeBaru2.equals(kodeBaru),
                kodeBaru + " vs " + kodeBaru2);

        // ---- 3. KODE EKSPLISIT KEMBAR DITOLAK (jalur impor data) ----
        boolean ditolak = false;
        String pesan = "";
        try {
            dao.tambah(new Produk(kodeBaru, "Duplikat", "UJI", "pcs", 0, 1, 0));
        } catch (SQLException ex) {
            ditolak = true;
            pesan = Sql.pesanRamah(ex);
        }
        cek("kode eksplisit kembar ditolak database", ditolak, "tidak ada exception");
        cek("pesan kembar ramah (bukan stacktrace)",
                pesan.toLowerCase().contains("sudah ada") || pesan.toLowerCase().contains("duplicate"),
                "pesan: " + pesan);

        // ---- 4. UBAH ----
        Produk ubahan = new Produk(kodeBaru, "Uji Produk Diubah", "UJI2", "botol", 2000, 2750, 42);
        boolean terubah = dao.ubah(ubahan);
        Produk sesudah = dao.cariKode(kodeBaru);
        cek("ubah produk", terubah && sesudah.nama().equals("Uji Produk Diubah")
                        && sesudah.kategori().equals("UJI2")
                        && sesudah.satuan().equals("botol")
                        && sesudah.hargaBeli() == 2000
                        && sesudah.hargaJual() == 2750
                        && sesudah.stok() == 42,
                "hasil=" + sesudah);
        cek("kode tidak berubah saat ubah", sesudah.kode().equals(kodeBaru), sesudah.kode());

        // ---- 5. DAFTAR KATEGORI & SATUAN UNTUK DROPDOWN ----
        List<String> kategori = dao.daftarKategori();
        cek("daftar kategori terisi (untuk dropdown)", !kategori.isEmpty(), "kosong");
        cek("daftar kategori tanpa nilai kosong",
                kategori.stream().noneMatch(k -> k == null || k.isBlank()), kategori.toString());
        cek("kategori uji ikut terbaca", kategori.contains("UJI2"), kategori.toString());

        List<String> satuan = dao.daftarSatuan();
        cek("daftar satuan terisi (untuk dropdown)", !satuan.isEmpty(), "kosong");
        cek("daftar satuan tanpa nilai kosong",
                satuan.stream().noneMatch(s -> s == null || s.isBlank()), satuan.toString());
        cek("satuan uji ikut terbaca", satuan.contains("botol"), satuan.toString());

        // ---- 6. UBAH KODE YANG TIDAK ADA ----
        boolean ubahHantu = dao.ubah(new Produk("P99999-TIDAK-ADA", "x", "x", "x", 0, 1, 0));
        cek("ubah kode tak ada -> false", !ubahHantu, "mengembalikan true");

        // ---- 7. HAPUS ----
        boolean terhapus = dao.hapus(kodeBaru);
        dao.hapus(kodeBaru2);
        cek("hapus produk", terhapus && dao.cariKode(kodeBaru) == null, "masih ada");

        // ---- 8. HAPUS LAGI (sudah tidak ada) ----
        cek("hapus kedua -> false", !dao.hapus(kodeBaru), "mengembalikan true");

        // ---- 9. JUMLAH PRODUK KEMBALI SEPERTI SEMULA ----
        int jumlah = dao.semua().size();
        cek("tidak ada sisa data uji", jumlah == jumlahAwal,
                "awal=" + jumlahAwal + " akhir=" + jumlah);

        System.out.println("\n=== RINGKASAN: " + lulus + " lulus, " + gagal.size() + " gagal ===");
        for (String g : gagal) {
            System.out.println("GAGAL: " + g);
        }
        System.exit(gagal.isEmpty() ? 0 : 1);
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
