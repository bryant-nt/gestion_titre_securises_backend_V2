package bi.gov.titres.service;

import bi.gov.titres.dto.request.BlocRequest;
import bi.gov.titres.dto.request.ClasseurRequest;
import bi.gov.titres.dto.request.DivisionRequest;
import bi.gov.titres.dto.request.EtagereRequest;
import bi.gov.titres.dto.request.GenererClasseursRequest;
import bi.gov.titres.dto.request.MagasinRequest;
import bi.gov.titres.dto.response.BlocNoeud;
import bi.gov.titres.dto.response.ClasseurNoeud;
import bi.gov.titres.dto.response.DivisionResponse;
import bi.gov.titres.dto.response.EtagereNoeud;
import bi.gov.titres.dto.response.MagasinNoeud;
import bi.gov.titres.entity.*;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.entity.enums.VocationMagasin;
import bi.gov.titres.exception.BusinessException;
import bi.gov.titres.exception.ResourceNotFoundException;
import bi.gov.titres.repository.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Organisation physique des archives, telle que la pratiquent les archivistes :
 * Bloc › Magasin › Étagère (niveaux de haut en bas) › Classeur. Plus les divisions des fiches parcellaires.
 */
@Service
@RequiredArgsConstructor
public class ArchiveEmplacementService {

    public static final String ENTITE = "ARCHIVE_EMPLACEMENT";

    private final ArchiveBlocRepository blocRepository;
    private final ArchiveMagasinRepository magasinRepository;
    private final ArchiveEtagereRepository etagereRepository;
    private final ArchiveClasseurRepository classeurRepository;
    private final ArchiveDivisionRepository divisionRepository;
    private final ArchiveDossierRepository dossierRepository;
    private final ArchiveElementRepository elementRepository;
    private final AuditService auditService;

    /** Nombre de dossiers + duplicatas + fiches rangés dans chaque classeur. */
    @Transactional(readOnly = true)
    public Map<Long, Long> occupation() {
        Map<Long, Long> occ = new HashMap<>();
        for (Object[] o : dossierRepository.occupation()) occ.merge((Long) o[0], (Long) o[1], Long::sum);
        for (Object[] o : elementRepository.occupation()) occ.merge((Long) o[0], (Long) o[1], Long::sum);
        return occ;
    }

    /** Toute l'organisation physique avec l'occupation de chaque classeur, étagère, magasin et bloc. */
    @Transactional(readOnly = true)
    public List<BlocNoeud> arborescence() {
        Map<Long, Long> occ = occupation();
        Map<Long, List<ClasseurNoeud>> parEtagere = new HashMap<>();
        for (ArchiveClasseur c : classeurRepository.tous()) {
            parEtagere.computeIfAbsent(c.getEtagere().getId(), k -> new ArrayList<>())
                    .add(new ClasseurNoeud(c.getId(), c.getCode(), c.getNiveau(), c.getRang(), c.getCapacite(), c.getLibelle(),
                            c.getDivision() == null ? null : c.getDivision().getId(),
                            c.getDivision() == null ? null : c.getDivision().getCode(),
                            c.isActif(), occ.getOrDefault(c.getId(), 0L)));
        }
        Map<Long, List<EtagereNoeud>> parMagasin = new HashMap<>();
        for (ArchiveEtagere e : etagereRepository.toutes()) {
            List<ClasseurNoeud> cl = parEtagere.getOrDefault(e.getId(), List.of());
            parMagasin.computeIfAbsent(e.getMagasin().getId(), k -> new ArrayList<>())
                    .add(new EtagereNoeud(e.getId(), e.getCode(), e.getLibelle(), e.getNombreNiveaux(), e.getDescription(), e.isActif(),
                            cl.stream().mapToLong(ClasseurNoeud::nombreDossiers).sum(),
                            cl.stream().mapToLong(ClasseurNoeud::capacite).sum(), cl));
        }
        Map<Long, List<MagasinNoeud>> parBloc = new HashMap<>();
        for (ArchiveMagasin m : magasinRepository.tous()) {
            List<EtagereNoeud> et = parMagasin.getOrDefault(m.getId(), List.of());
            parBloc.computeIfAbsent(m.getBloc().getId(), k -> new ArrayList<>())
                    .add(new MagasinNoeud(m.getId(), m.getCode(), m.getLibelle(), m.getVocation().name(), m.getVocation().getLibelle(),
                            m.getDescription(), m.isActif(),
                            et.stream().mapToLong(EtagereNoeud::nombreDossiers).sum(),
                            et.stream().mapToLong(EtagereNoeud::capacite).sum(), et));
        }
        return blocRepository.findAllByOrderByCodeAsc().stream().map(b -> {
            List<MagasinNoeud> mg = parBloc.getOrDefault(b.getId(), List.of());
            return new BlocNoeud(b.getId(), b.getCode(), b.getLibelle(), b.getLocalisation(), b.getDescription(), b.isActif(),
                    mg.stream().mapToLong(MagasinNoeud::nombreDossiers).sum(),
                    mg.stream().mapToLong(MagasinNoeud::capacite).sum(), mg);
        }).toList();
    }

