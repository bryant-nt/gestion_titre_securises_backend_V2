package bi.gov.titres.controller;

import bi.gov.titres.dto.response.CorbeilleResponse;
import bi.gov.titres.dto.response.MessageResponse;
import bi.gov.titres.dto.response.PageResponse;
import bi.gov.titres.entity.enums.StatutCorbeille;
import bi.gov.titres.service.CorbeilleService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Corbeille")
@RestController
@RequestMapping("/api/corbeille")
@RequiredArgsConstructor
public class CorbeilleController {

    private final CorbeilleService service;

    @GetMapping
    @PreAuthorize("hasAuthority('CORBEILLE_VIEW')")
    public PageResponse<CorbeilleResponse> rechercher(@RequestParam(required = false) StatutCorbeille statut,
                                                      @RequestParam(required = false) String entite,
                                                      @RequestParam(required = false) String q,
                                                      @RequestParam(defaultValue = "0") int page,
                                                      @RequestParam(defaultValue = "20") int size) {
        return service.rechercher(statut, entite, q, page, size);
    }

    @PostMapping("/{id}/restaurer")
    @PreAuthorize("hasAuthority('CORBEILLE_RESTORE')")
    public MessageResponse restaurer(@PathVariable Long id) {
        service.restaurer(id);
        return MessageResponse.of("Élément restauré");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('CORBEILLE_PURGE')")
    public MessageResponse purger(@PathVariable Long id) {
        service.purger(id);
        return MessageResponse.of("Élément supprimé définitivement");
    }
}
