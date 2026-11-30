package tr.edu.gazi.akillisikayet.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record KategoriRequest(
        @NotBlank @Size(max = 100) String ad,
        @NotNull @Positive Long varsayilanBirimId,
        @NotNull @Positive Integer slaSaat,
        boolean aktif
) {
}