    // ---------------------------------------------------------------- Blocs
    @Transactional
    public void enregistrerBloc(Long id, BlocRequest r) {
        String code = code(r.code());
        if (blocRepository.existsByCodeIgnoreCaseAndIdNot(code, id == null ? -1L : id)) {
            throw new BusinessException("Le bloc « " + code + " » existe déjà", HttpStatus.CONFLICT);
        }
        ArchiveBloc b = id == null ? new ArchiveBloc() : bloc(id);
        b.setCode(code);
        b.setLibelle(r.libelle().trim());
        b.setLocalisation(vide(r.localisation()));
        b.setDescription(vide(r.description()));
        b.setActif(r.actif() == null || r.actif());
        blocRepository.save(b);
        auditService.log(id == null ? ActionAudit.CREATION : ActionAudit.MODIFICATION, ENTITE, b.getId(), code,
                (id == null ? "Bloc d'archives créé : Bloc " : "Bloc d'archives modifié : Bloc ") + code + " – " + b.getLibelle());
    }

    @Transactional
    public void supprimerBloc(Long id) {
        ArchiveBloc b = bloc(id);
        if (magasinRepository.countByBlocId(id) > 0) {
            throw new BusinessException("Ce bloc contient des magasins : supprimez-les d'abord", HttpStatus.CONFLICT);
        }
        blocRepository.delete(b);
        auditService.log(ActionAudit.SUPPRESSION, ENTITE, id, b.getCode(), "Bloc d'archives supprimé : Bloc " + b.getCode());
    }

    // ---------------------------------------------------------------- Magasins
    @Transactional
    public void enregistrerMagasin(Long id, MagasinRequest r) {
        ArchiveBloc bloc = bloc(r.blocId());
        String code = code(r.code());
        if (magasinRepository.existsByBlocIdAndCodeIgnoreCaseAndIdNot(bloc.getId(), code, id == null ? -1L : id)) {
            throw new BusinessException("Le magasin « " + code + " » existe déjà dans le bloc " + bloc.getCode(), HttpStatus.CONFLICT);
        }
        ArchiveMagasin m = id == null ? new ArchiveMagasin() : magasin(id);
        m.setBloc(bloc);
        m.setCode(code);
        m.setLibelle(vide(r.libelle()));
        m.setVocation(r.vocation() == null ? VocationMagasin.MIXTE : r.vocation());
        m.setDescription(vide(r.description()));
        m.setActif(r.actif() == null || r.actif());
        magasinRepository.save(m);
        auditService.log(id == null ? ActionAudit.CREATION : ActionAudit.MODIFICATION, ENTITE, m.getId(), code,
                (id == null ? "Magasin créé : " : "Magasin modifié : ") + "Bloc " + bloc.getCode() + " › Magasin " + code
                        + " (" + m.getVocation().getLibelle() + ")");
    }

    @Transactional
    public void supprimerMagasin(Long id) {
        ArchiveMagasin m = magasin(id);
        if (etagereRepository.countByMagasinId(id) > 0) {
            throw new BusinessException("Ce magasin contient des étagères : supprimez-les d'abord", HttpStatus.CONFLICT);
        }
        magasinRepository.delete(m);
        auditService.log(ActionAudit.SUPPRESSION, ENTITE, id, m.getCode(), "Magasin supprimé : " + m.getCode());
    }

