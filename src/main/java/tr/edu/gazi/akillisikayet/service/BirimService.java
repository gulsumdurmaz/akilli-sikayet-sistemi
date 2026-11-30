package tr.edu.gazi.akillisikayet.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import tr.edu.gazi.akillisikayet.domain.Birim;
import tr.edu.gazi.akillisikayet.domain.BirimRequest;
import tr.edu.gazi.akillisikayet.repository.BirimRepository;

@Service
public class BirimService {

    private final BirimRepository repository;

    public BirimService(BirimRepository repository) {
        this.repository = repository;
    }

    public List<Birim> findAll(String search) {
        return repository.findAll(search);
    }

    public Birim findById(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Birim bulunamadi"));
    }

    public Birim create(BirimRequest request) {
        long id = repository.insert(request.ad(), request.ustBirimId());
        return findById(id);
    }

    public Birim update(long id, BirimRequest request) {
        findById(id);
        if (request.ustBirimId() != null
                && (request.ustBirimId() == id || repository.isDescendant(id, request.ustBirimId()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Birim hiyerarsisinde dongu olusturulamaz");
        }
        if (!repository.update(id, request.ad(), request.ustBirimId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Birim bulunamadi");
        }
        return findById(id);
    }

    public void delete(long id) {
        if (!repository.delete(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Birim bulunamadi");
        }
    }
}
