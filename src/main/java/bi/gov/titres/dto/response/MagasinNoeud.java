package bi.gov.titres.dto.response;

import java.util.List;

public record MagasinNoeud(Long id, String code, String libelle, String vocation, String vocationLibelle, String description,
                           boolean actif, long nombreDossiers, long capacite, List<EtagereNoeud> etageres) {
}
