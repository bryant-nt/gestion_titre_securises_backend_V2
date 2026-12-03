package bi.gov.titres.dto.response;

import java.util.List;

public record BlocNoeud(Long id, String code, String libelle, String localisation, String description, boolean actif,
                        long nombreDossiers, long capacite, List<MagasinNoeud> magasins) {
}
