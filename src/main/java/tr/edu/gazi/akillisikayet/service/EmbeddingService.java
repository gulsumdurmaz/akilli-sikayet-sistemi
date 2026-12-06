package tr.edu.gazi.akillisikayet.service;

import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;

@Service
public class EmbeddingService {

    private static final int DIMENSIONS = 768;
    private static final int CONCEPT_OFFSET = 20;

    // Kampus sikayetlerinde es anlamli ifadelerin ayni eksende toplanmasi icin kavram gruplari
    private static final List<Set<String>> CONCEPT_GROUPS = List.of(
            Set.of("isik", "lamba", "ampul", "aydinlatma", "karanlik", "elektrik", "priz", "sigorta", "yanmiyor", "sondu"),
            Set.of("su", "musluk", "lavabo", "tesisat", "boru", "tuvalet", "wc", "akiyor", "damlat", "tikan", "sizinti"),
            Set.of("wifi", "internet", "eduroam", "ag", "baglanti", "kopuyor", "yavas", "modem", "erisim", "sistem"),
            Set.of("kalorifer", "petek", "isitma", "soguk", "sicak", "klima", "havalandirma", "usuyor"),
            Set.of("masa", "sandalye", "sira", "kapi", "pencere", "cam", "tahta", "kirik", "mobilya", "asansor"),
            Set.of("transkript", "belge", "kayit", "obs", "ders", "sinav", "not", "harc", "staj", "ogrenci"),
            Set.of("kutuphane", "okuma", "salonu"),
            Set.of("yemekhane", "kantin", "kafe"),
            Set.of("amfi", "derslik", "sinif", "lab", "laboratuvar", "fakulte", "kat"),
            Set.of("temizlik", "cop", "kirli", "koku", "bahce", "cevre")
    );

    public String toPgVector(String text) {
        double[] vector = new double[DIMENSIONS];
        String normalized = normalizeTurkish(text);
        String[] tokens = normalized.split("[^a-z0-9]+");

        boolean[] matchedConcepts = new boolean[CONCEPT_GROUPS.size()];

        for (String token : tokens) {
            if (token.length() < 2) {
                continue;
            }
            for (int c = 0; c < CONCEPT_GROUPS.size(); c++) {
                if (!matchedConcepts[c] && matchesGroup(token, CONCEPT_GROUPS.get(c))) {
                    vector[c] = 4.0;
                    matchedConcepts[c] = true;
                }
            }
            String stem = token.length() > 5 ? token.substring(0, 5) : token;
            int bucket = CONCEPT_OFFSET + Math.floorMod(stem.hashCode(), DIMENSIONS - CONCEPT_OFFSET);
            vector[bucket] += 1.0;
        }

        double norm = 0.0;
        for (double v : vector) {
            norm += v * v;
        }
        norm = Math.sqrt(norm);

        if (norm == 0.0) {
            vector[0] = 1.0;
            norm = 1.0;
        }

        StringBuilder sb = new StringBuilder(DIMENSIONS * 8);
        sb.append('[');
        for (int i = 0; i < DIMENSIONS; i++) {
            if (i > 0) {
                sb.append(',');
            }
            double val = vector[i] / norm;
            if (val == 0.0) {
                sb.append('0');
            } else {
                sb.append(String.format(Locale.US, "%.6f", val));
            }
        }
        sb.append(']');
        return sb.toString();
    }

    private boolean matchesGroup(String token, Set<String> keywords) {
        for (String kw : keywords) {
            if (token.startsWith(kw) || kw.startsWith(token)) {
                return true;
            }
        }
        return false;
    }

    private String normalizeTurkish(String input) {
        if (input == null) {
            return "";
        }
        return input.toLowerCase(Locale.forLanguageTag("tr"))
                .replace('ç', 'c')
                .replace('ğ', 'g')
                .replace('ı', 'i')
                .replace('İ', 'i')
                .replace('ö', 'o')
                .replace('ş', 's')
                .replace('ü', 'u');
    }
}