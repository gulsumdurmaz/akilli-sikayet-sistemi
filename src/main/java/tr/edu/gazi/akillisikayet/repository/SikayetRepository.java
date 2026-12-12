package tr.edu.gazi.akillisikayet.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import tr.edu.gazi.akillisikayet.domain.RaporModelleri.BirimRaporu;
import tr.edu.gazi.akillisikayet.domain.RaporModelleri.YogunlukRaporu;
import tr.edu.gazi.akillisikayet.domain.Sikayet;
import tr.edu.gazi.akillisikayet.domain.SikayetDetay.BenzerSikayetKaydi;
import tr.edu.gazi.akillisikayet.domain.SikayetDetay.DurumGecmisiKaydi;
import tr.edu.gazi.akillisikayet.domain.SikayetDetay.YanitKaydi;

@Repository
public class SikayetRepository {

    private static final String BASE_SELECT = """
            SELECT s.id,
                   s.bildiren_id,
                   u.ad AS bildiren_adi,
                   u.email AS bildiren_email,
                   s.kategori_id,
                   k.ad AS kategori_adi,
                   s.birim_id,
                   b.ad AS birim_adi,
                   s.baslik,
                   s.metin,
                   s.konum,
                   s.durum,
                   s.oncelik,
                   s.ana_sikayet_id,
                   s.destek_sayisi,
                   s.olusturma,
                   s.son_tarih
            FROM sikayet s
            JOIN kullanici u ON u.id = s.bildiren_id
            JOIN kategori k ON k.id = s.kategori_id
            JOIN birim b ON b.id = s.birim_id
            """;

    private final JdbcTemplate jdbcTemplate;

    public SikayetRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Long create(Long bildirenId, Long kategoriId, String baslik, String metin, String konum, String vectorLiteral) {
        String sql = """
                INSERT INTO sikayet (bildiren_id, kategori_id, baslik, metin, konum, embedding)
                VALUES (?, ?, ?, ?, ?, CAST(? AS vector))
                RETURNING id
                """;
        return jdbcTemplate.queryForObject(sql, Long.class, bildirenId, kategoriId, baslik, metin, konum, vectorLiteral);
    }

