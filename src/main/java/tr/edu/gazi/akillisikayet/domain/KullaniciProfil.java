package tr.edu.gazi.akillisikayet.domain;

public record KullaniciProfil(
        Long id,
        String ad,
        String email,
        String rol,
        Long birimId
) {
    public static KullaniciProfil from(Kullanici kullanici) {
        return new KullaniciProfil(
                kullanici.id(),
                kullanici.ad(),
                kullanici.email(),
                kullanici.rolAdi(),
                kullanici.birimId()
        );
    }
}