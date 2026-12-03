package bi.gov.titres.dto.response;

/** Où se trouve physiquement un dossier, un duplicata ou une fiche. */
public record Emplacement(Long blocId, String blocCode, String blocLibelle, String blocLocalisation,
                          Long magasinId, String magasinCode, String magasinLibelle,
                          Long etagereId, String etagereCode, String etagereLibelle, int nombreNiveaux,
                          int niveau, Long classeurId, String classeurCode, String classeurLibelle, int rang, String texte) {
}
