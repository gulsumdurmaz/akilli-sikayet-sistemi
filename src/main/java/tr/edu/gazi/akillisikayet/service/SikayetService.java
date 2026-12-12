package tr.edu.gazi.akillisikayet.service;

import java.util.List;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import tr.edu.gazi.akillisikayet.domain.Kullanici;
import tr.edu.gazi.akillisikayet.domain.RaporModelleri.BirimRaporu;
import tr.edu.gazi.akillisikayet.domain.RaporModelleri.YogunlukRaporu;
import tr.edu.gazi.akillisikayet.domain.Sikayet;
import tr.edu.gazi.akillisikayet.domain.SikayetDetay;
import tr.edu.gazi.akillisikayet.domain.SikayetFormlari.CreateRequest;
import tr.edu.gazi.akillisikayet.domain.SikayetFormlari.UpdateRequest;
import tr.edu.gazi.akillisikayet.repository.SikayetRepository;

@Service
public class SikayetService {

    private final SikayetRepository repository;
    private final EmbeddingService embeddingService;

    public SikayetService(SikayetRepository repository, EmbeddingService embeddingService) {
        this.repository = repository;
        this.embeddingService = embeddingService;
    }

    public Sikayet create(Kullanici kullanici, CreateRequest request) {
        if (!repository.isCategoryActive(request.kategoriId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seçilen kategori kullanıma kapalı veya bulunamadı.");
        }
        String combinedText = request.baslik() + " " + request.metin() + " " + request.konum();
        String vectorLiteral = embeddingService.toPgVector(combinedText);

        Long id = repository.create(
                kullanici.id(),
                request.kategoriId(),
                request.baslik().trim(),
                request.metin().trim(),
                request.konum().trim(),
                vectorLiteral
        );
        return getOrThrow(id);
    }

    public Sikayet updateReporterComplaint(long id, Kullanici kullanici, UpdateRequest request) {
        Sikayet existing = getOrThrow(id);
        if (!Objects.equals(existing.bildirenId(), kullanici.id())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Sikayet bulunamadi: " + id);
        }
        if (!"acik".equals(existing.durum())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Yalnızca açık talepler düzenlenebilir.");
        }
        String baslik = request.baslik().trim();
        String metin = request.metin().trim();
        String konum = request.konum().trim();
        String vector = embeddingService.toPgVector(baslik + " " + metin + " " + konum);
        if (!repository.updateReporterComplaint(id, kullanici.id(), baslik, metin, konum, vector)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Talep artık düzenlenebilir durumda değil.");
        }
        return getOrThrow(id);
    }

    public void deleteReporterComplaint(long id, Kullanici kullanici) {
        Sikayet existing = getOrThrow(id);
        if (!Objects.equals(existing.bildirenId(), kullanici.id())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Sikayet bulunamadi: " + id);
        }
        if (!"acik".equals(existing.durum())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Yalnızca açık talepler silinebilir.");
        }
        if (!repository.deleteReporterComplaint(id, kullanici.id())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Benzer taleplere bağlı kayıtlar silinemez. Önce bağlı taleplerin durumunu yöneticinizle görüşün.");
        }
    }

    public List<Sikayet> list(
            Kullanici kullanici,
            String kapsam,
            Long birimId,
            Long kategoriId,
            String durum,
            Boolean sadeceAna,
            String q
    ) {
        Long filtreBildirenId = null;
        Long filtreBirimId = birimId;
        Boolean filtreSadeceAna = sadeceAna;

        if ("gorevli".equals(kullanici.rolAdi())) {
            if (kullanici.birimId() == null) {
                return List.of();
            }
            filtreBirimId = kullanici.birimId();
        } else if ("bildiren".equals(kullanici.rolAdi())) {
            if ("benim".equalsIgnoreCase(kapsam)) {
                filtreBildirenId = kullanici.id();
            } else {
                filtreSadeceAna = true;
            }
        }

        List<Sikayet> sonuclar = repository.findAll(filtreBildirenId, filtreBirimId, kategoriId, durum, filtreSadeceAna, q);

        if ("bildiren".equals(kullanici.rolAdi())) {
            return sonuclar.stream().map(this::maskReporter).toList();
        }
        return sonuclar;
    }

    public SikayetDetay getDetay(long id, Kullanici kullanici) {
        Sikayet sikayet = getOrThrow(id);
        if ("gorevli".equals(kullanici.rolAdi())
                && (kullanici.birimId() == null || !Objects.equals(kullanici.birimId(), sikayet.birimId()))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Sikayet bulunamadi: " + id);
        }
        if ("bildiren".equals(kullanici.rolAdi())) {
            sikayet = maskReporter(sikayet);
        }
        return new SikayetDetay(
                sikayet,
                repository.findYanitlar(id),
                repository.findDurumGecmisi(id),
                repository.findBenzerler(id, 5)
        );
    }

    public Sikayet destekle(long id, Kullanici kullanici) {
        Sikayet hedef = getOrThrow(id);
        if (Objects.equals(hedef.bildirenId(), kullanici.id())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Kendi oluşturduğunuz talebe destek veremezsiniz."
            );
        }
        repository.addDestek(kullanici.id(), id);
        Long asilId = hedef.anaSikayetId() != null ? hedef.anaSikayetId() : hedef.id();
        Sikayet asilSikayet = getOrThrow(asilId);
        return "bildiren".equals(kullanici.rolAdi()) ? maskReporter(asilSikayet) : asilSikayet;
    }

