INSERT INTO rol (ad)
VALUES ('yonetici'), ('gorevli'), ('bildiren')
ON CONFLICT (ad) DO NOTHING;

INSERT INTO birim (ad, ust_birim_id)
VALUES ('Rektörlük', NULL)
ON CONFLICT (ad) DO NOTHING;

INSERT INTO birim (ad, ust_birim_id)
SELECT alt.ad, ust.id
FROM (VALUES
    ('Yapı İşleri'),
    ('Bilgi İşlem'),
    ('Öğrenci İşleri'),
    ('Sağlık, Kültür ve Spor Daire Başkanlığı')
) AS alt(ad)
CROSS JOIN birim AS ust
WHERE ust.ad = 'Rektörlük'
ON CONFLICT (ad) DO NOTHING;

INSERT INTO kategori (ad, varsayilan_birim_id, sla_saat)
SELECT kategori.ad, birim.id, kategori.sla_saat
FROM (VALUES
    ('Aydınlatma ve Tesisat', 'Yapı İşleri', 48),
    ('Bina ve Mobilya', 'Yapı İşleri', 72),
    ('Kampüs Temizliği ve Çevre Düzeni', 'Yapı İşleri', 48),
    ('Ağ ve Bilgi Sistemleri', 'Bilgi İşlem', 24),
    ('Öğrenci Belge ve Kayıt', 'Öğrenci İşleri', 48),
    ('Diğer Kampüs Hizmetleri', 'Öğrenci İşleri', 72),
    ('Yemekhane ve Beslenme', 'Sağlık, Kültür ve Spor Daire Başkanlığı', 24),
    ('Spor ve Sosyal Tesisler', 'Sağlık, Kültür ve Spor Daire Başkanlığı', 48)
) AS kategori(ad, birim_ad, sla_saat)
JOIN birim ON birim.ad = kategori.birim_ad
ON CONFLICT (ad) DO NOTHING;

INSERT INTO kullanici (ad, email, sifre_hash, rol_id, birim_id)
SELECT 'Sistem Yöneticisi', 'admin@gazi.edu.tr', 'gecici_hash', r.id, b.id
FROM rol r, birim b WHERE r.ad = 'yonetici' AND b.ad = 'Rektörlük'
ON CONFLICT (email) DO UPDATE SET ad = 'Sistem Yöneticisi', birim_id = EXCLUDED.birim_id;

INSERT INTO kullanici (ad, email, sifre_hash, rol_id, birim_id)
SELECT 'Ahmet Kaya', 'yapi@gazi.edu.tr', 'gecici_hash', r.id, b.id
FROM rol r, birim b WHERE r.ad = 'gorevli' AND b.ad = 'Yapı İşleri'
ON CONFLICT (email) DO UPDATE SET ad = 'Ahmet Kaya', birim_id = EXCLUDED.birim_id;

INSERT INTO kullanici (ad, email, sifre_hash, rol_id, birim_id)
SELECT 'Mehmet Demir', 'bilgi@gazi.edu.tr', 'gecici_hash', r.id, b.id
FROM rol r, birim b WHERE r.ad = 'gorevli' AND b.ad = 'Bilgi İşlem'
ON CONFLICT (email) DO UPDATE SET ad = 'Mehmet Demir', birim_id = EXCLUDED.birim_id;

INSERT INTO kullanici (ad, email, sifre_hash, rol_id, birim_id)
SELECT 'Ayşe Yılmaz', 'ogrenciisleri@gazi.edu.tr', 'gecici_hash', r.id, b.id
FROM rol r, birim b WHERE r.ad = 'gorevli' AND b.ad = 'Öğrenci İşleri'
ON CONFLICT (email) DO UPDATE SET ad = 'Ayşe Yılmaz', birim_id = EXCLUDED.birim_id;

INSERT INTO kullanici (ad, email, sifre_hash, rol_id, birim_id)
SELECT 'SKS Birim Görevlisi', 'sks@gazi.edu.tr', 'gecici_hash', r.id, b.id
FROM rol r, birim b WHERE r.ad = 'gorevli' AND b.ad = 'Sağlık, Kültür ve Spor Daire Başkanlığı'
ON CONFLICT (email) DO UPDATE SET ad = 'SKS Birim Görevlisi', birim_id = EXCLUDED.birim_id;

INSERT INTO kullanici (ad, email, sifre_hash, rol_id, birim_id)
SELECT 'Zeynep Yılmaz', '23161718987@gazi.edu.tr', 'gecici_hash', r.id, NULL
FROM rol r WHERE r.ad = 'bildiren'
ON CONFLICT (email) DO NOTHING;
