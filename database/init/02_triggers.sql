CREATE OR REPLACE FUNCTION fn_sikayet_yonlendir()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    varsayilan_birim BIGINT;
    sla_saat_degeri INTEGER;
    benzer_sikayet BIGINT;
    benzer_mesafe REAL;
BEGIN
    SELECT varsayilan_birim_id, sla_saat
    INTO varsayilan_birim, sla_saat_degeri
    FROM kategori
    WHERE id = NEW.kategori_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Kategori bulunamadi: %', NEW.kategori_id;
    END IF;

    IF NEW.birim_id IS NULL THEN
        NEW.birim_id := varsayilan_birim;
    END IF;

    IF NEW.son_tarih IS NULL THEN
        NEW.son_tarih := COALESCE(NEW.olusturma, NOW()) + make_interval(hours => sla_saat_degeri);
    END IF;

    IF NEW.ana_sikayet_id IS NULL AND NEW.embedding IS NOT NULL THEN
        SELECT s.id, s.embedding <=> NEW.embedding
        INTO benzer_sikayet, benzer_mesafe
        FROM sikayet AS s
        WHERE s.kategori_id = NEW.kategori_id
          AND s.ana_sikayet_id IS NULL
          AND s.durum IN ('acik', 'inceleniyor')
          AND s.olusturma >= COALESCE(NEW.olusturma, NOW()) - INTERVAL '30 days'
          AND s.embedding IS NOT NULL
        ORDER BY s.embedding <=> NEW.embedding
        LIMIT 1;

        IF benzer_mesafe IS NOT NULL AND benzer_mesafe < 0.20 THEN
            NEW.ana_sikayet_id := benzer_sikayet;
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

CREATE OR REPLACE FUNCTION fn_sikayet_eklendikten_sonra()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    INSERT INTO durum_gecmisi
        (sikayet_id, eski_durum, yeni_durum, eski_birim_id, yeni_birim_id)
    VALUES
        (NEW.id, NULL, NEW.durum, NULL, NEW.birim_id);

    IF NEW.ana_sikayet_id IS NOT NULL THEN
        UPDATE sikayet
        SET destek_sayisi = destek_sayisi + 1,
            oncelik = LEAST(5, 1 + (destek_sayisi / 5))
        WHERE id = NEW.ana_sikayet_id;
    END IF;

    RETURN NEW;
END;
$$;

CREATE OR REPLACE FUNCTION fn_sikayet_degisim_gecmisi()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF OLD.durum IS DISTINCT FROM NEW.durum
       OR OLD.birim_id IS DISTINCT FROM NEW.birim_id THEN
        INSERT INTO durum_gecmisi
            (sikayet_id, eski_durum, yeni_durum, eski_birim_id, yeni_birim_id)
        VALUES
            (NEW.id, OLD.durum, NEW.durum, OLD.birim_id, NEW.birim_id);
    END IF;

    RETURN NEW;
END;
$$;

CREATE OR REPLACE FUNCTION fn_yanit_ilk_durum()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    UPDATE sikayet
    SET durum = 'inceleniyor'
    WHERE id = NEW.sikayet_id
      AND durum = 'acik';

    RETURN NEW;
END;
$$;

CREATE OR REPLACE FUNCTION fn_destek_sayisini_arttir()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    asil_sikayet BIGINT;
BEGIN
    SELECT COALESCE(ana_sikayet_id, id)
    INTO asil_sikayet
    FROM sikayet
    WHERE id = NEW.sikayet_id;

    UPDATE sikayet
    SET destek_sayisi = destek_sayisi + 1,
        oncelik = LEAST(5, 1 + (destek_sayisi / 5))
    WHERE id = asil_sikayet;

    RETURN NEW;
END;
$$;

CREATE OR REPLACE FUNCTION fn_destegi_ana_sikayete_yonlendir()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    asil_sikayet BIGINT;
BEGIN
    SELECT COALESCE(ana_sikayet_id, id)
    INTO asil_sikayet
    FROM sikayet
    WHERE id = NEW.sikayet_id;

    IF FOUND THEN
        NEW.sikayet_id := asil_sikayet;
    END IF;

    RETURN NEW;
END;
$$;

--ana şikauet çözülünce bağlı şikayetleri de çözen trigger fonksiyon
CREATE OR REPLACE FUNCTION fn_ana_cozulunce_baglilari_coz()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF OLD.durum IS DISTINCT FROM 'cozuldu' AND NEW.durum = 'cozuldu' THEN
        UPDATE sikayet
        SET durum = 'cozuldu'
        WHERE ana_sikayet_id = NEW.id
          AND durum <> 'cozuldu';
    END IF;

    RETURN NEW;
END;
$$;
DROP TRIGGER IF EXISTS trg_ana_cozulunce_baglilari_coz ON sikayet;

CREATE TRIGGER trg_ana_cozulunce_baglilari_coz
AFTER UPDATE OF durum ON sikayet
FOR EACH ROW
EXECUTE FUNCTION fn_ana_cozulunce_baglilari_coz();


CREATE TRIGGER trg_sikayet_yonlendir
BEFORE INSERT ON sikayet
FOR EACH ROW
EXECUTE FUNCTION fn_sikayet_yonlendir();

CREATE TRIGGER trg_sikayet_eklendikten_sonra
AFTER INSERT ON sikayet
FOR EACH ROW
EXECUTE FUNCTION fn_sikayet_eklendikten_sonra();

CREATE TRIGGER trg_sikayet_degisim_gecmisi
AFTER UPDATE OF durum, birim_id ON sikayet
FOR EACH ROW
EXECUTE FUNCTION fn_sikayet_degisim_gecmisi();

CREATE TRIGGER trg_yanit_ilk_durum
AFTER INSERT ON yanit
FOR EACH ROW
EXECUTE FUNCTION fn_yanit_ilk_durum();

CREATE TRIGGER trg_destek_sayisini_arttir
AFTER INSERT ON destek
FOR EACH ROW
EXECUTE FUNCTION fn_destek_sayisini_arttir();

CREATE TRIGGER trg_destegi_ana_sikayete_yonlendir
BEFORE INSERT ON destek
FOR EACH ROW
EXECUTE FUNCTION fn_destegi_ana_sikayete_yonlendir();
