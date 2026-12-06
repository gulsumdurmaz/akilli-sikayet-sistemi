package tr.edu.gazi.akillisikayet.domain;

public record Kullanici(
        Long id,
        String ad,
        String email,
        String sifreHash,
        Long rolId,
        String rolAdi,
        Long birimId,
        boolean aktif
) {
}