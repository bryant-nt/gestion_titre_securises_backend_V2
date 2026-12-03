package bi.gov.titres.service;

import bi.gov.titres.dto.request.CommuneRequest;
import bi.gov.titres.dto.request.ProvinceRequest;
import bi.gov.titres.dto.request.ZoneRequest;
import bi.gov.titres.dto.response.CommuneResponse;
import bi.gov.titres.dto.response.ZoneResponse;
import bi.gov.titres.entity.Commune;
import bi.gov.titres.entity.Province;
import bi.gov.titres.entity.Zone;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.exception.BusinessException;
import bi.gov.titres.exception.ResourceNotFoundException;
import bi.gov.titres.repository.CommuneRepository;
import bi.gov.titres.repository.ProvinceRepository;
import bi.gov.titres.repository.ZoneRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReferentielService {

    private final ProvinceRepository provinceRepository;
    private final CommuneRepository communeRepository;
    private final ZoneRepository zoneRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<Province> provinces() {
        return provinceRepository.findAllByOrderByNomAsc();
    }

    @Transactional(readOnly = true)
    public List<CommuneResponse> communes(boolean actifsSeulement) {
        return (actifsSeulement ? communeRepository.findByActifTrueOrderByNomAsc() : communeRepository.findAllByOrderByNomAsc())
                .stream().map(ReferentielService::toResponse).toList();
    }

    @Transactional
    public Province creerProvince(ProvinceRequest req) {
        String code = req.code().trim().toUpperCase();
        if (provinceRepository.existsByCode(code)) throw new BusinessException("Ce code de province existe déjà");
        Province p = new Province();
        p.setCode(code);
        p.setNom(req.nom().trim());
        provinceRepository.save(p);
        auditService.log(ActionAudit.CREATION, "PROVINCE", p.getId(), p.getCode(), "Création de la province " + p.getNom());
        return p;
    }

    @Transactional
    public Province modifierProvince(Long id, ProvinceRequest req) {
        Province p = provinceRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Province", id));
        p.setNom(req.nom().trim());
        auditService.log(ActionAudit.MODIFICATION, "PROVINCE", p.getId(), p.getCode(), "Modification de la province " + p.getNom());
        return p;
    }

    @Transactional
    public CommuneResponse creerCommune(CommuneRequest req) {
        String code = req.code().trim().toUpperCase();
        if (communeRepository.existsByCode(code)) throw new BusinessException("Ce code de commune existe déjà");
        Commune c = new Commune();
        c.setCode(code);
        appliquer(c, req);
        communeRepository.save(c);
        auditService.log(ActionAudit.CREATION, "COMMUNE", c.getId(), c.getCode(), "Création de la commune " + c.getNom());
        return toResponse(c);
    }

    @Transactional
    public CommuneResponse modifierCommune(Long id, CommuneRequest req) {
        Commune c = communeRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Commune", id));
        appliquer(c, req);
        auditService.log(ActionAudit.MODIFICATION, "COMMUNE", c.getId(), c.getCode(), "Modification de la commune " + c.getNom());
        return toResponse(c);
    }

    private void appliquer(Commune c, CommuneRequest req) {
        c.setProvince(provinceRepository.findById(req.provinceId())
                .orElseThrow(() -> new ResourceNotFoundException("Province", req.provinceId())));
        c.setNom(req.nom().trim());
        c.setActif(req.actif() == null || req.actif());
        c.setNumeroCadastral(req.numeroCadastral() == null || req.numeroCadastral().isBlank() ? null : req.numeroCadastral().trim());
    }

    private static CommuneResponse toResponse(Commune c) {
        return new CommuneResponse(c.getId(), c.getCode(), c.getNom(), c.isActif(), c.getProvince().getId(), c.getProvince().getNom(),
                c.getNumeroCadastral());
    }

    // ---- Zones (rattachées à une commune)

    @Transactional(readOnly = true)
    public List<ZoneResponse> zones(Long communeId, boolean actifsSeulement) {
        List<Zone> liste = communeId == null ? zoneRepository.findAllByOrderByCommuneNomAscNomAsc()
                : actifsSeulement ? zoneRepository.findByCommuneIdAndActifTrueOrderByNomAsc(communeId)
                : zoneRepository.findByCommuneIdOrderByNomAsc(communeId);
        return liste.stream().filter(z -> !actifsSeulement || z.isActif()).map(ReferentielService::toResponse).toList();
    }

    @Transactional
    public ZoneResponse creerZone(ZoneRequest req) {
        if (zoneRepository.existsByCommuneIdAndNomIgnoreCase(req.communeId(), req.nom().trim()))
            throw new BusinessException("Cette zone existe déjà dans la commune");
        Zone z = new Zone();
        appliquer(z, req);
        zoneRepository.save(z);
        auditService.log(ActionAudit.CREATION, "ZONE", z.getId(), z.getNom(), "Création de la zone " + z.getNom() + " (" + z.getCommune().getNom() + ")");
        return toResponse(z);
    }

    @Transactional
    public ZoneResponse modifierZone(Long id, ZoneRequest req) {
        Zone z = zoneRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Zone", id));
        if (zoneRepository.existsByCommuneIdAndNomIgnoreCaseAndIdNot(req.communeId(), req.nom().trim(), id))
            throw new BusinessException("Cette zone existe déjà dans la commune");
        appliquer(z, req);
        auditService.log(ActionAudit.MODIFICATION, "ZONE", z.getId(), z.getNom(), "Modification de la zone " + z.getNom() + " (" + z.getCommune().getNom() + ")");
        return toResponse(z);
    }

    @Transactional
    public void supprimerZone(Long id) {
        Zone z = zoneRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Zone", id));
        zoneRepository.delete(z);
        auditService.log(ActionAudit.SUPPRESSION, "ZONE", id, z.getNom(), "Suppression de la zone " + z.getNom() + " (" + z.getCommune().getNom() + ")");
    }

    private void appliquer(Zone z, ZoneRequest req) {
        z.setCommune(communeRepository.findById(req.communeId())
                .orElseThrow(() -> new ResourceNotFoundException("Commune", req.communeId())));
        z.setCode(req.code() == null || req.code().isBlank() ? null : req.code().trim().toUpperCase());
        z.setNom(req.nom().trim());
        z.setActif(req.actif() == null || req.actif());
    }

    private static ZoneResponse toResponse(Zone z) {
        return new ZoneResponse(z.getId(), z.getCode(), z.getNom(), z.isActif(), z.getCommune().getId(),
                z.getCommune().getNom(), z.getCommune().getProvince().getNom());
    }
}
