package bi.gov.titres.service;

import bi.gov.titres.dto.request.LocaliteRequest;
import bi.gov.titres.dto.request.NumeroCadastralRequest;
import bi.gov.titres.dto.request.SecteurRequest;
import bi.gov.titres.dto.request.SerieSecteursRequest;
import bi.gov.titres.dto.response.CommuneResume;
import bi.gov.titres.dto.response.LocaliteResponse;
import bi.gov.titres.dto.response.MilieuInfo;
import bi.gov.titres.dto.response.ProvinceResume;
import bi.gov.titres.dto.response.SecteurResponse;
import bi.gov.titres.dto.response.StatistiquesPv;
import bi.gov.titres.entity.Commune;
import bi.gov.titres.entity.Province;
import bi.gov.titres.entity.PvLocalite;
import bi.gov.titres.entity.PvSecteur;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.entity.enums.MilieuCadastral;
import bi.gov.titres.exception.BusinessException;
import bi.gov.titres.exception.ResourceNotFoundException;
import bi.gov.titres.repository.CommuneRepository;
import bi.gov.titres.repository.ProvinceRepository;
import bi.gov.titres.repository.PvBornageRepository;
import bi.gov.titres.repository.PvLocaliteRepository;
import bi.gov.titres.repository.PvSecteurRepository;
import bi.gov.titres.repository.ZoneRepository;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Arborescence de consultation et paramétrage du classement cadastral (divisions, codes, centres, localités). */
@Service
@RequiredArgsConstructor
public class PvConfigService {

    static final String ENTITE_SECTEUR = "PV_SECTEUR";
    static final String ENTITE_LOCALITE = "PV_LOCALITE";

    private final ProvinceRepository provinceRepository;
    private final CommuneRepository communeRepository;
    private final ZoneRepository zoneRepository;
    private final PvSecteurRepository secteurRepository;
    private final PvLocaliteRepository localiteRepository;
    private final PvBornageRepository pvRepository;
    private final AuditService auditService;

    // =====================================================================
    //  Consultation
    // =====================================================================
    public static List<MilieuInfo> milieux() {
        return Arrays.stream(MilieuCadastral.values())
                .map(m -> new MilieuInfo(m, m.getLibelle(), m.getLibelleClassement(), m.getDescription())).toList();
    }

    @Transactional(readOnly = true)
    public StatistiquesPv statistiques() {
        Map<Long, Long> pvParProvince = new HashMap<>();
        for (Object[] r : pvRepository.compterParProvince()) pvParProvince.put((Long) r[0], (Long) r[1]);
        List<Commune> communes = communeRepository.findAllByOrderByNomAsc();
        List<ProvinceResume> provinces = provinceRepository.findAllByOrderByNomAsc().stream()
                .map(p -> new ProvinceResume(p.getId(), p.getCode(), p.getNom(),
                        communes.stream().filter(c -> c.getProvince().getId().equals(p.getId())).count(),
                        pvParProvince.getOrDefault(p.getId(), 0L)))
                .toList();
        return new StatistiquesPv(pvRepository.countBySupprimeFalse(), provinces, milieux());
    }

    @Transactional(readOnly = true)
    public List<CommuneResume> communes(Long provinceId) {
        Province p = provinceRepository.findById(provinceId).orElseThrow(() -> new ResourceNotFoundException("Province", provinceId));
        Map<Long, Map<MilieuCadastral, Long>> comptes = new HashMap<>();
        for (Object[] r : pvRepository.compterParCommuneEtMilieu(p.getId())) {
            comptes.computeIfAbsent((Long) r[0], k -> new EnumMap<>(MilieuCadastral.class)).put((MilieuCadastral) r[1], (Long) r[2]);
        }
        return communeRepository.findAllByOrderByNomAsc().stream()
                .filter(c -> c.getProvince().getId().equals(p.getId()))
                .map(c -> {
                    Map<MilieuCadastral, Long> parMilieu = new EnumMap<>(MilieuCadastral.class);
                    for (MilieuCadastral m : MilieuCadastral.values()) parMilieu.put(m, 0L);
                    parMilieu.putAll(comptes.getOrDefault(c.getId(), Map.of()));
                    long total = parMilieu.values().stream().mapToLong(Long::longValue).sum();
                    return new CommuneResume(c.getId(), c.getCode(), c.getNom(), c.getNumeroCadastral(), libelleCadastral(c),
                            c.isActif(), p.getId(), p.getNom(), total, parMilieu);
                })
                .toList();
    }

    /** « 01/Kayanza » si la commune a un numéro cadastral, sinon son nom. */
    public static String libelleCadastral(Commune c) {
        return c.getNumeroCadastral() == null || c.getNumeroCadastral().isBlank() ? c.getNom()
                : c.getNumeroCadastral() + "/" + c.getNom();
    }

