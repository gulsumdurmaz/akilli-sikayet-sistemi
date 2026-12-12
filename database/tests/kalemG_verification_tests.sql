-- Bu doğrulama senaryosu kendi veritabanı değişikliklerini geri alır.
BEGIN;

-- Önceki deneme kayıtlarını temizle; ROLLBACK sonunda bu silme de geri alınır.
DELETE FROM sikayet WHERE baslik LIKE '[TEST]%';

DO $$
DECLARE
    v_bildiren_id BIGINT;
    v_gorevli_id BIGINT;
    v_kategori_id BIGINT;
    v_yapi_birim_id BIGINT;
    v_rektorluk_id BIGINT;
    v_ana_id BIGINT;
    v_benzer_id BIGINT;
    v_farkli_id BIGINT;
    -- 768 boyutlu test vektorleri (v_vec_a ile v_vec_benzer cok yakin, v_vec_farkli dik/uzak)
    v_vec_a VECTOR(768) := ('[' || '1,0,' || repeat('0,', 765) || '0]')::vector(768);
    v_vec_benzer VECTOR(768) := ('[' || '0.99,0.1,' || repeat('0,', 765) || '0]')::vector(768);
    v_vec_farkli VECTOR(768) := ('[' || '0,1,' || repeat('0,', 765) || '0]')::vector(768);
    v_birim_kontrol BIGINT;
    v_son_tarih_kontrol TIMESTAMPTZ;
    v_ana_kontrol BIGINT;
    v_destek_kontrol INTEGER;
    v_durum_kontrol VARCHAR(20);
    v_gecmis_sayisi BIGINT;
