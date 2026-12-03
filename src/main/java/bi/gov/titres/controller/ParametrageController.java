package bi.gov.titres.controller;

import bi.gov.titres.dto.request.CommuneRequest;
import bi.gov.titres.dto.request.ModeleTexteRequest;
import bi.gov.titres.dto.request.MotifRequest;
import bi.gov.titres.dto.request.ParametreUpdateRequest;
import bi.gov.titres.dto.request.ProvinceRequest;
import bi.gov.titres.dto.request.ZoneRequest;
import bi.gov.titres.dto.response.CommuneResponse;
import bi.gov.titres.dto.response.MessageResponse;
import bi.gov.titres.dto.response.ModeleTexteResponse;
import bi.gov.titres.dto.response.ParametreResponse;
import bi.gov.titres.dto.response.ZoneResponse;
import bi.gov.titres.entity.Province;
import bi.gov.titres.service.ModeleTexteService;
import bi.gov.titres.service.ParametreService;
import bi.gov.titres.service.ReferentielService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Paramétrage : modèles de texte, paramètres, référentiels")
@RestController
@RequestMapping("/api/parametrage")
@RequiredArgsConstructor
public class ParametrageController {

    private final ModeleTexteService modeleService;
    private final ParametreService parametreService;
    private final ReferentielService referentielService;

    // ---- Modèles de texte
    @GetMapping("/modeles")
    @PreAuthorize("hasAuthority('MODELE_VIEW')")
    public List<ModeleTexteResponse> modeles() {
        return modeleService.lister();
    }

    /** Types d'acte d'origine disponibles pour le formulaire d'indexation. */
    @GetMapping("/actes-origine")
    @PreAuthorize("hasAnyAuthority('TITRE_VIEW','TITRE_CREATE')")
    public List<ModeleTexteResponse> actesOrigine() {
        return modeleService.actesOrigine();
    }

    @PostMapping("/modeles")
    @PreAuthorize("hasAuthority('MODELE_MANAGE')")
    public ModeleTexteResponse creerModele(@Valid @RequestBody ModeleTexteRequest req) {
        return modeleService.creer(req);
    }

    @PutMapping("/modeles/{id}")
    @PreAuthorize("hasAuthority('MODELE_MANAGE')")
    public ModeleTexteResponse modifierModele(@PathVariable Long id, @Valid @RequestBody ModeleTexteRequest req) {
        return modeleService.modifier(id, req);
    }

    @DeleteMapping("/modeles/{id}")
    @PreAuthorize("hasAuthority('MODELE_MANAGE')")
    public MessageResponse supprimerModele(@PathVariable Long id, @Valid @RequestBody MotifRequest req) {
        modeleService.supprimer(id, req.motif());
        return MessageResponse.of("Modèle envoyé à la corbeille");
    }

    // ---- Paramètres système
    @GetMapping("/parametres")
    @PreAuthorize("hasAuthority('PARAMETRE_MANAGE')")
    public List<ParametreResponse> parametres() {
        return parametreService.lister();
    }

    @PutMapping("/parametres")
    @PreAuthorize("hasAuthority('PARAMETRE_MANAGE')")
    public List<ParametreResponse> modifierParametres(@Valid @RequestBody List<ParametreUpdateRequest> req) {
        return parametreService.mettreAJour(req);
    }

    /** Valeurs par défaut utiles au formulaire d'indexation. */
    @GetMapping("/valeurs-defaut")
    @PreAuthorize("hasAnyAuthority('TITRE_CREATE','TITRE_UPDATE','TITRE_VIEW')")
    public java.util.Map<String, String> valeursDefaut() {
        return java.util.Map.of(
                "conservateurNom", parametreService.get("CONSERVATEUR_NOM", ""),
                "lieuDelivrance", parametreService.get("LIEU_DELIVRANCE_DEFAUT", ""));
    }

    // ---- Référentiels
    @GetMapping("/provinces")
    public List<Province> provinces() {
        return referentielService.provinces();
    }

    @PostMapping("/provinces")
    @PreAuthorize("hasAuthority('REFERENTIEL_MANAGE')")
    public Province creerProvince(@Valid @RequestBody ProvinceRequest req) {
        return referentielService.creerProvince(req);
    }

    @PutMapping("/provinces/{id}")
    @PreAuthorize("hasAuthority('REFERENTIEL_MANAGE')")
    public Province modifierProvince(@PathVariable Long id, @Valid @RequestBody ProvinceRequest req) {
        return referentielService.modifierProvince(id, req);
    }

    @GetMapping("/communes")
    public List<CommuneResponse> communes(@RequestParam(defaultValue = "true") boolean actives) {
        return referentielService.communes(actives);
    }

    @PostMapping("/communes")
    @PreAuthorize("hasAuthority('REFERENTIEL_MANAGE')")
    public CommuneResponse creerCommune(@Valid @RequestBody CommuneRequest req) {
        return referentielService.creerCommune(req);
    }

    @PutMapping("/communes/{id}")
    @PreAuthorize("hasAuthority('REFERENTIEL_MANAGE')")
    public CommuneResponse modifierCommune(@PathVariable Long id, @Valid @RequestBody CommuneRequest req) {
        return referentielService.modifierCommune(id, req);
    }

    // ---- Zones : sans communeId = toutes les zones (écran de paramétrage)
    @GetMapping("/zones")
    public List<ZoneResponse> zones(@RequestParam(required = false) Long communeId,
                                    @RequestParam(defaultValue = "true") boolean actives) {
        return referentielService.zones(communeId, actives);
    }

    @PostMapping("/zones")
    @PreAuthorize("hasAuthority('REFERENTIEL_MANAGE')")
    public ZoneResponse creerZone(@Valid @RequestBody ZoneRequest req) {
        return referentielService.creerZone(req);
    }

    @PutMapping("/zones/{id}")
    @PreAuthorize("hasAuthority('REFERENTIEL_MANAGE')")
    public ZoneResponse modifierZone(@PathVariable Long id, @Valid @RequestBody ZoneRequest req) {
        return referentielService.modifierZone(id, req);
    }

    @DeleteMapping("/zones/{id}")
    @PreAuthorize("hasAuthority('REFERENTIEL_MANAGE')")
    public MessageResponse supprimerZone(@PathVariable Long id) {
        referentielService.supprimerZone(id);
        return new MessageResponse("Zone supprimée");
    }
}