    @Transactional
    public CommuneResume numeroCadastral(Long communeId, NumeroCadastralRequest req) {
        Commune c = commune(communeId);
        String ancien = c.getNumeroCadastral();
        String n = req.numeroCadastral() == null || req.numeroCadastral().isBlank() ? null : req.numeroCadastral().trim();
        c.setNumeroCadastral(n);
        auditService.log(ActionAudit.MODIFICATION, "COMMUNE", c.getId(), c.getCode(),
                "Numéro cadastral de la commune " + c.getNom() + " : " + (ancien == null ? "—" : ancien) + " → " + (n == null ? "—" : n));
        return communes(c.getProvince().getId()).stream().filter(x -> x.id().equals(c.getId())).findFirst().orElseThrow();
    }

    // =====================================================================
    //  Divisions / codes / centres
    // =====================================================================
    @Transactional(readOnly = true)
    public List<SecteurResponse> secteurs(Long communeId, MilieuCadastral milieu) {
        Map<Long, Long> comptes = new HashMap<>();
        for (Object[] r : pvRepository.compterParSecteur(communeId)) comptes.put((Long) r[0], (Long) r[1]);
        List<PvSecteur> liste = milieu == null ? secteurRepository.findByCommuneIdOrderByMilieuAscOrdreAscCodeAsc(communeId)
                : secteurRepository.findByCommuneIdAndMilieuOrderByOrdreAscCodeAsc(communeId, milieu);
        return liste.stream().map(s -> toResponse(s, comptes.getOrDefault(s.getId(), 0L))).toList();
    }

    @Transactional
    public SecteurResponse creerSecteur(SecteurRequest req) {
        String code = req.code().trim().toUpperCase();
        if (secteurRepository.existsByCommuneIdAndMilieuAndCodeIgnoreCase(req.communeId(), req.milieu(), code))
            throw new BusinessException("« " + code + " » existe déjà pour ce milieu dans la commune", HttpStatus.CONFLICT);
        PvSecteur s = new PvSecteur();
        appliquer(s, req, code);
        secteurRepository.save(s);
        auditService.log(ActionAudit.CREATION, ENTITE_SECTEUR, s.getId(), s.getCode(), "Création : " + description(s));
        return toResponse(s, 0);
    }

    /** Crée plusieurs divisions / codes d'un coup ; ceux qui existent déjà sont ignorés. */
    @Transactional
    public List<SecteurResponse> creerSerie(SerieSecteursRequest req) {
        Commune c = commune(req.communeId());
        int ordre = secteurRepository.findByCommuneIdAndMilieuOrderByOrdreAscCodeAsc(c.getId(), req.milieu()).size();
        int crees = 0;
        for (String brut : req.codes()) {
            String code = brut.trim().toUpperCase();
            if (code.isEmpty() || secteurRepository.existsByCommuneIdAndMilieuAndCodeIgnoreCase(c.getId(), req.milieu(), code)) continue;
            PvSecteur s = new PvSecteur();
            appliquer(s, new SecteurRequest(c.getId(), req.milieu(), code, null, null, ++ordre, true), code);
            secteurRepository.save(s);
            crees++;
        }
        auditService.log(ActionAudit.CREATION, ENTITE_SECTEUR, null, c.getCode(),
                crees + " " + req.milieu().getLibelleClassement().toLowerCase() + "(s) créé(e)s pour la commune " + c.getNom());
        return secteurs(c.getId(), req.milieu());
    }

    @Transactional
    public SecteurResponse modifierSecteur(Long id, SecteurRequest req) {
        PvSecteur s = secteurRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Classement", id));
        String code = req.code().trim().toUpperCase();
        if (secteurRepository.existsByCommuneIdAndMilieuAndCodeIgnoreCaseAndIdNot(req.communeId(), req.milieu(), code, id))
            throw new BusinessException("« " + code + " » existe déjà pour ce milieu dans la commune", HttpStatus.CONFLICT);
        long nb = pvRepository.countBySecteurId(id);
        if (nb > 0 && (!s.getCommune().getId().equals(req.communeId()) || s.getMilieu() != req.milieu()))
            throw new BusinessException("Ce classement contient " + nb + " PV : sa commune et son milieu ne peuvent plus changer", HttpStatus.CONFLICT);
        appliquer(s, req, code);
        auditService.log(ActionAudit.MODIFICATION, ENTITE_SECTEUR, s.getId(), s.getCode(), "Modification : " + description(s));
        return toResponse(s, nb);
    }

    @Transactional
    public void supprimerSecteur(Long id) {
        PvSecteur s = secteurRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Classement", id));
        long nb = pvRepository.countBySecteurId(id);
        if (nb > 0) throw new BusinessException("Impossible : " + nb + " PV sont classés ici. Désactivez-le plutôt.", HttpStatus.CONFLICT);
        secteurRepository.delete(s);
        auditService.log(ActionAudit.SUPPRESSION, ENTITE_SECTEUR, id, s.getCode(), "Suppression : " + description(s));
    }