BEGIN
    SELECT id INTO v_bildiren_id FROM kullanici WHERE email = '23161718987@gazi.edu.tr';
    SELECT id INTO v_gorevli_id FROM kullanici WHERE email = 'yapi@gazi.edu.tr';
    SELECT id INTO v_kategori_id FROM kategori WHERE ad = 'Aydınlatma ve Tesisat';
    SELECT id INTO v_yapi_birim_id FROM birim WHERE ad = 'Yapı İşleri';
    SELECT id INTO v_rektorluk_id FROM birim WHERE ad = 'Rektörlük';

    IF v_bildiren_id IS NULL OR v_gorevli_id IS NULL
       OR v_kategori_id IS NULL OR v_yapi_birim_id IS NULL OR v_rektorluk_id IS NULL THEN
        RAISE EXCEPTION 'Gerekli seed kayıtları bulunamadı. Önce database/init dosyalarını çalıştırın.';
    END IF;

    -- SENARYO 1: Otomatik birim yonlendirme + SLA son_tarih hesabi
    INSERT INTO sikayet (bildiren_id, kategori_id, baslik, metin, konum, embedding)
    VALUES (v_bildiren_id, v_kategori_id, '[TEST] Kutuphane lambasi yanmiyor',
            'Okuma salonu 2. kat isiklari tamamen sondu.', 'Merkez Kutuphane', v_vec_a)
    RETURNING id, birim_id, son_tarih INTO v_ana_id, v_birim_kontrol, v_son_tarih_kontrol;

    IF v_birim_kontrol <> v_yapi_birim_id OR v_son_tarih_kontrol IS NULL THEN
        RAISE EXCEPTION 'SENARYO 1 BASARISIZ: Otomatik birim veya SLA atanamadi.';
    END IF;
    RAISE NOTICE 'SENARYO 1 BASARILI: Sikayet #% otomatik Yapı İşleri birimine yonlendi.', v_ana_id;

    -- SENARYO 2: pgvector anlamsal benzerlik ile ana kayda baglama ve destek artisi
    INSERT INTO sikayet (bildiren_id, kategori_id, baslik, metin, konum, embedding)
    VALUES (v_bildiren_id, v_kategori_id, '[TEST] Okuma salonu karanlik',
            'Kutuphane 2. kat aydinlatma arizali.', 'Merkez Kutuphane', v_vec_benzer)
    RETURNING id, ana_sikayet_id INTO v_benzer_id, v_ana_kontrol;

    SELECT destek_sayisi INTO v_destek_kontrol FROM sikayet WHERE id = v_ana_id;
    IF v_ana_kontrol <> v_ana_id OR v_destek_kontrol <> 2 THEN
        RAISE EXCEPTION 'SENARYO 2 BASARISIZ: Benzer sikayet birlesmedi veya destek artmadi.';
    END IF;
    RAISE NOTICE 'SENARYO 2 BASARILI: Benzer sikayet #% otomatik #% ana kaydina baglandi (destek=%).', v_benzer_id, v_ana_id, v_destek_kontrol;

    -- SENARYO 3: Anlamca farkli sikayetin baglanmamasi (negatif test)
    INSERT INTO sikayet (bildiren_id, kategori_id, baslik, metin, konum, embedding)
    VALUES (v_bildiren_id, v_kategori_id, '[TEST] Yemekhane muslugu damlatiyor',
            'Lavabodaki musluk kapanmiyor.', 'Yemekhane', v_vec_farkli)
    RETURNING id, ana_sikayet_id INTO v_farkli_id, v_ana_kontrol;

    IF v_ana_kontrol IS NOT NULL THEN
        RAISE EXCEPTION 'SENARYO 3 BASARISIZ: Farkli sikayet yanlislikla ana kayda baglandi.';
    END IF;
    RAISE NOTICE 'SENARYO 3 BASARILI: Farkli sikayet #% bagimsiz ana kayit olarak acildi.', v_farkli_id;

    -- SENARYO 4: Alt sikayete verilen destegin ana sikayete yonlenmesi
    INSERT INTO destek (kullanici_id, sikayet_id) VALUES (v_gorevli_id, v_benzer_id);
    SELECT destek_sayisi INTO v_destek_kontrol FROM sikayet WHERE id = v_ana_id;
    IF v_destek_kontrol <> 3 THEN
        RAISE EXCEPTION 'SENARYO 4 BASARISIZ: Destek ana sikayete yansimadi.';
    END IF;
    RAISE NOTICE 'SENARYO 4 BASARILI: Alt sikayete verilen destek ana sikayete yonlendi (destek=%).', v_destek_kontrol;

    -- SENARYO 5: Ilk yanit gelince durumun otomatik 'inceleniyor' olmasi
    INSERT INTO yanit (sikayet_id, gorevli_id, metin)
    VALUES (v_ana_id, v_gorevli_id, 'Teknik ekip yonlendirildi, kontrol ediliyor.');
    SELECT durum INTO v_durum_kontrol FROM sikayet WHERE id = v_ana_id;
    IF v_durum_kontrol <> 'inceleniyor' THEN
        RAISE EXCEPTION 'SENARYO 5 BASARISIZ: Ilk yanit sonrasi durum inceleniyor olmadi.';
    END IF;
    RAISE NOTICE 'SENARYO 5 BASARILI: Ilk yanit eklendi, durum otomatik inceleniyor oldu.';

    -- SENARYO 6: SLA suresi asilan talebin CALL sp_sla_devret() ile ust birime devri
    UPDATE sikayet SET son_tarih = NOW() - INTERVAL '2 hours' WHERE id = v_farkli_id;
    CALL sp_sla_devret();
    SELECT birim_id INTO v_birim_kontrol FROM sikayet WHERE id = v_farkli_id;
    IF v_birim_kontrol <> v_rektorluk_id THEN
        RAISE EXCEPTION 'SENARYO 6 BASARISIZ: sp_sla_devret ust birime devretmedi.';
    END IF;
    RAISE NOTICE 'SENARYO 6 BASARILI: SLA asan sikayet #% Rektorluk birimine devredildi.', v_farkli_id;

    -- SENARYO 7: Ana sikayet cozulunce bagli sikayetin de cozulmesi + durum_gecmisi kontrolu
    UPDATE sikayet SET durum = 'cozuldu' WHERE id = v_ana_id;
    SELECT durum INTO v_durum_kontrol FROM sikayet WHERE id = v_benzer_id;
    SELECT COUNT(*) INTO v_gecmis_sayisi FROM durum_gecmisi WHERE sikayet_id IN (v_ana_id, v_benzer_id, v_farkli_id);
    IF v_durum_kontrol <> 'cozuldu' OR v_gecmis_sayisi < 7 THEN
        RAISE EXCEPTION 'SENARYO 7 BASARISIZ: Bagli sikayet cozulmedi veya durum_gecmisi eksik (kayit=%).', v_gecmis_sayisi;
    END IF;
    RAISE NOTICE 'SENARYO 7 BASARILI: Ana sikayet cozulunce bagli sikayet #% de cozuldu. Toplam durum_gecmisi=%', v_benzer_id, v_gecmis_sayisi;
END;
$$;

ROLLBACK;
