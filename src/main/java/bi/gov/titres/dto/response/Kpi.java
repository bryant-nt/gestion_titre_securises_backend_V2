package bi.gov.titres.dto.response;

import java.util.List;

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
