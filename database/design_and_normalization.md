# Veritabanı Tasarımı ve Normalizasyon

Bu belge, uygulamadaki mevcut PostgreSQL şemasını kavramsal, mantıksal ve fiziksel düzeylerde özetler. Uygulanan tablo ve kısıtların ayrıntılı alan listesi için [veri sözlüğüne](data_dictionary.md), gerçek şema için `init/01_schema.sql` dosyasına bakın.

## 1. Kavramsal tasarım

Sistem; kullanıcıların kampüs talepleri oluşturduğu, taleplerin kategori ve sorumlu birimlerle ilişkilendirildiği, görevli yanıtlarının ve durum değişikliklerinin kaydedildiği bir yapıdadır. Temel varlıklar Rol, Kullanıcı, Birim, Kategori ve Şikâyet/Talep'tir. Yanıt ve Durum Geçmişi, bir talebe bağlı olay kayıtlarıdır. Destek, kullanıcı ile talep arasındaki çoktan çoğa ilişkiyi tutar.

Başlıca ilişkiler:

- Bir rol birden fazla kullanıcıya atanabilir; her kullanıcı tek bir role bağlıdır.
- Birim hiyerarşisi `birim.ust_birim_id` ile aynı tablo içinde kurulur.
- Bir kategori varsayılan birime, bir talep ise kategoriye ve güncel sorumlu birime bağlanır.
- Bir talebin birden çok yanıtı ve durum geçmişi kaydı olabilir.
- Bir kullanıcı birden çok talebi destekleyebilir; bir talep de birden çok kullanıcı tarafından desteklenebilir.
- Bir talep, benzer/tekrar kayıtların bağlanması için başka bir talebi ana kayıt olarak gösterebilir.

