package bi.gov.titres.dto.response;

import java.util.List;

public record HistoriqueResponse(List<JournalAuditResponse> audit, List<ImpressionResponse> impressions,
                                 List<DemandeReimpressionResponse> demandes) {
}
