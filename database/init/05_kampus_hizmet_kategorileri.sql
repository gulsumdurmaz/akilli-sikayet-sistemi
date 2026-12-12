-- Mevcut veritabanina yeni kampus hizmetleri birimi ve kategorilerini ekler.
-- Güvenle tekrar çalıştırılabilir. akilli_sikayet veritabaninda çalıştırın.

INSERT INTO birim (ad, ust_birim_id)
SELECT 'Sağlık, Kültür ve Spor Daire Başkanlığı', ust.id
FROM birim ust
WHERE ust.ad = 'Rektörlük'
ON CONFLICT (ad) DO NOTHING;

INSERT INTO kategori (ad, varsayilan_birim_id, sla_saat)
SELECT kategori.ad, birim.id, kategori.sla_saat
FROM (VALUES
    ('Kampüs Temizliği ve Çevre Düzeni', 'Yapı İşleri', 48),
    ('Yemekhane ve Beslenme', 'Sağlık, Kültür ve Spor Daire Başkanlığı', 24),
    ('Spor ve Sosyal Tesisler', 'Sağlık, Kültür ve Spor Daire Başkanlığı', 48)
) AS kategori(ad, birim_ad, sla_saat)
JOIN birim ON birim.ad = kategori.birim_ad
ON CONFLICT (ad) DO NOTHING;

INSERT INTO kullanici (ad, email, sifre_hash, rol_id, birim_id)
SELECT 'SKS Birim Görevlisi', 'sks@gazi.edu.tr', 'gecici_hash', rol.id, birim.id
FROM rol
CROSS JOIN birim
WHERE rol.ad = 'gorevli'
  AND birim.ad = 'Sağlık, Kültür ve Spor Daire Başkanlığı'
ON CONFLICT (email) DO UPDATE
SET ad = EXCLUDED.ad,
    birim_id = EXCLUDED.birim_id;
