package tr.edu.gazi.akillisikayet.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import tr.edu.gazi.akillisikayet.domain.Kullanici;

@Repository
public class KullaniciRepository {

    private final JdbcTemplate jdbcTemplate;

    public KullaniciRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<Kullanici> findByEmail(String email) {
        String sql = """
                SELECT k.id, k.ad, k.email, k.sifre_hash, k.rol_id, r.ad AS rol_adi, k.birim_id, k.aktif
                FROM kullanici k
                JOIN rol r ON r.id = k.rol_id
                WHERE LOWER(k.email) = LOWER(?)
                """;
        List<Kullanici> list = jdbcTemplate.query(sql, this::mapRow, email);
        return list.stream().findFirst();
    }

    public Optional<Kullanici> findById(Long id) {
        String sql = """
                SELECT k.id, k.ad, k.email, k.sifre_hash, k.rol_id, r.ad AS rol_adi, k.birim_id, k.aktif
                FROM kullanici k
                JOIN rol r ON r.id = k.rol_id
                WHERE k.id = ?
                """;
        List<Kullanici> list = jdbcTemplate.query(sql, this::mapRow, id);
        return list.stream().findFirst();
    }

    public Kullanici createBildiren(String ad, String email, String sifreHash) {
        String sql = """
                INSERT INTO kullanici (ad, email, sifre_hash, rol_id, birim_id)
                SELECT ?, ?, ?, r.id, NULL
                FROM rol r
                WHERE r.ad = 'bildiren'
                RETURNING id
                """;
        Long id = jdbcTemplate.queryForObject(sql, Long.class, ad, email.trim().toLowerCase(), sifreHash);
        return findById(id).orElseThrow();
    }

    public void updatePasswordHash(Long id, String sifreHash) {
        jdbcTemplate.update("UPDATE kullanici SET sifre_hash = ? WHERE id = ?", sifreHash, id);
    }

    private Kullanici mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new Kullanici(
                rs.getLong("id"),
                rs.getString("ad"),
                rs.getString("email"),
                rs.getString("sifre_hash"),
                rs.getLong("rol_id"),
                rs.getString("rol_adi"),
                rs.getObject("birim_id", Long.class),
                rs.getBoolean("aktif")
        );
    }
}