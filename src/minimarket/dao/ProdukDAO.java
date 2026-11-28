package minimarket.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import minimarket.db.Database;
import minimarket.model.Produk;

/** Query tabel produk. */
public class ProdukDAO {

    public Produk cariKode(String kode) throws SQLException {
        String sql = "SELECT kode, nama, kategori, satuan, harga_beli, harga_jual, stok "
                   + "FROM produk WHERE kode = ?";
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, kode.strip());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public List<Produk> cariNama(String kata, int batas) throws SQLException {
        String sql = "SELECT kode, nama, kategori, satuan, harga_beli, harga_jual, stok "
                   + "FROM produk WHERE LOWER(nama) LIKE ? ORDER BY nama LIMIT ?";
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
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

    public List<Produk> semua() throws SQLException {
        String sql = "SELECT kode, nama, kategori, satuan, harga_beli, harga_jual, stok "
                   + "FROM produk ORDER BY kategori, nama";
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Produk> hasil = new ArrayList<>();
            while (rs.next()) {
                hasil.add(map(rs));
            }
            return hasil;
        }
    }

    public void kurangiStok(Connection c, String kode, int qty) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE produk SET stok = stok - ? WHERE kode = ? AND stok >= ?")) {
            ps.setInt(1, qty);
            ps.setString(2, kode);
            ps.setInt(3, qty);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Stok tidak cukup untuk produk " + kode
                        + " (diminta " + qty + ").");
            }
        }
    }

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
