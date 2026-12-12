# Akıllı Şikâyet ve Talep Yönetim Sistemi

Kampüs içindeki şikâyet ve taleplerin kayıt altına alınması, ilgili birimlere yönlendirilmesi ve durumlarının izlenmesi için geliştirilen web tabanlı bir uygulama.

## Proje kapsamı

Uygulama kampüs şikâyet ve taleplerini kaydeder, ilgili birimlere yönlendirir ve süreçlerini izler. Öğrenci kayıt/giriş ekranı ile görevli giriş ekranı ayrı; oturum açıldıktan sonra rolün yetkilerine göre ortak şikâyet paneli kullanılır. Yönetici, bu panelden birim/kategori yönetimine geçebilir.

Uygulamada kullanıcı, birim, kategori ve şikâyet verileri; şikâyet yanıtları, durum geçmişi ve destek ilişkileri bulunur. Birim ve kategori kayıtları için tam CRUD API'leri vardır. Bildirenler kendi açık şikâyetlerini düzenleyip silebilir; kapalı veya başka taleplere bağlanmış şikâyetler silinemez. Şikâyet panelinde listeleme, arama, destek, yanıt, durum ve birim atama işlemleri de bulunur.

Arayüzlerde kullanılan Gazi Üniversitesi amblemi yerel olarak `src/main/resources/static/images/gazi-universitesi.png` dosyasında tutulur; dosya üniversitenin [resmî logo sayfasından](https://sosyalisler.gazi.edu.tr/view/page/288205/universitemiz-logosu) alınmıştır.

Öğrenci ve personel girişlerinin sol panelinde, Gazi Üniversitesi'nin resmî [yerleşke listesine](https://gazi.edu.tr/view/page/169251) göre hazırlanmış şematik nokta haritası yerel olarak `src/main/resources/static/images/gazi-yerleskeleri-sematik.svg` dosyasında tutulur. Harita görsel amaçlıdır; ölçekli bir yol tarifi değildir.

## Teknoloji yığını

| Teknoloji | Kullanım |
|---|---|
| Java 21 | Uygulama dili |
| Spring Boot | Web ve servis katmanı |
| Spring JDBC | PostgreSQL erişimi |
| PostgreSQL 18 | İlişkisel veritabanı |
| pgvector | Şikâyet metinleri için vektör alanı |
| Maven Wrapper | Derleme ve uygulamayı çalıştırma |

Docker gerekmez. Geliştirme ortamında PostgreSQL yerel olarak çalıştırılır; pgAdmin isteğe bağlı bir yönetim aracıdır.

## Gereksinimler

- Java 21
- PostgreSQL 18
- PostgreSQL için pgvector eklentisi
- İsteğe bağlı: pgAdmin 4

## Veritabanını hazırlama

1. PostgreSQL servisini başlatın ve `akilli_sikayet` adında boş bir veritabanı oluşturun.
2. pgAdmin'de bu veritabanına bağlanıp Query Tool'u açın.
3. `database/init/` içindeki SQL dosyalarını aşağıdaki sırayla, yeni veritabanında birer kez çalıştırın:

   1. `01_schema.sql`
   2. `02_triggers.sql`
   3. `03_procedures.sql`
   4. `04_seed.sql`
   5. `05_kampus_hizmet_kategorileri.sql`

4. İsteğe bağlı doğrulama için `database/tests/smoke_test.sql` veya `database/tests/kalemG_verification_tests.sql` dosyasını çalıştırın. Her iki doğrulama betiği de transaction içinde çalışır ve sonunda `ROLLBACK` ile değişiklikleri geri alır. Doğrulama senaryoları, önce başlangıç verilerinin yüklenmiş olmasını bekler.

`01_schema.sql`, pgvector eklentisini etkinleştirmeyi dener. PostgreSQL kurulumunuzda pgvector bulunmuyorsa önce eklentiyi kurun. SQL dosyalarını başka bir veritabanı yerine mutlaka `akilli_sikayet` üzerinde çalıştırdığınızı kontrol edin.

Mevcut veritabanına yeni kampüs hizmeti kategorilerini eklemek için yalnızca `05_kampus_hizmet_kategorileri.sql` dosyasını çalıştırmanız yeterlidir. Bu dosya tekrar çalıştırıldığında aynı kategori ve birimleri çoğaltmaz. Yerel geliştirme ortamındaki test hesapları yalnızca geliştirme amacıyla kullanılmalıdır.

> Veritabanı parolanızı kaynak dosyalarına, Git'e veya herkese açık mesajlara eklemeyin.

## Uygulamayı çalıştırma

Proje klasöründe PowerShell açın. Aşağıdaki komutlar parolayı güvenli istemden alır; parola kaynak dosyasına yazılmaz:

```powershell
$secure = Read-Host "PostgreSQL parolası" -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new("", $secure).Password
.\mvnw.cmd spring-boot:run
```

Uygulama çalışırken terminal açık kalmalıdır. Durdurmak için `Ctrl+C` kullanın; ardından aynı terminalde ortam değişkenini temizleyin:

```powershell
Remove-Item Env:DB_PASSWORD
```

Varsayılan bağlantı `localhost:5432/akilli_sikayet` ve `postgres` kullanıcısıdır. Gerekirse `DB_URL` ve `DB_USER` ortam değişkenleriyle değiştirilebilir.

## Yönetim arayüzü ve API

Uygulamayı başlattıktan sonra temel yönetim arayüzünü [http://localhost:8080/index.html](http://localhost:8080/index.html) adresinde açın. Arayüz, birim ve kategori kayıtlarını mevcut API üzerinden yönetir.

| Kaynak | İşlemler |
|---|---|
| `/api/birimler` | Listeleme ve arama (`GET ?q=...`), oluşturma (`POST`), tek kayıt (`GET /{id}`), güncelleme (`PUT /{id}`), silme (`DELETE /{id}`) |
| `/api/kategoriler` | Listeleme ve arama (`GET ?q=...`), oluşturma (`POST`), tek kayıt (`GET /{id}`), güncelleme (`PUT /{id}`), silme (`DELETE /{id}`); bildirenlere yalnızca aktif kategoriler döner |
| `/api/sikayetler` | Listeleme/arama, oluşturma, ayrıntı, destek, yanıt, durum ve birim işlemleri; bildirenin kendi açık kaydında güncelleme (`PUT /{id}`) ve silme (`DELETE /{id}`) |
| `/api/raporlar` | Yöneticiye açık birim performansı ve yoğunluk raporları |

Örnek birim isteği:

```json
{
  "ad": "Bilgi İşlem",
  "ustBirimId": 1
}
```

Örnek kategori isteği:

```json
{
  "ad": "Ağ ve Bilgi Sistemleri",
  "varsayilanBirimId": 2,
  "slaSaat": 24,
  "aktif": true
}
```

> Uygulama oturum tabanlı kimlik doğrulama, rol kontrolleri ve CSRF koruması kullanır. Dağıtım öncesinde varsayılan test hesaplarını ve yerel veritabanı parolalarını değiştirin.

## Testler

Proje testlerini çalıştırmak için:

```powershell
.\mvnw.cmd test
```

## Depo yapısı

```text
database/
  data_dictionary.md
  init/       Veritabanı şeması, tetikleyiciler, prosedürler ve başlangıç verileri
  tests/      SQL doğrulama senaryoları
src/
  main/       Spring Boot uygulaması ve statik yönetim arayüzü
  test/       Otomatik testler
```

Veritabanı tabloları, anahtarları ve ilişkileri için [veri sözlüğüne](database/data_dictionary.md); kavramsal/mantıksal/fiziksel tasarım, normalizasyon ve UML özeti için [veritabanı tasarım belgesine](database/design_and_normalization.md) bakın.
