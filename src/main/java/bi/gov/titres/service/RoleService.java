package bi.gov.titres.service;

import bi.gov.titres.dto.request.RoleRequest;
import bi.gov.titres.dto.response.PermissionResponse;
import bi.gov.titres.dto.response.RoleResponse;
import bi.gov.titres.entity.Permission;
import bi.gov.titres.entity.Role;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.exception.BusinessException;
import bi.gov.titres.exception.ResourceNotFoundException;
import bi.gov.titres.repository.PermissionRepository;
import bi.gov.titres.repository.RoleRepository;
import bi.gov.titres.repository.UtilisateurRepository;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RoleService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<RoleResponse> lister() {
        return roleRepository.findAllByOrderByLibelleAsc().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<PermissionResponse> permissions() {
        return permissionRepository.findAllByOrderByModuleAscLibelleAsc().stream().map(RoleService::toPermission).toList();
    }

    @Transactional
    public RoleResponse creer(RoleRequest req) {
        if (roleRepository.existsByCode(req.code())) throw new BusinessException("Ce code de rôle existe déjà");
        Role r = new Role();
        r.setCode(req.code());
        appliquer(r, req);
        roleRepository.save(r);
        auditService.log(ActionAudit.CREATION, "ROLE", r.getId(), r.getCode(), "Création du rôle " + r.getLibelle(),
                null, codes(r));
        return toResponse(r);
    }

    @Transactional
    public RoleResponse modifier(Long id, RoleRequest req) {
        Role r = roleRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Rôle", id));
        if ("SUPER_ADMIN".equals(r.getCode())) {
            throw new BusinessException("Le rôle Super administrateur ne peut pas être modifié");
        }
        List<String> avant = codes(r);
        appliquer(r, req);
        auditService.log(ActionAudit.MODIFICATION, "ROLE", r.getId(), r.getCode(),
                "Modification du rôle " + r.getLibelle() + " et de ses permissions", avant, codes(r));
        return toResponse(r);
    }

    @Transactional
    public void supprimer(Long id) {
        Role r = roleRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Rôle", id));
        if (r.isSysteme()) throw new BusinessException("Un rôle système ne peut pas être supprimé");
        if (utilisateurRepository.countByRoleId(id) > 0) {
            throw new BusinessException("Ce rôle est attribué à des utilisateurs : réaffectez-les d'abord");
        }
        auditService.log(ActionAudit.SUPPRESSION, "ROLE", r.getId(), r.getCode(), "Suppression du rôle " + r.getLibelle(),
                codes(r), null);
        roleRepository.delete(r);
    }

    private void appliquer(Role r, RoleRequest req) {
        r.setLibelle(req.libelle());
        r.setDescription(req.description());
        Set<Permission> perms = new HashSet<>();
        if (req.permissionIds() != null) perms.addAll(permissionRepository.findAllById(req.permissionIds()));
        r.setPermissions(perms);
    }

    private List<String> codes(Role r) {
        return r.getPermissions().stream().map(Permission::getCode).sorted().toList();
    }

    private RoleResponse toResponse(Role r) {
        return new RoleResponse(r.getId(), r.getCode(), r.getLibelle(), r.getDescription(), r.isSysteme(),
                utilisateurRepository.countByRoleId(r.getId()),
                r.getPermissions().stream().sorted(Comparator.comparing(Permission::getModule).thenComparing(Permission::getLibelle))
                        .map(RoleService::toPermission).toList());
    }

    private static PermissionResponse toPermission(Permission p) {
        return new PermissionResponse(p.getId(), p.getCode(), p.getLibelle(), p.getModule());
    }
}
