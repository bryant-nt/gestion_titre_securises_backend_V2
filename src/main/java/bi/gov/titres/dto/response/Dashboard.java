package bi.gov.titres.dto.response;

import java.time.LocalDateTime;
import java.util.List;

/** Un tableau de bord complet. */
public record Dashboard(String code, String titre, LocalDateTime genereLe,
                        List<Kpi> kpis, List<Graphe> graphes, List<Tableau> tableaux) {
}
