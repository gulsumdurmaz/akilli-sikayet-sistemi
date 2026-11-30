# Veri Sozlugu

Bu sozluk, `database/init/01_schema.sql` icindeki fiziksel semayi aciklar. `PK` birincil anahtari, `FK` yabanci anahtari belirtir.

## `rol`

| Alan | Tur | Kurallar | Aciklama |
|---|---|---|---|
| `id` | BIGINT | PK, identity | Rol kimligi |
| `ad` | VARCHAR(30) | NOT NULL, UNIQUE | `yonetici`, `gorevli` veya `bildiren` |

## `birim`

| Alan | Tur | Kurallar | Aciklama |
|---|---|---|---|
| `id` | BIGINT | PK, identity | Birim kimligi |
| `ad` | VARCHAR(100) | NOT NULL, UNIQUE | Birim adi |
| `ust_birim_id` | BIGINT | FK -> `birim.id`, ON DELETE SET NULL | Birimin ust birimi; NULL ise kok birim |

## `kullanici`

| Alan | Tur | Kurallar | Aciklama |
|---|---|---|---|
| `id` | BIGINT | PK, identity | Kullanici kimligi |
| `ad` | VARCHAR(100) | NOT NULL | Kullanici adi |
| `email` | VARCHAR(120) | NOT NULL, UNIQUE | Giris e-posta adresi |
| `sifre_hash` | VARCHAR(255) | NOT NULL | Uygulama tarafinda BCrypt ile uretilen hash |
| `rol_id` | BIGINT | NOT NULL, FK -> `rol.id`, ON DELETE RESTRICT | Kullanici rolu |
| `birim_id` | BIGINT | FK -> `birim.id`, ON DELETE SET NULL | Gorevlinin bagli oldugu birim |
| `aktif` | BOOLEAN | NOT NULL, DEFAULT TRUE | Hesabin kullanima acik olup olmadigi |
| `olusturma` | TIMESTAMPTZ | NOT NULL, DEFAULT NOW() | Hesap olusturulma zamani |

## `kategori`

| Alan | Tur | Kurallar | Aciklama |
|---|---|---|---|
| `id` | BIGINT | PK, identity | Kategori kimligi |
| `ad` | VARCHAR(100) | NOT NULL, UNIQUE | Sikayet kategorisi |
| `varsayilan_birim_id` | BIGINT | NOT NULL, FK -> `birim.id`, ON DELETE RESTRICT | Kategorinin ilk sorumlu birimi |
| `sla_saat` | INTEGER | NOT NULL, CHECK > 0 | Cozum icin hedef sure |
| `aktif` | BOOLEAN | NOT NULL, DEFAULT TRUE | Kategorinin yeni kayitlarda kullanilip kullanilamayacagi |

## `sikayet`

| Alan | Tur | Kurallar | Aciklama |
|---|---|---|---|
| `id` | BIGINT | PK, identity | Sikayet kimligi |
| `bildiren_id` | BIGINT | NOT NULL, FK -> `kullanici.id`, ON DELETE RESTRICT | Kaydi acan kullanici |
| `kategori_id` | BIGINT | NOT NULL, FK -> `kategori.id`, ON DELETE RESTRICT | Sikayet kategorisi |
| `birim_id` | BIGINT | NOT NULL, FK -> `birim.id`, ON DELETE RESTRICT | Atanmis sorumlu birim; trigger bos degeri kategori birimine atar |
| `baslik` | VARCHAR(150) | NOT NULL | Kisa baslik |
| `metin` | TEXT | NOT NULL | Sikayetin aciklamasi |
| `konum` | VARCHAR(150) | NOT NULL | Kampus icindeki konum |
| `embedding` | VECTOR(768) | NULL | Metnin anlamsal vektor temsili |
| `durum` | VARCHAR(20) | NOT NULL, DEFAULT `acik`, CHECK | `acik`, `inceleniyor` veya `cozuldu` |
| `oncelik` | SMALLINT | NOT NULL, DEFAULT 1, CHECK 1..5 | Isleme onceligi |
| `ana_sikayet_id` | BIGINT | FK -> `sikayet.id`, ON DELETE SET NULL | Benzer tekrar kayitlarinin baglandigi kok sikayet |
| `destek_sayisi` | INTEGER | NOT NULL, DEFAULT 1, CHECK >= 1 | Bildirim ve desteklerin toplami |
| `olusturma` | TIMESTAMPTZ | NOT NULL, DEFAULT NOW() | Kayit zamani |
| `son_tarih` | TIMESTAMPTZ | NOT NULL | Kategori SLA'sindan hesaplanan son tarih |

## `yanit` (zayif varlik)

