package bi.gov.titres.dto.response;

import java.util.List;

/**
 * Graphique.
 *
 * @param type    barre, barre-h, empile, ligne, aire, anneau, secteur, polaire, radar
 * @param largeur nombre de colonnes occupées sur une grille de 3 (1, 2 ou 3)
 */
public record Graphe(String id, String titre, String sousTitre, String icone, String type, int largeur,
                     List<String> etiquettes, List<Serie> series) {
}