    private void appliquer(PvSecteur s, SecteurRequest req, String code) {
        s.setCommune(commune(req.communeId()));
        s.setMilieu(req.milieu());
        s.setCode(code);
        String lib = req.libelle() == null || req.libelle().isBlank()
                ? (req.milieu() == MilieuCadastral.URBAIN ? "Division " + code : code) : req.libelle().trim();
        s.setLibelle(lib);
        s.setDescription(req.description() == null || req.description().isBlank() ? null : req.description().trim());
        s.setOrdre(req.ordre() == null ? s.getOrdre() : req.ordre());
        s.setActif(req.actif() == null || req.actif());
    }

    private static String description(PvSecteur s) {
        return s.getMilieu().getLibelle() + " « " + s.getLibelle() + " » (" + s.getCode() + ") — commune " + s.getCommune().getNom();
    }

    static SecteurResponse toResponse(PvSecteur s, long nombrePv) {
        return new SecteurResponse(s.getId(), s.getCommune().getId(), s.getCommune().getNom(), s.getMilieu(),
                s.getMilieu().getLibelle(), s.getCode(), s.getLibelle(), s.getDescription(), s.getOrdre(), s.isActif(), nombrePv);
    }

    // =====================================================================
    //  Localités
    // =====================================================================
    @Transactional(readOnly = true)
    public List<LocaliteResponse> localites(Long communeId) {
        Map<Long, Long> comptes = new HashMap<>();
        for (Object[] r : pvRepository.compterParLocalite(communeId)) comptes.put((Long) r[0], (Long) r[1]);
        return localiteRepository.findByCommuneIdOrderByNomAsc(communeId).stream()
                .map(l -> toResponse(l, comptes.getOrDefault(l.getId(), 0L))).toList();
    }

    @Transactional
    public LocaliteResponse creerLocalite(LocaliteRequest req) {
        if (localiteRepository.existsByCommuneIdAndNomIgnoreCase(req.communeId(), req.nom().trim()))
            throw new BusinessException("Cette localité existe déjà dans la commune", HttpStatus.CONFLICT);
        PvLocalite l = new PvLocalite();
        appliquer(l, req);
        localiteRepository.save(l);
        auditService.log(ActionAudit.CREATION, ENTITE_LOCALITE, l.getId(), l.getNom(), "Création de la localité " + l.getNom() + " (" + l.getCommune().getNom() + ")");
        return toResponse(l, 0);
    }

    @Transactional
    public LocaliteResponse modifierLocalite(Long id, LocaliteRequest req) {
        PvLocalite l = localiteRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Localité", id));
        if (localiteRepository.existsByCommuneIdAndNomIgnoreCaseAndIdNot(req.communeId(), req.nom().trim(), id))
            throw new BusinessException("Cette localité existe déjà dans la commune", HttpStatus.CONFLICT);
        appliquer(l, req);
        auditService.log(ActionAudit.MODIFICATION, ENTITE_LOCALITE, l.getId(), l.getNom(), "Modification de la localité " + l.getNom() + " (" + l.getCommune().getNom() + ")");
        return toResponse(l, pvRepository.countByLocaliteId(id));
    }

    @Transactional
    public void supprimerLocalite(Long id) {
        PvLocalite l = localiteRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Localité", id));
        long nb = pvRepository.countByLocaliteId(id);
        if (nb > 0) throw new BusinessException("Impossible : " + nb + " PV utilisent cette localité. Désactivez-la plutôt.", HttpStatus.CONFLICT);
        localiteRepository.delete(l);
        auditService.log(ActionAudit.SUPPRESSION, ENTITE_LOCALITE, id, l.getNom(), "Suppression de la localité " + l.getNom() + " (" + l.getCommune().getNom() + ")");
    }

    private void appliquer(PvLocalite l, LocaliteRequest req) {
        Commune c = commune(req.communeId());
        l.setCommune(c);
        if (req.zoneId() != null) {
            var z = zoneRepository.findById(req.zoneId()).orElseThrow(() -> new ResourceNotFoundException("Zone", req.zoneId()));
            if (!z.getCommune().getId().equals(c.getId())) throw new BusinessException("La zone choisie n'est pas dans cette commune");
            l.setZone(z);
        } else {
            l.setZone(null);
        }
        l.setNom(req.nom().trim());
        l.setActif(req.actif() == null || req.actif());
    }

    private static LocaliteResponse toResponse(PvLocalite l, long nombrePv) {
        return new LocaliteResponse(l.getId(), l.getCommune().getId(), l.getCommune().getNom(),
                l.getZone() == null ? null : l.getZone().getId(), l.getZone() == null ? null : l.getZone().getNom(),
                l.getNom(), l.isActif(), nombrePv);
    }

    Commune commune(Long id) {
        return communeRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Commune", id));
    }
}
