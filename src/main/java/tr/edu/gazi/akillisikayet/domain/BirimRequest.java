package tr.edu.gazi.akillisikayet.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record BirimRequest(
        @NotBlank @Size(max = 100) String ad,
        @Positive Long ustBirimId
) {
}
