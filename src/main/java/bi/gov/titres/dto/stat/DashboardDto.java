package bi.gov.titres.dto.stat;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Données des tableaux de bord thématiques (titres, impression, archives, cadastre, sécurité).
 * Le serveur décrit chaque indicateur et chaque graphique ; le frontend les dessine.
 */
public final class DashboardDto {

    private DashboardDto() {
    }

    /** Un tableau de bord complet. */
    public record Dashboard(String code, String titre, LocalDateTime genereLe,
                            List<Kpi> kpis, List<Graphe> graphes, List<Tableau> tableaux) {
    }

    /**
     * Indicateur chiffré.
     *
     * @param ton       bleu, vert, marine, orange, violet, rouge, cyan, rose
     * @param tendance  variation en % par rapport à la période précédente (null si sans objet)
     * @param historique 12 dernières valeurs pour la mini-courbe (peut être vide)
     */
    public record Kpi(String libelle, String valeur, String detail, String icone, String ton,
                      Double tendance, List<Long> historique) {
    }

    /**
     * Graphique.
     *
     * @param type    barre, barre-h, empile, ligne, aire, anneau, secteur, polaire, radar
     * @param largeur nombre de colonnes occupées sur une grille de 3 (1, 2 ou 3)
     */
    public record Graphe(String id, String titre, String sousTitre, String icone, String type, int largeur,
                         List<String> etiquettes, List<Serie> series) {
    }

    public record Serie(String nom, List<Number> valeurs, String couleur) {
    }

    /** Petit tableau (listes d'alerte, classements). */
    public record Tableau(String titre, String icone, List<String> colonnes, List<List<String>> lignes, String vide) {
    }
}
