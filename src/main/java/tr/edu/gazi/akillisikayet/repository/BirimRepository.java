package tr.edu.gazi.akillisikayet.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import tr.edu.gazi.akillisikayet.domain.Birim;

@Repository
public class BirimRepository {

    private static final RowMapper<Birim> ROW_MAPPER = (rs, rowNum) -> new Birim(
            rs.getLong("id"),
            rs.getString("ad"),
            rs.getObject("ust_birim_id", Long.class),
            rs.getString("ust_birim_adi")
    );

    private final JdbcTemplate jdbcTemplate;

    public BirimRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Birim> findAll(String search) {
        if (search == null || search.isBlank()) {
            return jdbcTemplate.query("""
                    SELECT b.id, b.ad, b.ust_birim_id, parent.ad AS ust_birim_adi
                    FROM birim b
                    LEFT JOIN birim parent ON parent.id = b.ust_birim_id
                    ORDER BY b.ad
                    """, ROW_MAPPER);
        }

        String pattern = "%" + search.trim() + "%";
        return jdbcTemplate.query("""
                SELECT b.id, b.ad, b.ust_birim_id, parent.ad AS ust_birim_adi
                FROM birim b
                LEFT JOIN birim parent ON parent.id = b.ust_birim_id
                WHERE b.ad ILIKE ? OR parent.ad ILIKE ?
                ORDER BY b.ad
                """, ROW_MAPPER, pattern, pattern);
    }

    public Optional<Birim> findById(long id) {
        List<Birim> results = jdbcTemplate.query("""
                SELECT b.id, b.ad, b.ust_birim_id, parent.ad AS ust_birim_adi
                FROM birim b
                LEFT JOIN birim parent ON parent.id = b.ust_birim_id
                WHERE b.id = ?
                """, ROW_MAPPER, id);
        return results.stream().findFirst();
    }

    public long insert(String ad, Long ustBirimId) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO birim (ad, ust_birim_id)
                VALUES (?, ?)
                RETURNING id
                """, Long.class, ad.trim(), ustBirimId);
    }

    public boolean update(long id, String ad, Long ustBirimId) {
        return jdbcTemplate.update("""
                UPDATE birim
                SET ad = ?, ust_birim_id = ?
                WHERE id = ?
                """, ad.trim(), ustBirimId, id) == 1;
    }

    public boolean delete(long id) {
        return jdbcTemplate.update("DELETE FROM birim WHERE id = ?", id) == 1;
    }

    public boolean isDescendant(long ancestorId, long candidateId) {
        Boolean result = jdbcTemplate.queryForObject("""
                WITH RECURSIVE descendants(id) AS (
                    SELECT id FROM birim WHERE ust_birim_id = ?
                    UNION
                    SELECT child.id
                    FROM birim child
                    JOIN descendants parent ON child.ust_birim_id = parent.id
                )
                SELECT EXISTS (SELECT 1 FROM descendants WHERE id = ?)
                """, Boolean.class, ancestorId, candidateId);
        return Boolean.TRUE.equals(result);
    }
}
