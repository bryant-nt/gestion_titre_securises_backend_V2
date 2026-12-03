package bi.gov.titres.dto.response;

import java.util.List;

public record StatistiquesPv(long totalPv, List<ProvinceResume> provinces, List<MilieuInfo> milieux) {
}
