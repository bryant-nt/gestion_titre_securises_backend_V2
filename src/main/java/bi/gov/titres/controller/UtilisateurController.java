package bi.gov.titres.controller;

import bi.gov.titres.dto.request.MotifRequest;
import bi.gov.titres.dto.request.ReinitialiserMotDePasseRequest;
import bi.gov.titres.dto.request.UtilisateurRequest;
import bi.gov.titres.dto.response.MessageResponse;
import bi.gov.titres.dto.response.PageResponse;
import bi.gov.titres.dto.response.UtilisateurResponse;
import bi.gov.titres.service.UtilisateurService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Utilisateurs")
@RestController
@RequestMapping("/api/utilisateurs")
@RequiredArgsConstructor
public class UtilisateurController {

    private final UtilisateurService service;

    @GetMapping
    @PreAuthorize("hasAuthority('USER_VIEW')")
    public PageResponse<UtilisateurResponse> rechercher(@RequestParam(required = false) String q,
                                                        @RequestParam(required = false) Long roleId,
                                                        @RequestParam(defaultValue = "0") int page,
                                                        @RequestParam(defaultValue = "20") int size) {
        return service.rechercher(q, roleId, page, size);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('USER_VIEW')")
    public UtilisateurResponse obtenir(@PathVariable Long id) {
        return service.obtenir(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public UtilisateurResponse creer(@Valid @RequestBody UtilisateurRequest req) {
        return service.creer(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public UtilisateurResponse modifier(@PathVariable Long id, @Valid @RequestBody UtilisateurRequest req) {
        return service.modifier(id, req);
    }

    @PostMapping("/{id}/activer")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public UtilisateurResponse activer(@PathVariable Long id) {
        return service.changerStatut(id, true);
    }

    @PostMapping("/{id}/desactiver")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public UtilisateurResponse desactiver(@PathVariable Long id) {
        return service.changerStatut(id, false);
    }

    @PostMapping("/{id}/reinitialiser-mot-de-passe")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public MessageResponse reinitialiser(@PathVariable Long id, @Valid @RequestBody ReinitialiserMotDePasseRequest req) {
        service.reinitialiserMotDePasse(id, req.nouveauMotDePasse());
        return MessageResponse.of("Mot de passe réinitialisé : l'utilisateur devra le changer à sa prochaine connexion");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public MessageResponse supprimer(@PathVariable Long id, @Valid @RequestBody MotifRequest req) {
        service.supprimer(id, req.motif());
        return MessageResponse.of("Utilisateur envoyé à la corbeille");
    }
}
