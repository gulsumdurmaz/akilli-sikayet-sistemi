package tr.edu.gazi.akillisikayet.api;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import tr.edu.gazi.akillisikayet.domain.Sikayet;
import tr.edu.gazi.akillisikayet.domain.SikayetDetay;
import tr.edu.gazi.akillisikayet.domain.SikayetFormlari.BirimAktarRequest;
import tr.edu.gazi.akillisikayet.domain.SikayetFormlari.CreateRequest;
import tr.edu.gazi.akillisikayet.domain.SikayetFormlari.DurumRequest;
import tr.edu.gazi.akillisikayet.domain.SikayetFormlari.YanitRequest;
import tr.edu.gazi.akillisikayet.domain.SikayetFormlari.UpdateRequest;
import tr.edu.gazi.akillisikayet.security.CustomUserDetails;
import tr.edu.gazi.akillisikayet.service.SikayetService;

@RestController
@RequestMapping("/api/sikayetler")
public class SikayetController {

    private final SikayetService service;

    public SikayetController(SikayetService service) {
        this.service = service;
    }

    public record MesajYaniti(String message) {
    }

    @GetMapping
    public List<Sikayet> list(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(required = false) String kapsam,
            @RequestParam(required = false) Long birimId,
            @RequestParam(required = false) Long kategoriId,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) Boolean sadeceAna,
            @RequestParam(required = false) String q
    ) {
        return service.list(userDetails.getKullanici(), kapsam, birimId, kategoriId, durum, sadeceAna, q);
    }

    @GetMapping("/{id}")
    public SikayetDetay getDetay(
            @PathVariable long id,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return service.getDetay(id, userDetails.getKullanici());
    }

    @PostMapping
    public ResponseEntity<Sikayet> create(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody CreateRequest request
    ) {
        Sikayet created = service.create(userDetails.getKullanici(), request);
        return ResponseEntity.created(URI.create("/api/sikayetler/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public Sikayet update(
            @PathVariable long id,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdateRequest request
    ) {
        return service.updateReporterComplaint(id, userDetails.getKullanici(), request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable long id,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        service.deleteReporterComplaint(id, userDetails.getKullanici());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/destek")
    public Sikayet destekle(
            @PathVariable long id,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return service.destekle(id, userDetails.getKullanici());
    }

    @PostMapping("/{id}/yanitlar")
    public SikayetDetay yanitEkle(
            @PathVariable long id,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody YanitRequest request
    ) {
        return service.yanitEkle(id, userDetails.getKullanici(), request.metin());
    }

    @PutMapping("/{id}/durum")
    public SikayetDetay durumGuncelle(
            @PathVariable long id,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody DurumRequest request
    ) {
        return service.durumGuncelle(id, userDetails.getKullanici(), request.durum());
    }

    @PutMapping("/{id}/birim")
    public SikayetDetay birimAktar(
            @PathVariable long id,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody BirimAktarRequest request
    ) {
        return service.birimAktar(id, userDetails.getKullanici(), request.birimId());
    }

    @PostMapping("/sla-devret")
    public MesajYaniti slaDevret() {
        service.slaDevret();
        return new MesajYaniti("SLA suresi gecen talepler ust birime devredildi.");
    }
}
