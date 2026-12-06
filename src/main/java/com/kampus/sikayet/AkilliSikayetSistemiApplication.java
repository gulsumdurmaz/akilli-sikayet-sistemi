package com.kampus.sikayet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Akıllı Şikâyet ve Talep Yönetim Sistemi
 * BMT-311 Veri Tabanı Yönetim Sistemleri Dönem Projesi
 *
 * Ekip:
 *  - Merve    : Uygulama katmanı (Spring Boot, güvenlik, arayüz)
 *  - Gülşüm   : Veri tabanı katmanı (şema, trigger, procedure, seed)
 */
@SpringBootApplication
public class AkilliSikayetSistemiApplication {

    public static void main(String[] args) {
        SpringApplication.run(AkilliSikayetSistemiApplication.class, args);
    }
}
