package tr.edu.gazi.akillisikayet.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityContextRepository securityContextRepository
    ) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .securityContext(sc -> sc.securityContextRepository(securityContextRepository))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/index.html", "/login.html", "/personel.html", "/sikayetler.html", "/css/**", "/js/**").permitAll()
                        .requestMatchers("/api/auth/login", "/api/auth/register", "/api/auth/logout").permitAll()
                        // Birim ve kategori listesini giris yapan herkes gorebilir; degistirmeyi sadece yonetici yapar
                        .requestMatchers(HttpMethod.GET, "/api/birimler/**", "/api/kategoriler/**").authenticated()
                        .requestMatchers("/api/birimler/**", "/api/kategoriler/**").hasRole("YONETICI")
                        // SLA devretme ve raporlar sadece yoneticiye acik
                        .requestMatchers("/api/raporlar/**", "/api/sikayetler/sla-devret").hasRole("YONETICI")
                        // Sikayet olusturma ve destek verme sadece bildiren rolune acik
                        .requestMatchers(HttpMethod.POST, "/api/sikayetler", "/api/sikayetler/*/destek").hasRole("BILDIREN")
                        // Durum guncelleme, birim aktarimi ve yanit yazma gorevli veya yoneticiye acik
                        .requestMatchers(HttpMethod.PUT, "/api/sikayetler/*/durum", "/api/sikayetler/*/birim")
                                .hasAnyRole("GOREVLI", "YONETICI")
                        .requestMatchers(HttpMethod.POST, "/api/sikayetler/*/yanitlar")
                                .hasAnyRole("GOREVLI", "YONETICI")
                        // Diger tum /api istekleri giris gerektirir
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().permitAll()
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, e) -> {
                            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            res.getWriter().write("{\"error\":\"Oturum acmaniz gerekiyor.\"}");
                        })
                        .accessDeniedHandler((req, res, e) -> {
                            res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            res.getWriter().write("{\"error\":\"Bu islem icin yetkiniz yok.\"}");
                        })
                );

        return http.build();
    }
}