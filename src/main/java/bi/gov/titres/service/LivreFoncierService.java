package bi.gov.titres.service;

import bi.gov.titres.dto.response.TitreListItem;
import bi.gov.titres.entity.ParametreSysteme;
import bi.gov.titres.repository.ParametreSystemeRepository;
import bi.gov.titres.repository.TitreFoncierRepository;
import bi.gov.titres.security.SecurityUtils;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Numérotation du livre foncier pour les premières délivrances : le volume courant (ex. « E DXLVI »)
 * et le prochain folio sont dans les paramètres ; chaque volume compte LIVRE_FOLIOS_PAR_VOLUME folios (200),
 * après quoi on passe au volume suivant (E DXLVI → E DXLVII) en repartant du folio 1.
 * <p>
 * Pour un remplacement, l'agent saisit le volume et le folio de l'ancien titre : rien n'est proposé ni consommé.
 */
@Service
@RequiredArgsConstructor
public class LivreFoncierService {

    public static final String VOLUME = "LIVRE_VOLUME_COURANT";
    public static final String FOLIO = "LIVRE_PROCHAIN_FOLIO";
    public static final String FOLIOS_PAR_VOLUME = "LIVRE_FOLIOS_PAR_VOLUME";

    private final ParametreService parametreService;
    private final ParametreSystemeRepository parametreRepository;
    private final TitreFoncierRepository titreRepository;
    private final bi.gov.titres.mapper.TitreMapper titreMapper;

    public record Position(String volume, String folio, int foliosParVolume, boolean configure) {
    }

    /** Un volume du livre foncier et son remplissage. */
    public record VolumeResume(String volume, long nombreTitres, int foliosParVolume, boolean courant) {
    }

    /** Tous les titres d'un volume, rangés par folio. */
    public record VolumeDetail(String volume, int foliosParVolume, boolean courant, String prochainFolio,
                               List<TitreListItem> titres) {
    }

    /** Volumes, du plus récent au plus ancien (E DXLVII avant E DXLVI). */
    @Transactional(readOnly = true)
    public List<VolumeResume> volumes() {
        int max = Math.max(1, parametreService.getInt(FOLIOS_PAR_VOLUME, 200));
        String courant = normaliser(parametreService.get(VOLUME, ""));
        Map<String, Long> parVolume = new LinkedHashMap<>();
        for (Object[] o : titreRepository.volumes()) parVolume.merge(normaliser((String) o[0]), (Long) o[1], Long::sum);
        if (!courant.isEmpty()) parVolume.putIfAbsent(courant, 0L);
        return parVolume.entrySet().stream()
                .sorted(Comparator.comparing((Map.Entry<String, Long> e) -> prefixe(e.getKey()))
                        .thenComparing(e -> rang(e.getKey()), Comparator.reverseOrder()))
                .map(e -> new VolumeResume(e.getKey(), e.getValue(), max, e.getKey().equals(courant)))
                .toList();
    }

    @Transactional(readOnly = true)
    public VolumeDetail volume(String volume) {
        String v = normaliser(volume);
        int max = Math.max(1, parametreService.getInt(FOLIOS_PAR_VOLUME, 200));
        Position p = prochain();
        List<TitreListItem> titres = titreRepository.parVolume(v).stream()
                .sorted(Comparator.comparingLong((bi.gov.titres.entity.TitreFoncier t) -> numero(t.getFolio()))
                        .thenComparing(bi.gov.titres.entity.TitreFoncier::getNumeroDossier))
                .map(titreMapper::toListItem).toList();
        return new VolumeDetail(v, max, v.equals(p.volume()), v.equals(p.volume()) ? p.folio() : null, titres);
    }

    private static String prefixe(String v) {
        int i = v.lastIndexOf(' ');
        return i < 0 ? "" : v.substring(0, i);
    }

    /** Valeur du dernier mot : chiffre romain ou nombre. */
    private static long rang(String v) {
        int i = v.lastIndexOf(' ');
        String d = i < 0 ? v : v.substring(i + 1);
        if (d.matches("\\d{1,15}")) return Long.parseLong(d);
        return romainVersEntier(d);
    }