    public boolean isCategoryActive(long kategoriId) {
        Boolean active = jdbcTemplate.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM kategori WHERE id = ? AND aktif = TRUE)",
                Boolean.class,
                kategoriId);
        return Boolean.TRUE.equals(active);
    }

    public boolean updateReporterComplaint(long id, long reporterId, String baslik, String metin, String konum, String embedding) {
        return jdbcTemplate.update("""
                UPDATE sikayet
                SET baslik = ?, metin = ?, konum = ?, embedding = CAST(? AS vector)
                WHERE id = ? AND bildiren_id = ? AND durum = 'acik'
                """, baslik, metin, konum, embedding, id, reporterId) == 1;
    }

    public boolean deleteReporterComplaint(long id, long reporterId) {
        return jdbcTemplate.update("""
                DELETE FROM sikayet s
                WHERE s.id = ? AND s.bildiren_id = ? AND s.durum = 'acik'
                  AND s.ana_sikayet_id IS NULL
                  AND NOT EXISTS (SELECT 1 FROM sikayet child WHERE child.ana_sikayet_id = s.id)
                """, id, reporterId) == 1;
    }

    public Optional<Sikayet> findById(long id) {
        List<Sikayet> list = jdbcTemplate.query(BASE_SELECT + " WHERE s.id = ?", this::mapSikayet, id);
        return list.stream().findFirst();
    }

    public List<Sikayet> findAll(
            Long bildirenId,
            Long birimId,
            Long kategoriId,
            String durum,
            Boolean sadeceAna,
            String q
    ) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (bildirenId != null) {
            sql.append(" AND s.bildiren_id = ?");
            params.add(bildirenId);
        }
        if (birimId != null) {
            sql.append(" AND s.birim_id = ?");
            params.add(birimId);
        }
        if (kategoriId != null) {
            sql.append(" AND s.kategori_id = ?");
            params.add(kategoriId);
        }
        if (durum != null && !durum.isBlank()) {
            sql.append(" AND s.durum = ?");
            params.add(durum.trim());
        }
        if (Boolean.TRUE.equals(sadeceAna)) {
            sql.append(" AND s.ana_sikayet_id IS NULL");
        }
        if (q != null && !q.isBlank()) {
            sql.append(" AND (s.baslik ILIKE ? OR s.metin ILIKE ? OR s.konum ILIKE ?)");
            String like = "%" + q.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }

        sql.append(" ORDER BY s.oncelik DESC, s.olusturma DESC");
        return jdbcTemplate.query(sql.toString(), this::mapSikayet, params.toArray());
    }

    public List<YanitKaydi> findYanitlar(long sikayetId) {
        String sql = """
                SELECT y.sira_no, y.gorevli_id, u.ad AS gorevli_adi, y.metin, y.zaman
                FROM yanit y
                JOIN kullanici u ON u.id = y.gorevli_id
                WHERE y.sikayet_id = ?
                ORDER BY y.zaman ASC, y.sira_no ASC
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new YanitKaydi(
                rs.getLong("sira_no"),
                rs.getLong("gorevli_id"),
                rs.getString("gorevli_adi"),
                rs.getString("metin"),
                rs.getObject("zaman", OffsetDateTime.class)
        ), sikayetId);
    }

    public List<DurumGecmisiKaydi> findDurumGecmisi(long sikayetId) {
        String sql = """
                SELECT dg.sira_no,
                       dg.eski_durum,
                       dg.yeni_durum,
                       dg.eski_birim_id,
                       eb.ad AS eski_birim_adi,
                       dg.yeni_birim_id,
                       yb.ad AS yeni_birim_adi,
                       dg.zaman
                FROM durum_gecmisi dg
                LEFT JOIN birim eb ON eb.id = dg.eski_birim_id
                LEFT JOIN birim yb ON yb.id = dg.yeni_birim_id
                WHERE dg.sikayet_id = ?
                ORDER BY dg.zaman ASC, dg.sira_no ASC
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new DurumGecmisiKaydi(
                rs.getLong("sira_no"),
                rs.getString("eski_durum"),
                rs.getString("yeni_durum"),
                rs.getObject("eski_birim_id", Long.class),
                rs.getString("eski_birim_adi"),
                rs.getObject("yeni_birim_id", Long.class),
                rs.getString("yeni_birim_adi"),
                rs.getObject("zaman", OffsetDateTime.class)
        ), sikayetId);
    }

    public List<BenzerSikayetKaydi> findBenzerler(long sikayetId, int limit) {
        String sql = "SELECT id, baslik, konum, durum, destek_sayisi, benzerlik_skoru FROM fn_benzerleri_getir(?, ?)";
        return jdbcTemplate.query(sql, (rs, rowNum) -> new BenzerSikayetKaydi(
                rs.getLong("id"),
                rs.getString("baslik"),
                rs.getString("konum"),
                rs.getString("durum"),
                rs.getInt("destek_sayisi"),
                rs.getDouble("benzerlik_skoru")
        ), sikayetId, limit);
    }

    public void addDestek(long kullaniciId, long sikayetId) {
        jdbcTemplate.update("INSERT INTO destek (kullanici_id, sikayet_id) VALUES (?, ?)", kullaniciId, sikayetId);
    }

    public void addYanit(long sikayetId, long gorevliId, String metin) {
        jdbcTemplate.update(
                "INSERT INTO yanit (sikayet_id, gorevli_id, metin) VALUES (?, ?, ?)",
                sikayetId, gorevliId, metin
        );
    }

    public void updateDurum(long sikayetId, String durum) {
        jdbcTemplate.update("UPDATE sikayet SET durum = ? WHERE id = ?", durum, sikayetId);
    }

    public void updateBirim(long sikayetId, long birimId) {
        jdbcTemplate.update("UPDATE sikayet SET birim_id = ? WHERE id = ?", birimId, sikayetId);
    }

    public void callSlaDevret() {
        jdbcTemplate.execute("CALL sp_sla_devret()");
    }

    public List<BirimRaporu> getBirimRaporu() {
        String sql = """
                SELECT birim_id, birim_adi, toplam_talep, acik_talep, incelenen_talep, cozulen_talep, sla_asan_talep
                FROM fn_birim_raporu()
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new BirimRaporu(
                rs.getLong("birim_id"),
                rs.getString("birim_adi"),
                rs.getLong("toplam_talep"),
                rs.getLong("acik_talep"),
                rs.getLong("incelenen_talep"),
                rs.getLong("cozulen_talep"),
                rs.getLong("sla_asan_talep")
        ));
    }

    public List<YogunlukRaporu> getYogunlukRaporu() {
        String sql = """
                SELECT konum, kategori_adi, talep_sayisi, toplam_destek, max_oncelik
                FROM fn_yogunluk_raporu()
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new YogunlukRaporu(
                rs.getString("konum"),
                rs.getString("kategori_adi"),
                rs.getLong("talep_sayisi"),
                rs.getLong("toplam_destek"),
                rs.getInt("max_oncelik")
        ));
    }

    private Sikayet mapSikayet(ResultSet rs, int rowNum) throws SQLException {
        return new Sikayet(
                rs.getLong("id"),
                rs.getLong("bildiren_id"),
                rs.getString("bildiren_adi"),
                rs.getString("bildiren_email"),
                rs.getLong("kategori_id"),
                rs.getString("kategori_adi"),
                rs.getLong("birim_id"),
                rs.getString("birim_adi"),
                rs.getString("baslik"),
                rs.getString("metin"),
                rs.getString("konum"),
                rs.getString("durum"),
                rs.getInt("oncelik"),
                rs.getObject("ana_sikayet_id", Long.class),
                rs.getInt("destek_sayisi"),
                rs.getObject("olusturma", OffsetDateTime.class),
                rs.getObject("son_tarih", OffsetDateTime.class)
        );
    }
}
