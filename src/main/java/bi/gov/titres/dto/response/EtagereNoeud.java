package bi.gov.titres.dto.response;

import java.util.List;

public record EtagereNoeud(Long id, String code, String libelle, int nombreNiveaux, String description, boolean actif,
                           long nombreDossiers, long capacite, List<ClasseurNoeud> classeurs) {
}
