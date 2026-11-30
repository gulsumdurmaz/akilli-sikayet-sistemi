BEGIN;

DO $$
DECLARE
    v_yonetici_rol BIGINT;
    v_bildiren_rol BIGINT;
    v_ust_birim BIGINT;
    v_alt_birim BIGINT;
    v_kategori_id BIGINT;
    v_bildiren_id BIGINT;
    v_destekleyen_id BIGINT;
    v_sikayet_id BIGINT;
    v_atanan_birim BIGINT;
    v_deger TEXT;
    v_adet INTEGER;
BEGIN
    INSERT INTO rol (ad) VALUES ('smoke_yonetici') RETURNING id INTO v_yonetici_rol;
    INSERT INTO rol (ad) VALUES ('smoke_bildiren') RETURNING id INTO v_bildiren_rol;

    INSERT INTO birim (ad) VALUES ('Smoke Ust Birim') RETURNING id INTO v_ust_birim;
    INSERT INTO birim (ad, ust_birim_id)
    VALUES ('Smoke Alt Birim', v_ust_birim)
    RETURNING id INTO v_alt_birim;

    INSERT INTO kategori (ad, varsayilan_birim_id, sla_saat)
    VALUES ('Smoke Kategori', v_alt_birim, 24)
    RETURNING id INTO v_kategori_id;

    INSERT INTO kullanici (ad, email, sifre_hash, rol_id)
    VALUES ('Smoke Gorevli', 'smoke-gorevli@example.invalid', 'test-only', v_yonetici_rol);

    INSERT INTO kullanici (ad, email, sifre_hash, rol_id)
    VALUES ('Smoke Bildiren', 'smoke-bildiren@example.invalid', 'test-only', v_bildiren_rol)
    RETURNING id INTO v_bildiren_id;

    INSERT INTO kullanici (ad, email, sifre_hash, rol_id)
    VALUES ('Smoke Destekleyen', 'smoke-destek@example.invalid', 'test-only', v_bildiren_rol)
    RETURNING id INTO v_destekleyen_id;

    INSERT INTO sikayet (bildiren_id, kategori_id, baslik, metin, konum)
    VALUES (v_bildiren_id, v_kategori_id, 'Smoke sikayet', 'Test kaydi', 'Test konumu')
    RETURNING id INTO v_sikayet_id;

    SELECT birim_id, durum INTO v_atanan_birim, v_deger
    FROM sikayet
    WHERE id = v_sikayet_id;
    IF v_deger <> 'acik' THEN
        RAISE EXCEPTION 'Yeni sikayetin durumu acik olmali; bulunan: %', v_deger;
    END IF;
    IF v_atanan_birim <> v_alt_birim THEN
        RAISE EXCEPTION 'Sikayet varsayilan birime yonlendirilmedi';
    END IF;

    SELECT COUNT(*) INTO v_adet
    FROM durum_gecmisi
    WHERE durum_gecmisi.sikayet_id = v_sikayet_id;
    IF v_adet <> 1 THEN
        RAISE EXCEPTION 'Sikayet icin ilk durum gecmisi olusturulmadi';
    END IF;

    INSERT INTO yanit (sikayet_id, gorevli_id, metin)
    SELECT v_sikayet_id, id, 'Smoke yaniti'
    FROM kullanici
    WHERE email = 'smoke-gorevli@example.invalid';

    SELECT durum INTO v_deger FROM sikayet WHERE id = v_sikayet_id;
    IF v_deger <> 'inceleniyor' THEN
        RAISE EXCEPTION 'Ilk yanit sikayet durumunu inceleniyor yapmadi';
    END IF;

    INSERT INTO destek (kullanici_id, sikayet_id)
    VALUES (v_destekleyen_id, v_sikayet_id);

    SELECT destek_sayisi INTO v_adet FROM sikayet WHERE id = v_sikayet_id;
    IF v_adet <> 2 THEN
        RAISE EXCEPTION 'Destek sayisi trigger tarafindan artirilmadi';
    END IF;

    UPDATE sikayet
    SET son_tarih = NOW() - INTERVAL '1 hour'
    WHERE id = v_sikayet_id;
    CALL sp_sla_devret();

    SELECT birim_id INTO v_atanan_birim FROM sikayet WHERE id = v_sikayet_id;
    IF v_atanan_birim <> v_ust_birim THEN
        RAISE EXCEPTION 'SLA asimi sikayeti ust birime devretmedi';
    END IF;

    SELECT COUNT(*) INTO v_adet
    FROM durum_gecmisi
    WHERE durum_gecmisi.sikayet_id = v_sikayet_id;
    IF v_adet <> 3 THEN
        RAISE EXCEPTION 'Durum/birim degisiklikleri gecmise yazilmadi; kayit sayisi: %', v_adet;
    END IF;
END;
$$;

ROLLBACK;
