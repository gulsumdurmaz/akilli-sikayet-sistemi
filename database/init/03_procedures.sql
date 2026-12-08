-- 1. SLA suresi gecen talepleri ust birime devreden Stored Procedure (CALL sp_sla_devret();)
CREATE OR REPLACE PROCEDURE sp_sla_devret()
LANGUAGE plpgsql
AS $$
BEGIN
    UPDATE sikayet AS s
    SET birim_id = b.ust_birim_id,
        oncelik = LEAST(5, s.oncelik + 1)::SMALLINT,
        son_tarih = NOW() + INTERVAL '24 hours'
    FROM birim AS b
    WHERE s.birim_id = b.id
      AND b.ust_birim_id IS NOT NULL
      AND s.durum IN ('acik', 'inceleniyor')
      AND s.son_tarih <= NOW();
END;
$$;

-- 2. Birim bazli performans ve SLA raporu
CREATE OR REPLACE FUNCTION fn_birim_raporu(
    p_bas TIMESTAMPTZ DEFAULT NOW() - INTERVAL '30 days',
    p_bit TIMESTAMPTZ DEFAULT NOW()
)
RETURNS TABLE (
    birim_id BIGINT,
    birim_adi VARCHAR,
    toplam_talep BIGINT,
    acik_talep BIGINT,
    incelenen_talep BIGINT,
    cozulen_talep BIGINT,
    sla_asan_talep BIGINT
)
LANGUAGE plpgsql
AS $$
BEGIN
    RETURN QUERY
    SELECT b.id,
           b.ad,
           COUNT(s.id) AS toplam_talep,
           COUNT(s.id) FILTER (WHERE s.durum = 'acik') AS acik_talep,
           COUNT(s.id) FILTER (WHERE s.durum = 'inceleniyor') AS incelenen_talep,
           COUNT(s.id) FILTER (WHERE s.durum = 'cozuldu') AS cozulen_talep,
           COUNT(s.id) FILTER (WHERE s.durum <> 'cozuldu' AND s.son_tarih <= NOW()) AS sla_asan_talep
    FROM birim b
    LEFT JOIN sikayet s
           ON s.birim_id = b.id
          AND s.olusturma BETWEEN p_bas AND p_bit
    GROUP BY b.id, b.ad
    ORDER BY toplam_talep DESC, b.ad ASC;
END;
$$;

-- 3. Konum ve kategori bazli sikayet yogunlugu raporu
CREATE OR REPLACE FUNCTION fn_yogunluk_raporu()
RETURNS TABLE (
    konum VARCHAR,
    kategori_adi VARCHAR,
    talep_sayisi BIGINT,
    toplam_destek BIGINT,
    max_oncelik SMALLINT
)
LANGUAGE plpgsql
AS $$
BEGIN
    RETURN QUERY
    SELECT s.konum,
           k.ad AS kategori_adi,
           COUNT(s.id) AS talep_sayisi,
           COALESCE(SUM(s.destek_sayisi), 0)::BIGINT AS toplam_destek,
           MAX(s.oncelik) AS max_oncelik
    FROM sikayet s
    JOIN kategori k ON k.id = s.kategori_id
    WHERE s.ana_sikayet_id IS NULL
    GROUP BY s.konum, k.ad
    ORDER BY toplam_destek DESC, talep_sayisi DESC;
END;
$$;

-- 4. pgvector kosinus benzerligine gore en yakin K sikayeti getiren fonksiyon
CREATE OR REPLACE FUNCTION fn_benzerleri_getir(p_sikayet_id BIGINT, p_limit INT DEFAULT 5)
RETURNS TABLE (
    id BIGINT,
    baslik VARCHAR,
    konum VARCHAR,
    durum VARCHAR,
    destek_sayisi INT,
    benzerlik_skoru DOUBLE PRECISION
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_embedding VECTOR;
    v_kategori_id BIGINT;
BEGIN
    SELECT s.embedding, s.kategori_id
    INTO v_embedding, v_kategori_id
    FROM sikayet s
    WHERE s.id = p_sikayet_id;

    IF v_embedding IS NULL THEN
        RETURN;
    END IF;

    RETURN QUERY
    SELECT
        s.id,
        s.baslik,
        s.konum,
        s.durum,
        s.destek_sayisi,
        (1 - (s.embedding <=> v_embedding))::DOUBLE PRECISION AS benzerlik_skoru
    FROM sikayet s
    WHERE s.id <> p_sikayet_id
      AND s.embedding IS NOT NULL
      AND s.kategori_id = v_kategori_id
      AND (1 - (s.embedding <=> v_embedding)) >= 0.55
    ORDER BY s.embedding <=> v_embedding ASC
    LIMIT p_limit;
END;
$$;