package tr.edu.gazi.akillisikayet.service;

import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;

@Service
public class EmbeddingService {

    private static final int DIMENSIONS = 768;
    private static final int CONCEPT_OFFSET = 20;
    private static final double PROBLEM_WEIGHT = 3.0;
    private static final double LOCATION_WEIGHT = 1.2;

    private static final Set<String> STOP_WORDS = Set.of(
            "ve", "veya", "ile", "icin", "için", "gibi", "ama", "fakat", "ancak",
            "bu", "su", "şu", "bir", "biri", "birisi", "cok", "çok", "daha", "en",
            "var", "yok", "olan", "oldu", "oluyor", "degil", "değil", "kadar",
            "kat", "blok", "bina", "binalari", "binaları", "sorun", "sorunu",
            "sikayet", "şikayet", "talep", "lütfen", "lutfen", "surekli", "sürekli"
    );

    // Ana sorun eksenleri (yuksek agirlik)
    private static final List<Set<String>> PROBLEM_CONCEPTS = List.of(
            Set.of("isik", "lamba", "ampul", "aydinlatma", "karanlik", "elektrik", "priz", "sigorta", "yanmiyor", "sondu"),
            Set.of("su", "musluk", "lavabo", "tesisat", "boru", "tuvalet", "wc", "akiyor", "damlat", "tikan", "sizinti"),
            Set.of("wifi", "internet", "eduroam", "ag", "baglanti", "kopuyor", "yavas", "modem", "erisim", "sistem"),
            Set.of("kalorifer", "petek", "isitma", "soguk", "sicak", "klima", "havalandirma", "usuyor"),
            Set.of("masa", "sandalye", "sira", "kapi", "pencere", "cam", "tahta", "kirik", "mobilya", "asansor"),
            Set.of("transkript", "belge", "kayit", "obs", "ders", "sinav", "not", "harc", "staj", "ogrenci"),
            Set.of("temizlik", "cop", "kirli", "koku", "bahce", "cevre"),
            Set.of("guvenlik", "kamera", "turnike", "kart", "hirsiz", "kayip", "taciz", "kavga", "kopek")
    );

    // Mekan eksenleri (dusuk agirlik - tek basina alakasiz talepleri birlestirmez)
    private static final List<Set<String>> LOCATION_CONCEPTS = List.of(
            Set.of("kutuphane", "okuma", "salonu"),
            Set.of("yemekhane", "kantin", "kafe"),
            Set.of("amfi", "derslik", "sinif", "laboratuvar")
    );

    public String toPgVector(String text) {
        double[] vector = new double[DIMENSIONS];
        if (text == null || text.isBlank()) {
            vector[0] = 1.0;
            return formatVector(vector, 1.0);
        }

        String lowerTr = text.toLowerCase(Locale.forLanguageTag("tr"));
        String[] rawTokens = lowerTr.split("[^a-zçğıöşü0-9]+");

        boolean[] matchedProblems = new boolean[PROBLEM_CONCEPTS.size()];
        boolean[] matchedLocations = new boolean[LOCATION_CONCEPTS.size()];

        for (String rawToken : rawTokens) {
            if (rawToken.length() < 2 || STOP_WORDS.contains(rawToken)) {
                continue;
            }
            // Saf sayilari (1, 2, 2026 vb.) atla
            if (rawToken.chars().allMatch(Character::isDigit)) {
                continue;
            }

            String token = toAscii(rawToken);
            if (STOP_WORDS.contains(token)) {
                continue;
            }

            for (int i = 0; i < PROBLEM_CONCEPTS.size(); i++) {
                if (!matchedProblems[i] && matchesGroup(token, PROBLEM_CONCEPTS.get(i))) {
                    vector[i] = PROBLEM_WEIGHT;
                    matchedProblems[i] = true;
                }
            }

            int locBase = PROBLEM_CONCEPTS.size();
            for (int i = 0; i < LOCATION_CONCEPTS.size(); i++) {
                if (!matchedLocations[i] && matchesGroup(token, LOCATION_CONCEPTS.get(i))) {
                    vector[locBase + i] = LOCATION_WEIGHT;
                    matchedLocations[i] = true;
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

        return formatVector(vector, norm);
    }

    private boolean matchesGroup(String token, Set<String> keywords) {
        for (String kw : keywords) {
            if (kw.length() <= 3) {
                if (token.equals(kw)) {
                    return true;
                }
            } else if (token.startsWith(kw)) {
                return true;
            }
        }
        return false;
    }

    private String toAscii(String input) {
        return input
                .replace('ç', 'c')
                .replace('ğ', 'g')
                .replace('ı', 'i')
                .replace('ö', 'o')
                .replace('ş', 's')
                .replace('ü', 'u');
    }

    private String formatVector(double[] vector, double norm) {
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
}