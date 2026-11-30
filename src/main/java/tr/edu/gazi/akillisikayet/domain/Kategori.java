package tr.edu.gazi.akillisikayet.domain;

public record Kategori(
        Long id,
        String ad,
        Long varsayilanBirimId,
        String varsayilanBirimAdi,
        int slaSaat,
        boolean aktif
) {
}
