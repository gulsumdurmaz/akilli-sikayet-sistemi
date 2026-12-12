package tr.edu.gazi.akillisikayet.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class SikayetFormlari {

    private SikayetFormlari() {
    }

    public record CreateRequest(
            @NotNull(message = "Kategori secimi zorunludur.")
            Long kategoriId,

            @NotBlank(message = "Baslik zorunludur.")
            @Size(max = 150, message = "Baslik en fazla 150 karakter olabilir.")
            String baslik,

            @NotBlank(message = "Sikayet metni zorunludur.")
            String metin,

            @NotBlank(message = "Konum bilgisi zorunludur.")
            @Size(max = 150, message = "Konum en fazla 150 karakter olabilir.")
            String konum
    ) {
    }

    public record UpdateRequest(
            @NotBlank(message = "Baslik zorunludur.")
            @Size(max = 150, message = "Baslik en fazla 150 karakter olabilir.")
            String baslik,

            @NotBlank(message = "Sikayet metni bos olamaz.")
            String metin,

            @NotBlank(message = "Konum bilgisi zorunludur.")
            @Size(max = 150, message = "Konum en fazla 150 karakter olabilir.")
            String konum
    ) {
    }

    public record YanitRequest(
            @NotBlank(message = "Yanit metni bos olamaz.")
            String metin
    ) {
    }

    public record DurumRequest(
            @NotBlank(message = "Durum zorunludur.")
            @Pattern(regexp = "acik|inceleniyor|cozuldu",
                     message = "Durum yalnizca acik, inceleniyor veya cozuldu olabilir.")
            String durum
    ) {
    }

    public record BirimAktarRequest(
            @NotNull(message = "Yeni birim ID zorunludur.")
            Long birimId
    ) {
    }
}
