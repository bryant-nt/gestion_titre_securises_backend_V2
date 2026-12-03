package bi.gov.titres.dto.response;

import java.util.List;

/** Textes du titre tels qu'ils seront imprimés (aperçu rapide sans PDF). */
public record TextesApercuResponse(List<String> paragraphes, String mentionCroquis, String annotation,
                                   String delivrance, String anneeLettres) {
}