| Alan | Tur | Kurallar | Aciklama |
|---|---|---|---|
| `sikayet_id` | BIGINT | PK parcasi, FK -> `sikayet.id`, ON DELETE CASCADE | Yanitin bagli oldugu sikayet |
| `sira_no` | BIGINT | PK parcasi, identity | Sikayet icindeki yanit sirasi |
| `gorevli_id` | BIGINT | NOT NULL, FK -> `kullanici.id`, ON DELETE RESTRICT | Yaniti yazan gorevli |
| `metin` | TEXT | NOT NULL | Yanit icerigi |
| `zaman` | TIMESTAMPTZ | NOT NULL, DEFAULT NOW() | Yanit zamani |

Birincil anahtar `(sikayet_id, sira_no)` seklindedir.

## `durum_gecmisi` (zayif varlik)

| Alan | Tur | Kurallar | Aciklama |
|---|---|---|---|
| `sikayet_id` | BIGINT | PK parcasi, FK -> `sikayet.id`, ON DELETE CASCADE | Degisimin ait oldugu sikayet |
| `sira_no` | BIGINT | PK parcasi, identity | Sikayet icindeki gecmis sirasi |
| `eski_durum` | VARCHAR(20) | NULL veya durum CHECK'i | Onceki durum; ilk kayitta NULL |
| `yeni_durum` | VARCHAR(20) | NOT NULL, durum CHECK'i | Yeni durum |
| `eski_birim_id` | BIGINT | FK -> `birim.id`, ON DELETE SET NULL | Onceki sorumlu birim |
| `yeni_birim_id` | BIGINT | FK -> `birim.id`, ON DELETE SET NULL | Yeni sorumlu birim |
| `zaman` | TIMESTAMPTZ | NOT NULL, DEFAULT NOW() | Degisim zamani |

Birincil anahtar `(sikayet_id, sira_no)` seklindedir.

## `destek` (M:N iliski tablosu)

| Alan | Tur | Kurallar | Aciklama |
|---|---|---|---|
| `kullanici_id` | BIGINT | PK parcasi, FK -> `kullanici.id`, ON DELETE CASCADE | Destek veren kullanici |
| `sikayet_id` | BIGINT | PK parcasi, FK -> `sikayet.id`, ON DELETE CASCADE | Destek verilen kok sikayet |
| `zaman` | TIMESTAMPTZ | NOT NULL, DEFAULT NOW() | Destek zamani |

Birincil anahtar `(kullanici_id, sikayet_id)` ayni kullanicinin ayni sikayete birden fazla destek vermesini engeller.

## Temel iliskiler

- `rol` 1:N `kullanici`
- `birim` 1:N `kullanici`, `kategori` ve `sikayet`
- `birim` 1:N `birim` (ust/alt birim)
- `kategori` 1:N `sikayet`
- `kullanici` 1:N `sikayet` (bildiren) ve `yanit` (gorevli)
- `sikayet` 1:N `yanit` ve `durum_gecmisi`
- `sikayet` 1:N `sikayet` (ana kayit/tekrar kaydi)
- `kullanici` M:N `sikayet` (`destek` araciligiyla)

## ER diyagrami

```mermaid
erDiagram
    ROL ||--o{ KULLANICI : yetkilendirir
    BIRIM o|--o{ BIRIM : ust_birimidir
    BIRIM o|--o{ KULLANICI : gorev_yeri
    BIRIM ||--o{ KATEGORI : varsayilan_birimi
    BIRIM ||--o{ SIKAYET : sorumludur
    KULLANICI ||--o{ SIKAYET : bildirir
    KATEGORI ||--o{ SIKAYET : siniflandirir
    SIKAYET o|--o{ SIKAYET : benzer_tekrar
    SIKAYET ||--o{ YANIT : yanitlanir
    KULLANICI ||--o{ YANIT : yazar
    SIKAYET ||--o{ DURUM_GECMISI : izlenir
    KULLANICI ||--o{ DESTEK : destekler
    SIKAYET ||--o{ DESTEK : destek_alir

    ROL {
        bigint id PK
        varchar ad UK
    }
    BIRIM {
        bigint id PK
        varchar ad UK
        bigint ust_birim_id FK
    }
    KULLANICI {
        bigint id PK
        varchar email UK
        bigint rol_id FK
        bigint birim_id FK
    }
    KATEGORI {
        bigint id PK
        bigint varsayilan_birim_id FK
        integer sla_saat
    }
    SIKAYET {
        bigint id PK
        bigint bildiren_id FK
        bigint kategori_id FK
        bigint birim_id FK
        bigint ana_sikayet_id FK
    }
    YANIT {
        bigint sikayet_id PK, FK
        bigint sira_no PK
        bigint gorevli_id FK
    }
    DURUM_GECMISI {
        bigint sikayet_id PK, FK
        bigint sira_no PK
        varchar yeni_durum
    }
    DESTEK {
        bigint kullanici_id PK, FK
        bigint sikayet_id PK, FK
        timestamptz zaman
    }
```
