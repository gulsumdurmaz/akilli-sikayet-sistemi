INSERT INTO rol (ad)
VALUES ('yonetici'), ('gorevli'), ('bildiren')
ON CONFLICT (ad) DO NOTHING;

INSERT INTO birim (ad, ust_birim_id)
VALUES ('Rektorluk', NULL)
ON CONFLICT (ad) DO NOTHING;

INSERT INTO birim (ad, ust_birim_id)
SELECT alt.ad, ust.id
FROM (VALUES
    ('Yapi Isleri'),
    ('Bilgi Islem'),
    ('Ogrenci Isleri')
) AS alt(ad)
CROSS JOIN birim AS ust
WHERE ust.ad = 'Rektorluk'
ON CONFLICT (ad) DO NOTHING;

INSERT INTO kategori (ad, varsayilan_birim_id, sla_saat)
SELECT kategori.ad, birim.id, kategori.sla_saat
FROM (VALUES
    ('Aydinlatma ve Tesisat', 'Yapi Isleri', 48),
    ('Bina ve Mobilya', 'Yapi Isleri', 72),
    ('Ag ve Bilgi Sistemleri', 'Bilgi Islem', 24),
    ('Ogrenci Belge ve Kayit', 'Ogrenci Isleri', 48),
    ('Diger Kampus Hizmetleri', 'Ogrenci Isleri', 72)
) AS kategori(ad, birim_ad, sla_saat)
JOIN birim ON birim.ad = kategori.birim_ad
ON CONFLICT (ad) DO NOTHING;
