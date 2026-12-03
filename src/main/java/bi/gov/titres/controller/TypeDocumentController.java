package bi.gov.titres.controller;

import bi.gov.titres.dto.request.TypeDocumentRequest;
import bi.gov.titres.dto.response.MessageResponse;
import bi.gov.titres.dto.response.TypeDocumentResponse;
import bi.gov.titres.service.TypeDocumentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Types de documents scannés, gérés dans Paramétrage › Types de documents. */
@Tag(name = "Types de documents")
@RestController
@RequestMapping("/api/parametrage/types-documents")
@RequiredArgsConstructor
public class TypeDocumentController {

    private final TypeDocumentService service;

    /** Liste complète (tout utilisateur connecté : elle sert à afficher les libellés des documents). */
    @GetMapping
    public List<TypeDocumentResponse> lister() {
        return service.lister();
    }

    @PostMapping
    @PreAuthorize("hasAuthority('REFERENTIEL_MANAGE')")
    public TypeDocumentResponse creer(@Valid @RequestBody TypeDocumentRequest r) {
        return service.enregistrer(null, r);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('REFERENTIEL_MANAGE')")
    public TypeDocumentResponse modifier(@PathVariable Long id, @Valid @RequestBody TypeDocumentRequest r) {
        return service.enregistrer(id, r);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('REFERENTIEL_MANAGE')")
    public MessageResponse supprimer(@PathVariable Long id) {
        service.supprimer(id);
        return new MessageResponse("Type de document supprimé");
    }
}
