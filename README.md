# Akıllı Şikâyet ve Talep Yönetim Sistemi

Kampüs içindeki şikâyet ve taleplerin kayıt altına alınması, ilgili birimlere yönlendirilmesi ve durumlarının izlenmesi için geliştirilen web tabanlı bir uygulama.

## Proje kapsamı

Mevcut sürüm, PostgreSQL veritabanı üzerinde birim ve kategori yönetimini sağlar. Uygulama; bu kayıtları listelemek, aramak, oluşturmak, güncellemek ve silmek için bir REST API ile temel bir yönetim arayüzü sunar.

Veritabanı modeli ayrıca kullanıcı rolleri, şikâyetler, yanıtlar, durum geçmişi ve destek kayıtları için yapılar içerir. Kimlik doğrulama ve şikâyet yönetimi ekranları henüz ilk sürümün kapsamında değildir.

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

4. İsteğe bağlı doğrulama için `database/tests/smoke_test.sql` dosyasını çalıştırın. Test işlemlerini transaction içinde yürütür ve sonunda `ROLLBACK` ile geri alır.

`01_schema.sql`, pgvector eklentisini etkinleştirmeyi dener. PostgreSQL kurulumunuzda pgvector bulunmuyorsa önce eklentiyi kurun. SQL dosyalarını başka bir veritabanı yerine mutlaka `akilli_sikayet` üzerinde çalıştırdığınızı kontrol edin.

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
| `/api/kategoriler` | Listeleme ve arama (`GET ?q=...`), oluşturma (`POST`), tek kayıt (`GET /{id}`), güncelleme (`PUT /{id}`), silme (`DELETE /{id}`) |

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

> Mevcut API'de kimlik doğrulama ve yetkilendirme bulunmamaktadır. Uygulamayı yalnızca yerel geliştirme ortamında kullanın; herkese açık bir ağa açmayın.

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

Veritabanı tabloları, anahtarları ve ilişkileri için [veri sözlüğüne](database/data_dictionary.md) bakın.
