package tr.edu.gazi.akillisikayet.api;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import tr.edu.gazi.akillisikayet.domain.Birim;
import tr.edu.gazi.akillisikayet.domain.BirimRequest;
import tr.edu.gazi.akillisikayet.service.BirimService;

@RestController
@RequestMapping("/api/birimler")
public class BirimController {

    private final BirimService service;

    public BirimController(BirimService service) {
        this.service = service;
    }

    @GetMapping
    public List<Birim> findAll(@RequestParam(required = false) String q) {
        return service.findAll(q);
    }

    @GetMapping("/{id}")
    public Birim findById(@PathVariable long id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<Birim> create(@Valid @RequestBody BirimRequest request) {
        Birim created = service.create(request);
        return ResponseEntity.created(URI.create("/api/birimler/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public Birim update(@PathVariable long id, @Valid @RequestBody BirimRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
