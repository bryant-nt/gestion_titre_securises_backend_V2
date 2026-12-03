package bi.gov.titres.controller;

import bi.gov.titres.dto.request.MotifRequest;
import bi.gov.titres.dto.response.MessageResponse;
import bi.gov.titres.entity.DocumentScanne;
import bi.gov.titres.service.DocumentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Documents scannés")
@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    /** Page n du document, convertie en PNG pour la visionneuse. */
    @GetMapping("/{id}/pages/{n}")
    @PreAuthorize("hasAuthority('DOCUMENT_VIEW')")
    public ResponseEntity<byte[]> page(@PathVariable Long id, @PathVariable int n) {
        DocumentScanne d = documentService.charger(id);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.maxAge(10, TimeUnit.MINUTES).cachePrivate())
                .body(documentService.page(d, n));
    }

    @GetMapping("/{id}/fichier")
    @PreAuthorize("hasAuthority('DOCUMENT_VIEW')")
    public ResponseEntity<byte[]> fichier(@PathVariable Long id) {
        DocumentScanne d = documentService.charger(id);
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.parseMediaType(d.getContentType() == null ? "application/octet-stream" : d.getContentType()));
        h.setContentDisposition(ContentDisposition.attachment().filename(d.getNomOriginal()).build());
        return ResponseEntity.ok().headers(h).body(documentService.fichier(d));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('DOCUMENT_DELETE')")
    public MessageResponse supprimer(@PathVariable Long id, @Valid @RequestBody MotifRequest req) {
        documentService.supprimer(id, req.motif());
        return MessageResponse.of("Document envoyé à la corbeille");
    }
}