Mevcut varlık ve ilişkilerin ER görünümü [veri sözlüğünde](data_dictionary.md#er-diyagrami) bulunur.

## 2. Mantıksal tasarım

Mantıksal model ilişkisel tablolara dönüştürülmüştür. Her ana varlığın `id` alanı birincil anahtardır. İlişkiler yabancı anahtarlarla ifade edilir. Kullanıcı e-postası ve rol/birim/kategori adları benzersizdir.

| Tablo | Mantıksal sorumluluk | Anahtar yapısı |
|---|---|---|
| `rol` | Rol tanımları | `id` PK; `ad` UNIQUE |
| `birim` | Birimler ve öz başvurulu üst birim hiyerarşisi | `id` PK; `ust_birim_id` FK |
| `kullanici` | Bildirenler, görevliler ve yöneticiler | `id` PK; `rol_id`, `birim_id` FK; `email` UNIQUE |
| `kategori` | Talep kategorisi, varsayılan birim ve SLA | `id` PK; `varsayilan_birim_id` FK |
| `sikayet` | Talep içeriği, mevcut durum ve sorumlu birim | `id` PK; kullanıcı/kategori/birim FK; `ana_sikayet_id` öz başvurulu FK |
| `yanit` | Talep altındaki resmi yanıtlar | `(sikayet_id, sira_no)` bileşik PK |
| `durum_gecmisi` | Talep durum/birim değişikliklerinin zaman çizgisi | `(sikayet_id, sira_no)` bileşik PK |
| `destek` | Kullanıcı-talep çoktan çoğa bağlantısı ve zamanı | `(kullanici_id, sikayet_id)` bileşik PK |

`yanit` ve `durum_gecmisi`, kimliklerini talep kimliği ile sıra numarasının birleşiminden alan zayıf/bağımlı varlıklardır. `destek`, çoktan çoğa ilişkiyi çözen ilişki tablosudur.

## 3. Normalizasyon

Bu bölümdeki ilk biçim, gerçek veritabanındaki bir tablo değil; olası tek tablo yaklaşımını göstermek için kullanılan örnek bir tasarım taslağıdır.

### Normalleştirilmemiş biçim (UNF)

Tek bir `talep` satırında talep alanlarıyla birlikte `bildiren_adı`, `rol_adı`, `kategori_adı`, `birim_adı`, `yanıtlar[]`, `durum_geçmişi[]` ve `destek_verenler[]` tutulduğunu varsayalım. Tekrarlanan listeler, aynı alana birden fazla değer koyar; kullanıcı, kategori ve birim bilgileri de her talepte tekrar eder.

### Birinci normal form (1NF)

Her hücre tek bir değer içerir ve tekrarlanan gruplar ayrı satırlara/tables ayrılır. Yanıtlar `yanit`, durum olayları `durum_gecmisi`, destek veren kullanıcılar ise `destek` tablosuna taşınır. Böylece bir talep için her yanıt ve olay ayrı kayıt olur.

### İkinci normal form (2NF)

1NF koşuluna ek olarak anahtar olmayan alanlar bileşik anahtarın tamamına bağlı olmalıdır. `yanit` ve `durum_gecmisi` tablolarında kayıt alanları `(sikayet_id, sira_no)` anahtarının tek bir parçasına değil, o talepteki o olay kaydının tamamına aittir. `destek` tablosunda `zaman`, `(kullanici_id, sikayet_id)` eşleşmesine aittir. Kullanıcı, rol, birim ve kategori nitelikleri ilişki tablolarına kopyalanmaz.

### Üçüncü normal form (3NF)

2NF koşuluna ek olarak anahtar olmayan alanlar arasında geçişli bağımlılık bırakılmaz. Rol adı `rol` içinde, birim adı/hiyerarşisi `birim` içinde, kategori adı ve varsayılan birimi `kategori` içinde tutulur; diğer tablolar bunlara kimlikleriyle bağlanır. Örneğin kullanıcı satırında rol adı, talep satırında kategori adı veya birim adı saklanmaz.

### Bilinçli türetilmiş ve anlık görüntü alanları

Şemada `sikayet.destek_sayisi`, `sikayet.oncelik` ve `sikayet.son_tarih` alanları bulunur. Bunlar basitçe temel varlık nitelikleri değildir:

- `destek_sayisi`, tekrar bildirimler ve destek kayıtlarıyla tetikleyiciler tarafından güncellenen bir sayaçtır.
- `oncelik`, benzer talep desteği ve SLA devri gibi kurallarla güncellenir.
- `son_tarih`, talep açılırken kategorinin SLA süresinden hesaplanır; daha sonra devir sırasında yeni hedef zamanı alabilir.

Bu alanlar listeleme/iş akışı performansı ve talep anındaki SLA bilgisini korumak için saklanır. Tetikleyici ve prosedürler tek doğruluk kaynağı olacak şekilde kullanılmalı; yeni yazma yolları eklenirse bu alanların tutarlılığı da korunmalıdır.

## 4. Fiziksel tasarım

Uygulama PostgreSQL ve `pgvector` kullanır. Fiziksel kurallar `init/01_schema.sql` dosyasında uygulanır: `PRIMARY KEY`, `FOREIGN KEY`, `UNIQUE`, `NOT NULL`, `CHECK` ve kimlik üretimi. Talep metni için 768 boyutlu `VECTOR` sütunu tanımlıdır.

Mevcut `EmbeddingService`, önceden eğitilmiş bir dil modeli çağırmaz. Anahtar kelime/kök eşleştirmeleri ve deterministik değerlerle vektör üretir. Bu nedenle benzerlik özelliği proje prototipinde anlamsal arama yaklaşımını gösterir; üretim kalitesinde Türkçe semantik model olarak sunulmamalıdır.

İndeksler rol/birim/kategori bağlantılarında, talep sahibi-kategori-durum-birim aramalarında, açık taleplerin SLA tarihine göre bulunmasında, benzer talep kök bağlantılarında ve yanıt/durum geçmişi sorgularında kullanılır. Ek indeksler ancak gerçek sorgu planları ve veri hacmi gözlenerek eklenmelidir.

Veritabanı davranış katmanları:

- `init/02_triggers.sql`: kategoriye göre birim ve SLA atama, benzer talebi bağlama, geçmiş kaydı açma, destek ve öncelik sayaçlarını güncelleme, ana kayıt çözülünce bağlı kayıtları çözme.
- `init/03_procedures.sql`: SLA'sı geçen kayıtları üst birime aktarma ve rapor/benzerlik sorguları.
- `init/04_seed.sql` ve `init/05_kampus_hizmet_kategorileri.sql`: başlangıç rol, birim, kullanıcı ve kategori verileri.

## 5. UML sınıf diyagramı

```mermaid
classDiagram
    class Rol {
      +BIGINT id
      +VARCHAR ad
    }
    class Birim {
      +BIGINT id
      +VARCHAR ad
      +BIGINT ust_birim_id
    }
    class Kullanici {
      +BIGINT id
      +VARCHAR ad
      +VARCHAR email
      +VARCHAR sifre_hash
      +BOOLEAN aktif
      +BIGINT rol_id
      +BIGINT birim_id
    }
    class Kategori {
      +BIGINT id
      +VARCHAR ad
      +INTEGER sla_saat
      +BOOLEAN aktif
      +BIGINT varsayilan_birim_id
    }
    class Sikayet {
      +BIGINT id
      +VARCHAR baslik
      +TEXT metin
      +VARCHAR konum
      +VECTOR embedding
      +VARCHAR durum
      +SMALLINT oncelik
      +INTEGER destek_sayisi
      +TIMESTAMPTZ son_tarih
      +BIGINT ana_sikayet_id
    }
    class Yanit {
      +BIGINT sikayet_id
      +BIGINT sira_no
      +BIGINT gorevli_id
      +TEXT metin
      +TIMESTAMPTZ zaman
    }
    class DurumGecmisi {
      +BIGINT sikayet_id
      +BIGINT sira_no
      +VARCHAR eski_durum
      +VARCHAR yeni_durum
      +BIGINT eski_birim_id
      +BIGINT yeni_birim_id
      +TIMESTAMPTZ zaman
    }
    class Destek {
      +BIGINT kullanici_id
      +BIGINT sikayet_id
      +TIMESTAMPTZ zaman
    }
    Rol "1" --> "0..*" Kullanici : rolü
    Birim "0..1" --> "0..*" Birim : üst birim
    Birim "0..1" --> "0..*" Kullanici : görevliler
    Birim "1" --> "0..*" Kategori : varsayılan birim
    Kullanici "1" --> "0..*" Sikayet : bildirir
    Kategori "1" --> "0..*" Sikayet : sınıflandırır
    Birim "1" --> "0..*" Sikayet : sorumlu birim
    Sikayet "1" *-- "0..*" Yanit : yanıtlar
    Sikayet "1" *-- "0..*" DurumGecmisi : olaylar
    Kullanici "1" --> "0..*" Yanit : yazar
    Kullanici "1" --> "0..*" Destek : verir
    Sikayet "1" --> "0..*" Destek : alır
    Sikayet "0..1" --> "0..*" Sikayet : ana kayıt / tekrar
```
