# 📢 Akıllı Şikâyet ve Talep Yönetim Sistemi

**BMT-311 Veri Tabanı Yönetim Sistemleri Dönem Projesi**

Kampüs/belediye ortamında vatandaşların ve öğrencilerin serbest metinle bildirdiği arıza ve taleplerin; anlamca benzerlerinin otomatik tespit edilip tek kayıtta birleştirildiği, doğru birime yönlendirildiği ve SLA süresi dolan taleplerin üst birime otomatik devredildiği web uygulaması.

## 🛠️ Teknolojiler

| Katman | Teknoloji |
|---|---|
| Programlama Dili | Java 21 |
| Web Çatısı | Spring Boot 3.5 + Thymeleaf + Bootstrap 5 |
| Güvenlik | Spring Security + BCrypt |
| Veri Tabanı | PostgreSQL 16 + pgvector |
| VT Erişimi | Spring JdbcTemplate / SimpleJdbcCall |
| Anlamsal Vektör | Embedding API (768 boyut) |

## 👥 Ekip ve İş Bölümü

| Üye | Sorumluluk |
|---|---|
| **Merve** | Uygulama katmanı: Spring Boot iskeleti, kimlik doğrulama ve 3 kullanıcı rolü, şikâyet CRUD + arama ekranları, EmbeddingService, admin paneli |
| **Gülşüm** | Veri tabanı katmanı: `sql/schema.sql`, `sql/triggers.sql`, `sql/procedures.sql`, `sql/seed.sql`, ER diyagramı, normalizasyon |

## 📁 Proje Yapısı (planlanan)

```
akilli-sikayet-sistemi/
├── pom.xml                     # Maven yapılandırması
├── src/main/java/com/kampus/sikayet/
│   ├── config/                 # SecurityConfig, EmbeddedConfig
│   ├── controller/             # MVC denetleyicileri
│   ├── service/                # İş mantığı (EmbeddingService, ...)
│   └── repository/             # JdbcTemplate tabanlı veri erişimi
├── src/main/resources/
│   ├── application.properties
│   └── templates/              # Thymeleaf arayüzleri
└── sql/                        # (Gülşüm) şema, trigger, procedure, seed
```

## 🚀 Çalıştırma

### 1. Veri Tabanı (pgvector)

```bash
docker run --name sikayet-db \
  -e POSTGRES_PASSWORD=postgres \
  -p 5432:5432 -d pgvector/pgvector:pg16
```

Ardından pgAdmin 4 ile bağlanıp `sikayet_db` veritabanını oluşturun ve sırasıyla
`sql/schema.sql` → `sql/triggers.sql` → `sql/procedures.sql` → `sql/seed.sql`
dosyalarını çalıştırın.

### 2. Uygulama

```bash
# Windows
mvnw.cmd spring-boot:run

# Linux / macOS
./mvnw spring-boot:run
```

Uygulama: http://localhost:8080

## 📌 Kullanıcı Rolleri

- **Yönetici (Admin):** Birim, kategori, SLA ve kullanıcı yönetimi; SLA devretme; raporlar
- **Birim Görevlisi:** Kendi birimindeki talepleri yanıtlama, durum güncelleme, birimler arası aktarım
- **Bildiren Kişi (Vatandaş/Öğrenci):** Şikâyet oluşturma, takip etme, "Ben de yaşıyorum" desteği, anlamsal arama
