package bi.gov.titres.dto.request;

import jakarta.validation.constraints.Size;

public record CommentaireRequest(@Size(max = 1000) String commentaire) {
}