    // ---------------------------------------------------------------- Étagères
    @Transactional
    public void enregistrerEtagere(Long id, EtagereRequest r) {
        ArchiveMagasin magasin = magasin(r.magasinId());
        String code = code(r.code());
        if (etagereRepository.existsByMagasinIdAndCodeIgnoreCaseAndIdNot(magasin.getId(), code, id == null ? -1L : id)) {
            throw new BusinessException("L'étagère « " + code + " » existe déjà dans ce magasin", HttpStatus.CONFLICT);
        }
        ArchiveEtagere e = id == null ? new ArchiveEtagere() : etagere(id);
        if (id != null) {
            int niveauMax = classeurRepository.parEtagere(id).stream().mapToInt(ArchiveClasseur::getNiveau).max().orElse(0);
            if (r.nombreNiveaux() < niveauMax) {
                throw new BusinessException("Des classeurs sont posés jusqu'au niveau " + niveauMax + " : le nombre de niveaux ne peut pas être inférieur");
            }
        }
        e.setMagasin(magasin);
        e.setCode(code);
        e.setLibelle(vide(r.libelle()));
        e.setNombreNiveaux(r.nombreNiveaux());
        e.setDescription(vide(r.description()));
        e.setActif(r.actif() == null || r.actif());
        etagereRepository.save(e);
        auditService.log(id == null ? ActionAudit.CREATION : ActionAudit.MODIFICATION, ENTITE, e.getId(), code,
                (id == null ? "Étagère créée : " : "Étagère modifiée : ") + chemin(magasin) + " › Étagère " + code
                        + " (" + e.getNombreNiveaux() + " niveaux)");
    }

    @Transactional
    public void supprimerEtagere(Long id) {
        ArchiveEtagere e = etagere(id);
        if (classeurRepository.countByEtagereId(id) > 0) {
            throw new BusinessException("Cette étagère porte des classeurs : supprimez-les d'abord", HttpStatus.CONFLICT);
        }
        etagereRepository.delete(e);
        auditService.log(ActionAudit.SUPPRESSION, ENTITE, id, e.getCode(), "Étagère supprimée : " + e.getCode());
    }

    /** Crée les classeurs manquants : pour chaque niveau, « classeursParNiveau » classeurs. */
    @Transactional
    public int genererClasseurs(Long etagereId, GenererClasseursRequest r) {
        ArchiveEtagere e = etagere(etagereId);
        ArchiveMagasin m = e.getMagasin();
        int crees = 0;
        for (int niveau = 1; niveau <= e.getNombreNiveaux(); niveau++) {
            for (int rang = 1; rang <= r.classeursParNiveau(); rang++) {
                String code = String.format("%s-%s-%s-N%d-C%02d", m.getBloc().getCode(), m.getCode(), e.getCode(), niveau, rang);
                if (classeurRepository.existsByCodeIgnoreCaseAndIdNot(code, -1L)) continue;
                ArchiveClasseur c = new ArchiveClasseur();
                c.setEtagere(e);
                c.setCode(code);
                c.setNiveau(niveau);
                c.setRang(rang);
                c.setCapacite(r.capacite());
                classeurRepository.save(c);
                crees++;
            }
        }
        auditService.log(ActionAudit.CREATION, ENTITE, e.getId(), e.getCode(),
                crees + " classeur(s) créé(s) sur " + chemin(m) + " › Étagère " + e.getCode());
        return crees;
    }

