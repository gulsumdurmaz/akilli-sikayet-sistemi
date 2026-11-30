package tr.edu.gazi.akillisikayet.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import tr.edu.gazi.akillisikayet.domain.Kategori;

@Repository
public class KategoriRepository {

    private static final RowMapper<Kategori> ROW_MAPPER = (rs, rowNum) -> new Kategori(
            rs.getLong("id"),
            rs.getString("ad"),
            rs.getLong("varsayilan_birim_id"),
            rs.getString("varsayilan_birim_adi"),
            rs.getInt("sla_saat"),
            rs.getBoolean("aktif")
    );

    private final JdbcTemplate jdbcTemplate;

    public KategoriRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Kategori> findAll(String search) {
        if (search == null || search.isBlank()) {
            return jdbcTemplate.query("""
                    SELECT k.id, k.ad, k.varsayilan_birim_id,
                           b.ad AS varsayilan_birim_adi, k.sla_saat, k.aktif
                    FROM kategori k
                    JOIN birim b ON b.id = k.varsayilan_birim_id
                    ORDER BY k.ad
                    """, ROW_MAPPER);
        }

        String pattern = "%" + search.trim() + "%";
        return jdbcTemplate.query("""
                SELECT k.id, k.ad, k.varsayilan_birim_id,
                       b.ad AS varsayilan_birim_adi, k.sla_saat, k.aktif
                FROM kategori k
                JOIN birim b ON b.id = k.varsayilan_birim_id
                WHERE k.ad ILIKE ? OR b.ad ILIKE ?
                ORDER BY k.ad
                """, ROW_MAPPER, pattern, pattern);
    }

    public Optional<Kategori> findById(long id) {
        List<Kategori> results = jdbcTemplate.query("""
                SELECT k.id, k.ad, k.varsayilan_birim_id,
                       b.ad AS varsayilan_birim_adi, k.sla_saat, k.aktif
                FROM kategori k
                JOIN birim b ON b.id = k.varsayilan_birim_id
                WHERE k.id = ?
                """, ROW_MAPPER, id);
        return results.stream().findFirst();
    }

    public long insert(String ad, long varsayilanBirimId, int slaSaat, boolean aktif) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO kategori (ad, varsayilan_birim_id, sla_saat, aktif)
                VALUES (?, ?, ?, ?)
                RETURNING id
                """, Long.class, ad.trim(), varsayilanBirimId, slaSaat, aktif);
    }

    public boolean update(long id, String ad, long varsayilanBirimId, int slaSaat, boolean aktif) {
        return jdbcTemplate.update("""
                UPDATE kategori
                SET ad = ?, varsayilan_birim_id = ?, sla_saat = ?, aktif = ?
                WHERE id = ?
                """, ad.trim(), varsayilanBirimId, slaSaat, aktif, id) == 1;
    }

    public boolean delete(long id) {
        return jdbcTemplate.update("DELETE FROM kategori WHERE id = ?", id) == 1;
    }
}
