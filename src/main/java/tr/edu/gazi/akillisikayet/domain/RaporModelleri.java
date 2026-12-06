package tr.edu.gazi.akillisikayet.domain;

public final class RaporModelleri {

    private RaporModelleri() {
    }

    public record BirimRaporu(
            Long birimId,
            String birimAdi,
            long toplamTalep,
            long acikTalep,
            long incelenenTalep,
            long cozulenTalep,
            long slaAsanTalep
    ) {
    }

    public record YogunlukRaporu(
            String konum,
            String kategoriAdi,
            long talepSayisi,
            long toplamDestek,
            int maxOncelik
    ) {
    }
}