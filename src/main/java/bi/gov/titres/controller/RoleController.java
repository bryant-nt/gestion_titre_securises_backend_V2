package bi.gov.titres.controller;

import bi.gov.titres.dto.request.RoleRequest;
import bi.gov.titres.dto.response.MessageResponse;
import bi.gov.titres.dto.response.PermissionResponse;
import bi.gov.titres.dto.response.RoleResponse;
import bi.gov.titres.service.RoleService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Rôles et permissions")
@RestController
@RequestMapping("/api/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService service;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ROLE_MANAGE','USER_VIEW')")
    public List<RoleResponse> lister() {
        return service.lister();
    }

    @GetMapping("/permissions")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public List<PermissionResponse> permissions() {
        return service.permissions();
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public RoleResponse creer(@Valid @RequestBody RoleRequest req) {
        return service.creer(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public RoleResponse modifier(@PathVariable Long id, @Valid @RequestBody RoleRequest req) {
        return service.modifier(id, req);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public MessageResponse supprimer(@PathVariable Long id) {
        service.supprimer(id);
        return MessageResponse.of("Rôle supprimé");
    }
}
