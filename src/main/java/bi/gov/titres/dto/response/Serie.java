package bi.gov.titres.dto.response;

import java.util.List;

public record Serie(String nom, List<Number> valeurs, String couleur) {
}
