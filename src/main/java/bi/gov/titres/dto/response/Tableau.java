package bi.gov.titres.dto.response;

import java.util.List;

/** Petit tableau (listes d'alerte, classements). */
public record Tableau(String titre, String icone, List<String> colonnes, List<List<String>> lignes, String vide) {
}