    private static long numero(String folio) {
        if (folio == null) return Long.MAX_VALUE;
        String c = folio.replaceAll("\\D", "");
        return c.isEmpty() || c.length() > 15 ? Long.MAX_VALUE : Long.parseLong(c);
    }

    /** Prochain volume / folio libre (les folios déjà attribués à un titre sont sautés). */
    @Transactional(readOnly = true)
    public Position prochain() {
        String volume = normaliser(parametreService.get(VOLUME, ""));
        int max = Math.max(1, parametreService.getInt(FOLIOS_PAR_VOLUME, 200));
        if (volume.isEmpty()) return new Position("", "", max, false);
        int folio = Math.max(1, parametreService.getInt(FOLIO, 1));
        for (int garde = 0; garde < 10_000; garde++) {
            if (folio > max) {
                volume = volumeSuivant(volume);
                folio = 1;
            }
            if (!titreRepository.existsByVolumeAndFolioAndSupprimeFalseAndIdNot(volume, String.valueOf(folio), -1L)) break;
            folio++;
        }
        return new Position(volume, String.valueOf(folio), max, true);
    }

    /**
     * Appelé à l'enregistrement d'une première délivrance : si le volume / folio utilisé est celui proposé
     * (ou plus loin dans le même volume), le compteur avance au folio suivant.
     */
    @Transactional
    public synchronized void consommer(String volume, String folio) {
        Position p = prochain();
        if (!p.configure() || volume == null || folio == null) return;
        int f;
        try {
            f = Integer.parseInt(folio.trim());
        } catch (NumberFormatException e) {
            return;
        }
        String v = normaliser(volume);
        if (!v.equals(p.volume()) || f < Integer.parseInt(p.folio())) return;
        ecrire(VOLUME, v);
        ecrire(FOLIO, String.valueOf(f + 1));
    }

    private void ecrire(String cle, String valeur) {
        parametreRepository.findByCle(cle).ifPresent((ParametreSysteme p) -> {
            if (valeur.equals(p.getValeur())) return;
            p.setValeur(valeur);
            p.setModifieLe(LocalDateTime.now());
            p.setModifiePar(SecurityUtils.username());
        });
    }

    /** « e  dxlvi » → « E DXLVI » */
    public static String normaliser(String v) {
        return v == null ? "" : v.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
    }

    /** E DXLVI → E DXLVII ; 12 → 13 ; « E 12 » → « E 13 ». */
    public static String volumeSuivant(String volume) {
        String v = normaliser(volume);
        int i = v.lastIndexOf(' ');
        String prefixe = i < 0 ? "" : v.substring(0, i + 1);
        String dernier = i < 0 ? v : v.substring(i + 1);
        if (dernier.matches("\\d+")) return prefixe + (Long.parseLong(dernier) + 1);
        int n = romainVersEntier(dernier);
        if (n > 0) return prefixe + entierVersRomain(n + 1);
        return v + " 2";
    }

    static int romainVersEntier(String s) {
        if (s.isEmpty() || !s.matches("M{0,4}(CM|CD|D?C{0,3})(XC|XL|L?X{0,3})(IX|IV|V?I{0,3})")) return -1;
        String chiffres = "IVXLCDM";
        int[] valeurs = {1, 5, 10, 50, 100, 500, 1000};
        int total = 0;
        for (int k = 0; k < s.length(); k++) {
            int a = valeurs[chiffres.indexOf(s.charAt(k))];
            int b = k + 1 < s.length() ? valeurs[chiffres.indexOf(s.charAt(k + 1))] : 0;
            total += a < b ? -a : a;
        }
        return total;
    }

    static String entierVersRomain(int n) {
        int[] v = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
        String[] r = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < v.length; k++) {
            while (n >= v[k]) {
                sb.append(r[k]);
                n -= v[k];
            }
        }
        return sb.toString();
    }
}
