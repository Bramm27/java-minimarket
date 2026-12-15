package uji;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import minimarket.dao.ProdukDAO;
import minimarket.db.Database;
import minimarket.db.Sql;
import minimarket.model.Produk;

/**
 * Uji CRUD data master produk (tambah, ubah, hapus) tanpa GUI.
 *
 * Jalankan: java -cp "lib/*:out" uji.UjiCrud
 *
 * Memakai kode produk berawalan "UJI-CRUD-" dan membersihkannya sendiri di
 * akhir, jadi aman dijalankan di database yang dipakai (tidak menyisakan data).
 * Exit code 0 kalau semua kasus lulus.
 */
public final class UjiCrud {

    /** Kode unik untuk baris percobaan. */
    private static final String KODE = "UJI-CRUD-1";

    private static int lulus;
    private static final List<String> gagal = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        Database.init();
        ProdukDAO dao = new ProdukDAO();

        // Bersihkan sisa percobaan sebelumnya (kalau ada).
        dao.hapus(KODE);

        // ---- 1. TAMBAH ----
        Produk baru = new Produk(KODE, "Produk Uji", "UJI", "pcs", 1000, 1500, 10);
        dao.tambah(baru);
        Produk dibaca = dao.cariKode(KODE);
        cek("tambah produk lalu terbaca", dibaca != null
                        && dibaca.nama().equals("Produk Uji")
                        && dibaca.hargaJual() == 1500
                        && dibaca.stok() == 10,
                "hasil=" + dibaca);

        // ---- 2. TOLAK KODE KEMBAR ----
        boolean ditolak = false;
        String pesan = "";
        try {
            dao.tambah(new Produk(KODE, "Duplikat", "UJI", "pcs", 0, 1, 0));
        } catch (SQLException ex) {
            ditolak = true;
            pesan = Sql.pesanRamah(ex);
        }
        cek("kode kembar ditolak database", ditolak, "tidak ada exception");
        cek("pesan kembar ramah (bukan stacktrace)",
                pesan.toLowerCase().contains("sudah ada"), "pesan: " + pesan);

        // ---- 3. UBAH ----
        Produk ubahan = new Produk(KODE, "Produk Uji Diubah", "UJI2", "botol", 2000, 2750, 42);
        boolean terubah = dao.ubah(ubahan);
        Produk sesudah = dao.cariKode(KODE);
        cek("ubah produk", terubah && sesudah.nama().equals("Produk Uji Diubah")
                        && sesudah.kategori().equals("UJI2")
                        && sesudah.satuan().equals("botol")
                        && sesudah.hargaBeli() == 2000
                        && sesudah.hargaJual() == 2750
                        && sesudah.stok() == 42,
                "hasil=" + sesudah);
        cek("kode tidak berubah saat ubah", sesudah.kode().equals(KODE), sesudah.kode());

        // ---- 4. UBAH KODE YANG TIDAK ADA ----
        boolean ubahHantu = dao.ubah(new Produk("UJI-TIDAK-ADA", "x", "x", "x", 0, 1, 0));
        cek("ubah kode tak ada -> false", !ubahHantu, "mengembalikan true");

        // ---- 5. HAPUS ----
        boolean terhapus = dao.hapus(KODE);
        cek("hapus produk", terhapus && dao.cariKode(KODE) == null, "masih ada");

        // ---- 6. HAPUS LAGI (sudah tidak ada) ----
        boolean hapusLagi = dao.hapus(KODE);
        cek("hapus kedua -> false", !hapusLagi, "mengembalikan true");

        // ---- 7. JUMLAH PRODUK KEMBALI SEPERTI SEMULA ----
        int jumlah = dao.semua().size();
        cek("tidak ada sisa data uji (produk = 140)", jumlah == 140, "jumlah=" + jumlah);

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