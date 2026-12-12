package tr.edu.gazi.akillisikayet.api;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import tr.edu.gazi.akillisikayet.domain.Kategori;
import tr.edu.gazi.akillisikayet.domain.KategoriRequest;
import tr.edu.gazi.akillisikayet.service.KategoriService;
import tr.edu.gazi.akillisikayet.security.CustomUserDetails;

@RestController
@RequestMapping("/api/kategoriler")
public class KategoriController {

    private final KategoriService service;

    public KategoriController(KategoriService service) {
        this.service = service;
    }

    @GetMapping
    public List<Kategori> findAll(
            @RequestParam(required = false) String q,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        List<Kategori> kategoriler = service.findAll(q);
        if ("bildiren".equals(userDetails.getKullanici().rolAdi())) {
            return kategoriler.stream().filter(Kategori::aktif).toList();
        }
        return kategoriler;
    }

    @GetMapping("/{id}")
    public Kategori findById(@PathVariable long id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<Kategori> create(@Valid @RequestBody KategoriRequest request) {
        Kategori created = service.create(request);
        return ResponseEntity.created(URI.create("/api/kategoriler/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public Kategori update(@PathVariable long id, @Valid @RequestBody KategoriRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