    public SikayetDetay yanitEkle(long id, Kullanici kullanici, String metin) {
        Sikayet sikayet = getOrThrow(id);
        checkBirimYetkisi(kullanici, sikayet);
        repository.addYanit(id, kullanici.id(), metin.trim());
        return getDetay(id, kullanici);
    }

    public SikayetDetay durumGuncelle(long id, Kullanici kullanici, String yeniDurum) {
        Sikayet sikayet = getOrThrow(id);
        checkBirimYetkisi(kullanici, sikayet);
        repository.updateDurum(id, yeniDurum);
        return getDetay(id, kullanici);
    }

    public SikayetDetay birimAktar(long id, Kullanici kullanici, Long yeniBirimId) {
        Sikayet sikayet = getOrThrow(id);
        checkBirimYetkisi(kullanici, sikayet);
        repository.updateBirim(id, yeniBirimId);
        return getDetay(id, kullanici);
    }

    public void slaDevret() {
        repository.callSlaDevret();
    }

    public List<BirimRaporu> getBirimRaporu() {
        return repository.getBirimRaporu();
    }

    public List<YogunlukRaporu> getYogunlukRaporu() {
        return repository.getYogunlukRaporu();
    }

    private Sikayet getOrThrow(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sikayet bulunamadi: " + id));
    }

    private Sikayet maskReporter(Sikayet s) {
        return new Sikayet(
                s.id(),
                s.bildirenId(),
                null,
                null,
                s.kategoriId(),
                s.kategoriAdi(),
                s.birimId(),
                s.birimAdi(),
                s.baslik(),
                s.metin(),
                s.konum(),
                s.durum(),
                s.oncelik(),
                s.anaSikayetId(),
                s.destekSayisi(),
                s.olusturma(),
                s.sonTarih()
        );
    }

    private void checkBirimYetkisi(Kullanici kullanici, Sikayet sikayet) {
        if ("yonetici".equals(kullanici.rolAdi())) {
            return;
        }
        if ("gorevli".equals(kullanici.rolAdi())
                && kullanici.birimId() != null
                && Objects.equals(kullanici.birimId(), sikayet.birimId())) {
            return;
        }
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Yalnızca kendi biriminize ait taleplerde işlem yapabilirsiniz."
        );
    }
}
