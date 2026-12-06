package tr.edu.gazi.akillisikayet.security;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import tr.edu.gazi.akillisikayet.domain.Kullanici;

public class CustomUserDetails implements UserDetails {

    private final Kullanici kullanici;

    public CustomUserDetails(Kullanici kullanici) {
        this.kullanici = kullanici;
    }

    public Kullanici getKullanici() {
        return kullanici;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        String role = "ROLE_" + kullanici.rolAdi().toUpperCase(Locale.ROOT);
        return List.of(new SimpleGrantedAuthority(role));
    }

    @Override
    public String getPassword() {
        return kullanici.sifreHash();
    }

    @Override
    public String getUsername() {
        return kullanici.email();
    }

    @Override
    public boolean isEnabled() {
        return kullanici.aktif();
    }
}