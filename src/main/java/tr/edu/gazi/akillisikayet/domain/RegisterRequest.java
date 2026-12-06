package tr.edu.gazi.akillisikayet.domain;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Ad soyad zorunludur.")
        @Size(max = 100, message = "Ad soyad en fazla 100 karakter olabilir.")
        String ad,

        @NotBlank(message = "E-posta zorunludur.")
        @Email(message = "Gecerli bir e-posta giriniz.")
        String email,

        @NotBlank(message = "Sifre zorunludur.")
        @Size(min = 6, max = 72, message = "Sifre en az 6 karakter olmalidir.")
        String sifre
) {
}