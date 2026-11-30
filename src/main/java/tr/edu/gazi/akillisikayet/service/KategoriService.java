package tr.edu.gazi.akillisikayet.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import tr.edu.gazi.akillisikayet.domain.Kategori;
import tr.edu.gazi.akillisikayet.domain.KategoriRequest;
import tr.edu.gazi.akillisikayet.repository.KategoriRepository;

@Service
public class KategoriService {

    private final KategoriRepository repository;

    public KategoriService(KategoriRepository repository) {
        this.repository = repository;
    }

    public List<Kategori> findAll(String search) {
        return repository.findAll(search);
    }

    public Kategori findById(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Kategori bulunamadi"));
    }

    public Kategori create(KategoriRequest request) {
        long id = repository.insert(
                request.ad(),
                request.varsayilanBirimId(),
                request.slaSaat(),
                request.aktif()
        );
        return findById(id);
    }

    public Kategori update(long id, KategoriRequest request) {
        if (!repository.update(
                id,
                request.ad(),
                request.varsayilanBirimId(),
                request.slaSaat(),
                request.aktif()
        )) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Kategori bulunamadi");
        }
        return findById(id);
    }

    public void delete(long id) {
        if (!repository.delete(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Kategori bulunamadi");
        }
    }
}
