package bi.gov.titres.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** Crée d'un coup les classeurs d'une étagère : niveaux × classeurs par niveau. */
public record GenererClasseursRequest(@Min(1) @Max(50) int classeursParNiveau, @Min(1) @Max(5000) int capacite) {
}
