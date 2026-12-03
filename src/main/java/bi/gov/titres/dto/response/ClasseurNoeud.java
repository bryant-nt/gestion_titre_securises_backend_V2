package bi.gov.titres.dto.response;

/** nombreDossiers = tout ce qui est rangé dans le classeur (dossiers, duplicatas, fiches). */
public record ClasseurNoeud(Long id, String code, int niveau, int rang, int capacite, String libelle, Long divisionId,
                            String divisionCode, boolean actif, long nombreDossiers) {
}
