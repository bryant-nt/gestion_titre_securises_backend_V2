package bi.gov.titres.dto.response;

import java.util.List;
import java.util.Map;

public record TableauDeBordResponse(
        long totalTitres,
        Map<String, Long> parStatut,
        long imprimes,
        long reimpressions,
        long demandesEnAttente,
        long documents,
        long utilisateursActifs,
        long connexionsAujourdhui,
        long echecsConnexionAujourdhui,
        long elementsCorbeille,
        List<Libelle> parCommune,
        List<Libelle> parIndexeur,
        List<Serie> evolution,
        List<JournalAuditResponse> activiteRecente) {

    public record Libelle(String libelle, long valeur) {
    }

    /** Évolution mensuelle : titres indexés et titres imprimés. */
    public record Serie(String mois, long indexes, long imprimes) {
    }
}
