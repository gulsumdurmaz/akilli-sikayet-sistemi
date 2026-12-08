package tr.edu.gazi.akillisikayet.security;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import tr.edu.gazi.akillisikayet.repository.KullaniciRepository;

@Component
public class TestUserPasswordInitializer implements CommandLineRunner {

    private final KullaniciRepository kullaniciRepository;
    private final PasswordEncoder passwordEncoder;

    public TestUserPasswordInitializer(KullaniciRepository kullaniciRepository, PasswordEncoder passwordEncoder) {
        this.kullaniciRepository = kullaniciRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
       List<String> testEmails = List.of(
        "admin@gazi.edu.tr",
        "yapi@gazi.edu.tr",
        "bilgi@gazi.edu.tr",
        "ogrenciisleri@gazi.edu.tr",
        "23161718987@gazi.edu.tr"
        );
        for (String email : testEmails) {
            kullaniciRepository.findByEmail(email).ifPresent(k -> {
                if ("gecici_hash".equals(k.sifreHash())) {
                    kullaniciRepository.updatePasswordHash(k.id(), passwordEncoder.encode("123456"));
                }
            });
        }
    }
}