    // ---------------------------------------------------------------- Classeurs
    @Transactional
    public void enregistrerClasseur(Long id, ClasseurRequest r) {
        ArchiveEtagere e = etagere(r.etagereId());
        String code = code(r.code());
        if (classeurRepository.existsByCodeIgnoreCaseAndIdNot(code, id == null ? -1L : id)) {
            throw new BusinessException("Le classeur « " + code + " » existe déjà", HttpStatus.CONFLICT);
        }
        if (r.niveau() > e.getNombreNiveaux()) {
            throw new BusinessException("L'étagère " + e.getCode() + " n'a que " + e.getNombreNiveaux() + " niveaux");
        }
        ArchiveClasseur c = id == null ? new ArchiveClasseur() : classeur(id);
        if (id != null) {
            long occupes = dossierRepository.countByClasseurIdAndSupprimeFalse(id) + elementRepository.countByClasseurId(id);
            if (r.capacite() < occupes) throw new BusinessException("Le classeur contient déjà " + occupes + " éléments");
        }
        c.setEtagere(e);
        c.setCode(code);
        c.setNiveau(r.niveau());
        c.setRang(r.rang());
        c.setCapacite(r.capacite());
        c.setLibelle(vide(r.libelle()));
        c.setDivision(r.divisionId() == null ? null : division(r.divisionId()));
        c.setActif(r.actif() == null || r.actif());
        classeurRepository.save(c);
        auditService.log(id == null ? ActionAudit.CREATION : ActionAudit.MODIFICATION, ENTITE, c.getId(), code,
                (id == null ? "Classeur créé : " : "Classeur modifié : ") + code);
    }

    @Transactional
    public void supprimerClasseur(Long id) {
        ArchiveClasseur c = classeur(id);
        if (dossierRepository.countByClasseurIdAndSupprimeFalse(id) > 0 || elementRepository.countByClasseurId(id) > 0) {
            throw new BusinessException("Ce classeur n'est pas vide : déplacez d'abord ce qu'il contient", HttpStatus.CONFLICT);
        }
        classeurRepository.delete(c);
        auditService.log(ActionAudit.SUPPRESSION, ENTITE, id, c.getCode(), "Classeur supprimé : " + c.getCode());
    }

    // ---------------------------------------------------------------- Divisions (fiches parcellaires)
    @Transactional(readOnly = true)
    public List<DivisionResponse> divisions() {
        return divisionRepository.findAllByOrderByCodeAsc().stream()
                .map(d -> new DivisionResponse(d.getId(), d.getCode(), d.getLibelle(), d.getDescription(), d.isActif(),
                        elementRepository.countByDivisionId(d.getId())))
                .toList();
    }

    @Transactional
    public void enregistrerDivision(Long id, DivisionRequest r) {
        String code = code(r.code());
        if (divisionRepository.existsByCodeIgnoreCaseAndIdNot(code, id == null ? -1L : id)) {
            throw new BusinessException("La division « " + code + " » existe déjà", HttpStatus.CONFLICT);
        }
        ArchiveDivision d = id == null ? new ArchiveDivision() : division(id);
        d.setCode(code);
        d.setLibelle(r.libelle().trim());
        d.setDescription(vide(r.description()));
        d.setActif(r.actif() == null || r.actif());
        divisionRepository.save(d);
        auditService.log(id == null ? ActionAudit.CREATION : ActionAudit.MODIFICATION, ENTITE, d.getId(), code,
                (id == null ? "Division créée : " : "Division modifiée : ") + code + " – " + d.getLibelle());
    }

    @Transactional
    public void supprimerDivision(Long id) {
        ArchiveDivision d = division(id);
        if (elementRepository.countByDivisionId(id) > 0 || classeurRepository.countByDivisionId(id) > 0) {
            throw new BusinessException("Des fiches ou des classeurs utilisent cette division : désactivez-la plutôt", HttpStatus.CONFLICT);
        }
        divisionRepository.delete(d);
        auditService.log(ActionAudit.SUPPRESSION, ENTITE, id, d.getCode(), "Division supprimée : " + d.getCode());
    }

    // ---------------------------------------------------------------- Outils
    public ArchiveBloc bloc(Long id) {
        return blocRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Bloc", id));
    }

    public ArchiveMagasin magasin(Long id) {
        return magasinRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Magasin", id));
    }

    public ArchiveEtagere etagere(Long id) {
        return etagereRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Étagère", id));
    }

    public ArchiveClasseur classeur(Long id) {
        return classeurRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Classeur", id));
    }

    public ArchiveDivision division(Long id) {
        return divisionRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Division", id));
    }

    private static String chemin(ArchiveMagasin m) {
        return "Bloc " + m.getBloc().getCode() + " › Magasin " + m.getCode();
    }

    private static String code(String c) {
        return c.trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", "-");
    }

    private static String vide(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
