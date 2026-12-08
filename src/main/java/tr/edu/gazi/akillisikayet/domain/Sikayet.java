package tr.edu.gazi.akillisikayet.domain;

import java.time.OffsetDateTime;

public record Sikayet(
        Long id,
        Long bildirenId,
        String bildirenAdi,
        String bildirenEmail,
        Long kategoriId,
        String kategoriAdi,
        Long birimId,
        String birimAdi,
        String baslik,
        String metin,
        String konum,
        String durum,
        int oncelik,
        Long anaSikayetId,
        int destekSayisi,
        OffsetDateTime olusturma,
        OffsetDateTime sonTarih
) {
}