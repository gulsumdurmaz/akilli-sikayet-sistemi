package tr.edu.gazi.akillisikayet.domain;

import java.time.OffsetDateTime;
import java.util.List;

public record SikayetDetay(
        Sikayet sikayet,
        List<YanitKaydi> yanitlar,
        List<DurumGecmisiKaydi> gecmis,
        List<BenzerSikayetKaydi> benzerler
) {
    public record YanitKaydi(
            Long siraNo,
            Long gorevliId,
            String gorevliAdi,
            String metin,
            OffsetDateTime zaman
    ) {
    }

    public record DurumGecmisiKaydi(
            Long siraNo,
            String eskiDurum,
            String yeniDurum,
            Long eskiBirimId,
            String eskiBirimAdi,
            Long yeniBirimId,
            String yeniBirimAdi,
            OffsetDateTime zaman
    ) {
    }

    public record BenzerSikayetKaydi(
            Long id,
            String baslik,
            String konum,
            String durum,
            int destekSayisi,
            double benzerlikSkoru
    ) {
    }
}