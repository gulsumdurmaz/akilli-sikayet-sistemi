package tr.edu.gazi.akillisikayet.domain;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "E-posta zorunludur.")
        @Email(message = "Gecerli bir e-posta giriniz.")
        String email,

        @NotBlank(message = "Sifre zorunludur.")
        String sifre
) {
}