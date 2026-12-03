package bi.gov.titres.service;

import bi.gov.titres.dto.commun.BorneDto;
import bi.gov.titres.dto.commun.SommetDto;
import bi.gov.titres.dto.request.CroquisApercuRequest;
import bi.gov.titres.dto.request.PvRequest;
import bi.gov.titres.dto.response.CroquisApercuResponse;
import bi.gov.titres.dto.response.DocumentInfo;
import bi.gov.titres.dto.response.PageResponse;
import bi.gov.titres.dto.response.PvListItem;
import bi.gov.titres.dto.response.PvResponse;
import bi.gov.titres.entity.Commune;
import bi.gov.titres.entity.PvBornage;
import bi.gov.titres.entity.PvLocalite;
import bi.gov.titres.entity.PvSecteur;
import bi.gov.titres.entity.PvSommet;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.entity.enums.MilieuCadastral;
import bi.gov.titres.exception.BusinessException;
import bi.gov.titres.exception.ResourceNotFoundException;
import bi.gov.titres.repository.PvBornageRepository;
import bi.gov.titres.repository.PvLocaliteRepository;
import bi.gov.titres.repository.PvSecteurRepository;
import bi.gov.titres.repository.ZoneRepository;
import bi.gov.titres.security.SecurityUtils;
import bi.gov.titres.util.Lettres;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** PV d'arpentage et de bornage : saisie, consultation, document numérisé et croquis. */
@Service
@RequiredArgsConstructor
public class PvService {

    static final String ENTITE = "PV_BORNAGE";

    private final PvBornageRepository repository;
    private final PvSecteurRepository secteurRepository;
    private final PvLocaliteRepository localiteRepository;
    private final ZoneRepository zoneRepository;
    private final PvConfigService configService;
    private final PvFichierStockage fichiers;
    private final CroquisImageStockage croquisStockage;
    private final CroquisService croquisService;
    private final AuditService auditService;

    // =====================================================================
    //  Recherche et lecture
    // =====================================================================
    @Transactional(readOnly = true)
    public PageResponse<PvListItem> rechercher(Long provinceId, Long communeId, MilieuCadastral milieu, Long secteurId,
                                               Long localiteId, String q, int page, int size) {
        String motif = q == null || q.isBlank() ? null : "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
        return PageResponse.of(repository.rechercher(provinceId, communeId, milieu, secteurId, localiteId, motif,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 200))), this::toListItem);
    }

    @Transactional(readOnly = true)
    public PvResponse detail(Long id) {
        return toResponse(charger(id));
    }

    PvBornage charger(Long id) {
        PvBornage p = repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("PV", id));
        if (p.isSupprime()) throw new ResourceNotFoundException("PV", id);
        return p;
    }

    // =====================================================================
    //  Saisie
    // =====================================================================
    @Transactional
    public PvResponse creer(PvRequest req) {
        String numero = req.numeroPv().trim();
        if (repository.existsByCommuneIdAndNumeroPvIgnoreCaseAndSupprimeFalse(req.communeId(), numero))
            throw new BusinessException("Le PV n° " + numero + " existe déjà dans cette commune", HttpStatus.CONFLICT);
        PvBornage p = new PvBornage();
        appliquer(p, req);
        repository.save(p);
        auditService.log(ActionAudit.CREATION, ENTITE, p.getId(), p.getNumeroPv(), "Saisie du " + reference(p));
        return toResponse(p);
    }

    @Transactional
    public PvResponse modifier(Long id, PvRequest req) {
        PvBornage p = charger(id);
        String numero = req.numeroPv().trim();
        if (repository.existsByCommuneIdAndNumeroPvIgnoreCaseAndSupprimeFalseAndIdNot(req.communeId(), numero, id))
            throw new BusinessException("Le PV n° " + numero + " existe déjà dans cette commune", HttpStatus.CONFLICT);
        appliquer(p, req);
        auditService.log(ActionAudit.MODIFICATION, ENTITE, p.getId(), p.getNumeroPv(), "Modification du " + reference(p));
        return toResponse(p);
    }

    @Transactional
    public void supprimer(Long id, String motif) {
        PvBornage p = charger(id);
        p.setSupprime(true);
        p.setMotifSuppression(motif);
        auditService.log(ActionAudit.SUPPRESSION, ENTITE, p.getId(), p.getNumeroPv(), "Suppression du " + reference(p) + " — motif : " + motif);
    }

    private void appliquer(PvBornage p, PvRequest r) {
        Commune c = configService.commune(r.communeId());
        PvSecteur s = secteurRepository.findById(r.secteurId()).orElseThrow(() -> new ResourceNotFoundException("Classement", r.secteurId()));
        if (!s.getCommune().getId().equals(c.getId()))
            throw new BusinessException("La division / le code / le centre choisi n'appartient pas à la commune " + c.getNom());
        p.setNumeroPv(r.numeroPv().trim());
        p.setCommune(c);
        p.setSecteur(s);
        if (r.zoneId() != null) {
            var z = zoneRepository.findById(r.zoneId()).orElseThrow(() -> new ResourceNotFoundException("Zone", r.zoneId()));
            if (!z.getCommune().getId().equals(c.getId())) throw new BusinessException("La zone choisie n'est pas dans la commune " + c.getNom());
            p.setZone(z);
        } else {
            p.setZone(null);
        }
        if (r.localiteId() != null) {
            PvLocalite l = localiteRepository.findById(r.localiteId()).orElseThrow(() -> new ResourceNotFoundException("Localité", r.localiteId()));
            if (!l.getCommune().getId().equals(c.getId())) throw new BusinessException("La localité choisie n'est pas dans la commune " + c.getNom());
            p.setLocalite(l);
        } else {
            p.setLocalite(null);
        }
        p.setDateBornage(r.dateBornage());
        p.setGeometreNom(t(r.geometreNom()));
        p.setGeometreCadastre(t(r.geometreCadastre()));
        p.setDemandeur(t(r.demandeur()));
        p.setSituationParcelle(t(r.situationParcelle()));
        p.setContiguites(t(r.contiguites()));
        p.setNumeroCadastral(t(r.numeroCadastral()));
        p.setVolume(t(r.volume()));
        p.setFolio(t(r.folio()));
        p.setMorcellementNumero(t(r.morcellementNumero()));
        p.setMorcellementVolume(t(r.morcellementVolume()));
        p.setMorcellementFolio(t(r.morcellementFolio()));
        p.setConstructions(t(r.constructions()));
        p.setInstruments(t(r.instruments()));
        p.setCertificatVolume(t(r.certificatVolume()));
        p.setCertificatFolio(t(r.certificatFolio()));
        p.setChefServiceNom(t(r.chefServiceNom()));
        p.setChefServiceDate(r.chefServiceDate());
        p.setCadastreNumero(t(r.cadastreNumero()));
        p.setCadastreDate(r.cadastreDate());
        p.setDirecteurNom(t(r.directeurNom()));
        p.setAngleUnite("DEGRES".equalsIgnoreCase(r.angleUnite()) ? "DEGRES" : "GRADES");
        p.setDescriptionCotes(t(r.descriptionCotes()));
        p.setTenantsAboutissants(t(r.tenantsAboutissants()));
        p.setSuperficieHa(r.superficieHa());
        p.setSuperficieA(r.superficieA());
        p.setSuperficieCa(r.superficieCa());
        p.setSuperficiePct(t(r.superficiePct()));
        BigDecimal m2 = m2(p);
        p.setSuperficieLettres(t(r.superficieLettres()) != null ? t(r.superficieLettres())
                : m2 == null || m2.signum() == 0 ? null : Lettres.superficieEnLettres(m2));
        p.setObservationsBornage(t(r.observationsBornage()));
        p.setObservationsAutres(t(r.observationsAutres()));
        p.setBornesPlacees(t(r.bornesPlacees()));
        p.setBornesExistantes(t(r.bornesExistantes()));
        p.setImpossibiliteSommet(t(r.impossibiliteSommet()));
        p.setImpossibiliteCause(t(r.impossibiliteCause()));
        p.setReperageSommet(t(r.reperageSommet()));
        p.setDresseLieu(t(r.dresseLieu()));
        p.setDresseDate(r.dresseDate());
        p.setProprietaireSignataire(t(r.proprietaireSignataire()));
        p.setEchelleCroquis(r.echelleCroquis());
        p.setObservations(t(r.observations()));

        p.getSommets().clear();
        if (r.sommets() != null) {
            int ordre = 0;
            boolean degres = "DEGRES".equals(p.getAngleUnite());
            BigDecimal angleMax = BigDecimal.valueOf(degres ? 360 : 400);
            for (SommetDto d : r.sommets()) {
                if (d == null || d.numero() == null || d.numero().isBlank()) continue;
                String sommet = "Sommet " + d.numero().trim() + " : ";
                if (d.angle() != null && (d.angle().signum() < 0 || d.angle().compareTo(angleMax) > 0))
                    throw new BusinessException(sommet + "l'angle " + d.angle().toPlainString() + " est impossible (entre 0 et "
                            + angleMax + (degres ? " degrés" : " grades") + "). Vérifiez que la coordonnée X ou Y n'a pas été mise dans la colonne Angle.");
                if (d.longueur() != null && (d.longueur().signum() < 0 || d.longueur().compareTo(BigDecimal.valueOf(100000)) >= 0))
                    throw new BusinessException(sommet + "la longueur " + d.longueur().toPlainString() + " m est impossible. Vérifiez la colonne Longueur.");
                if ((d.x() != null && d.x().abs().compareTo(new BigDecimal("1000000000000")) >= 0)
                        || (d.y() != null && d.y().abs().compareTo(new BigDecimal("1000000000000")) >= 0))
                    throw new BusinessException(sommet + "coordonnée X ou Y trop grande.");
                PvSommet s2 = new PvSommet();
                s2.setPv(p);
                s2.setOrdre(++ordre);
                s2.setNumero(d.numero().trim());
                s2.setDescription(t(d.description()));
                s2.setLongueur(d.longueur());
                s2.setAngle(d.angle());
                s2.setCoordX(d.x());
                s2.setCoordY(d.y());
                s2.setVoisin(t(d.voisin()));
                p.getSommets().add(s2);
            }
        }
    }

    // =====================================================================
    //  PV numérisé (PDF / TIFF / JPEG / PNG)
    // =====================================================================
    @Transactional
    public PvResponse televerserDocument(Long id, MultipartFile fichier) {
        PvBornage p = charger(id);
        if (fichier == null || fichier.isEmpty()) throw new BusinessException("Fichier vide");
        String nom = nomFichier(fichier, "pv");
        PvFichierStockage.Fichier f;
        try {
            f = fichiers.enregistrer(fichier.getBytes(), nom, p.getCommune().getCode(), "PV-" + p.getNumeroPv());
        } catch (IOException e) {
            throw new BusinessException("Lecture du fichier impossible");
        }
        String ancien = p.getDocumentLien();
        p.setDocumentLien(f.lien());
        p.setDocumentNom(nom.length() > 255 ? nom.substring(0, 255) : nom);
        p.setDocumentType(f.contentType());
        p.setDocumentTaille(f.taille());
        p.setDocumentSha256(f.sha256());
        p.setDocumentLe(LocalDateTime.now());
        p.setDocumentPar(SecurityUtils.username());
        fichiers.supprimer(ancien);
        auditService.log(ActionAudit.TELEVERSEMENT, ENTITE, p.getId(), p.getNumeroPv(),
                "PV numérisé « " + nom + " » " + (ancien == null ? "ajouté" : "remplacé") + " pour le " + reference(p));
        return toResponse(p);
    }

    @Transactional
    public PvResponse retirerDocument(Long id) {
        PvBornage p = charger(id);
        if (p.getDocumentLien() != null) {
            fichiers.supprimer(p.getDocumentLien());
            auditService.log(ActionAudit.MODIFICATION, ENTITE, p.getId(), p.getNumeroPv(),
                    "PV numérisé « " + p.getDocumentNom() + " » retiré du " + reference(p));
            p.setDocumentLien(null);
            p.setDocumentNom(null);
            p.setDocumentType(null);
            p.setDocumentTaille(null);
            p.setDocumentSha256(null);
            p.setDocumentLe(null);
            p.setDocumentPar(null);
        }
        return toResponse(p);
    }

    @Transactional(readOnly = true)
    public PvBornage avecDocument(Long id) {
        PvBornage p = charger(id);
        if (p.getDocumentLien() == null) throw new ResourceNotFoundException("PV numérisé", id);
        return p;
    }

    public byte[] fichierDocument(PvBornage p) {
        auditService.log(ActionAudit.APERCU, ENTITE, p.getId(), p.getNumeroPv(), "Téléchargement du PV numérisé du " + reference(p));
        return fichiers.lire(p.getDocumentLien());
    }

    public byte[] pageDocument(PvBornage p, int n) {
        return fichiers.page(p.getDocumentLien(), n);
    }

    // =====================================================================
    //  Croquis : image numérisée et dessin automatique à partir des sommets
    // =====================================================================
    @Transactional
    public PvResponse televerserCroquis(Long id, MultipartFile fichier) {
        PvBornage p = charger(id);
        if (fichier == null || fichier.isEmpty()) throw new BusinessException("Fichier vide");
        String nom = nomFichier(fichier, "croquis");
        String lien;
        try {
            lien = croquisStockage.enregistrer(fichier.getBytes(), nom);
        } catch (IOException e) {
            throw new BusinessException("Lecture du fichier impossible");
        }
        String ancien = p.getCroquisImage();
        p.setCroquisImage(lien);
        p.setCroquisImageNom(nom.length() > 255 ? nom.substring(0, 255) : nom);
        croquisStockage.supprimer(ancien);
        auditService.log(ActionAudit.TELEVERSEMENT, ENTITE, p.getId(), p.getNumeroPv(),
                "Image du croquis « " + nom + " » " + (ancien == null ? "ajoutée" : "remplacée") + " pour le " + reference(p));
        return toResponse(p);
    }

    @Transactional
    public PvResponse retirerCroquis(Long id) {
        PvBornage p = charger(id);
        if (p.getCroquisImage() != null) {
            croquisStockage.supprimer(p.getCroquisImage());
            auditService.log(ActionAudit.MODIFICATION, ENTITE, p.getId(), p.getNumeroPv(), "Image du croquis retirée du " + reference(p));
            p.setCroquisImage(null);
            p.setCroquisImageNom(null);
        }
        return toResponse(p);
    }

    @Transactional(readOnly = true)
    public byte[] imageCroquis(Long id) {
        byte[] b = croquisStockage.lire(charger(id).getCroquisImage());
        if (b == null) throw new ResourceNotFoundException("Image du croquis", id);
        return b;
    }

    /** Dessin du croquis calculé à partir des coordonnées des sommets (même moteur que les titres). */
    @Transactional(readOnly = true)
    public CroquisApercuResponse croquis(Long id) {
        PvBornage p = charger(id);
        boolean degres = "DEGRES".equals(p.getAngleUnite());
        List<BorneDto> bornes = new ArrayList<>();
        for (PvSommet s : p.getSommets()) {
            if (s.getCoordX() == null || s.getCoordY() == null) continue;
            BigDecimal angle = s.getAngle() == null ? null
                    : degres ? s.getAngle().multiply(BigDecimal.valueOf(200)).divide(BigDecimal.valueOf(180), 4, RoundingMode.HALF_UP) : s.getAngle();
            bornes.add(new BorneDto(s.getId(), s.getNumero(), s.getCoordX(), s.getCoordY(), s.getDescription(),
                    s.getLongueur(), angle, s.getVoisin()));
        }
        if (bornes.size() < 3) throw new BusinessException("Au moins 3 sommets avec coordonnées X et Y sont nécessaires pour dessiner le croquis");
        return croquisService.apercu(new CroquisApercuRequest(bornes, List.of(), p.getEchelleCroquis(), true, true, m2(p)));
    }

    // =====================================================================
    //  Conversions
    // =====================================================================
    private static String nomFichier(MultipartFile f, String defaut) {
        return f.getOriginalFilename() == null || f.getOriginalFilename().isBlank() ? defaut
                : Paths.get(f.getOriginalFilename()).getFileName().toString();
    }

    private static String t(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    static BigDecimal m2(PvBornage p) {
        if (p.getSuperficieHa() == null && p.getSuperficieA() == null && p.getSuperficieCa() == null) return null;
        long m2 = (p.getSuperficieHa() == null ? 0 : p.getSuperficieHa()) * 10000L
                + (p.getSuperficieA() == null ? 0 : p.getSuperficieA()) * 100L
                + (p.getSuperficieCa() == null ? 0 : p.getSuperficieCa());
        return BigDecimal.valueOf(m2);
    }

    private static String superficie(PvBornage p) {
        if (m2(p) == null) return null;
        StringBuilder b = new StringBuilder();
        if (p.getSuperficieHa() != null && p.getSuperficieHa() > 0) b.append(p.getSuperficieHa()).append(" ha ");
        b.append(String.format("%02d", p.getSuperficieA() == null ? 0 : p.getSuperficieA())).append(" a ");
        b.append(String.format("%02d", p.getSuperficieCa() == null ? 0 : p.getSuperficieCa())).append(" ca");
        return b.toString();
    }

    private static String reference(PvBornage p) {
        return "PV n° " + p.getNumeroPv() + " (" + PvConfigService.libelleCadastral(p.getCommune()) + ", "
                + p.getSecteur().getLibelle() + ")";
    }

    private PvListItem toListItem(PvBornage p) {
        Commune c = p.getCommune();
        PvSecteur s = p.getSecteur();
        return new PvListItem(p.getId(), p.getNumeroPv(), p.getNumeroCadastral(), p.getDemandeur(), p.getSituationParcelle(),
                c.getProvince().getId(), c.getProvince().getNom(), c.getId(), c.getNom(), PvConfigService.libelleCadastral(c),
                s.getMilieu(), s.getMilieu().getLibelle(), s.getId(), s.getCode(), s.getLibelle(),
                p.getLocalite() == null ? null : p.getLocalite().getNom(), p.getZone() == null ? null : p.getZone().getNom(),
                p.getDateBornage(), superficie(p), p.getGeometreNom(), p.getDocumentLien() != null, p.getCroquisImage() != null,
                p.getCreeLe());
    }

    private PvResponse toResponse(PvBornage p) {
        Commune c = p.getCommune();
        PvSecteur s = p.getSecteur();
        DocumentInfo doc = p.getDocumentLien() == null ? null
                : new DocumentInfo(p.getDocumentNom(), p.getDocumentType(), p.getDocumentTaille(), p.getDocumentLien(),
                p.getDocumentSha256(), fichiers.nombrePages(p.getDocumentLien()), p.getDocumentLe(), p.getDocumentPar());
        List<SommetDto> sommets = p.getSommets().stream().map(x -> new SommetDto(x.getId(), x.getNumero(), x.getDescription(),
                x.getLongueur(), x.getAngle(), x.getCoordX(), x.getCoordY(), x.getVoisin())).toList();
        return new PvResponse(p.getId(), p.getNumeroPv(),
                c.getProvince().getId(), c.getProvince().getNom(), c.getId(), c.getNom(), c.getNumeroCadastral(),
                PvConfigService.libelleCadastral(c), s.getMilieu(), s.getMilieu().getLibelle(), s.getId(), s.getCode(),
                s.getLibelle(), p.getZone() == null ? null : p.getZone().getId(), p.getZone() == null ? null : p.getZone().getNom(),
                p.getLocalite() == null ? null : p.getLocalite().getId(), p.getLocalite() == null ? null : p.getLocalite().getNom(),
                p.getDateBornage(), p.getGeometreNom(), p.getGeometreCadastre(), p.getDemandeur(), p.getSituationParcelle(),
                p.getContiguites(), p.getNumeroCadastral(), p.getVolume(), p.getFolio(), p.getMorcellementNumero(),
                p.getMorcellementVolume(), p.getMorcellementFolio(), p.getConstructions(), p.getInstruments(),
                p.getCertificatVolume(), p.getCertificatFolio(), p.getChefServiceNom(), p.getChefServiceDate(),
                p.getCadastreNumero(), p.getCadastreDate(), p.getDirecteurNom(),
                p.getAngleUnite(), p.getDescriptionCotes(), p.getTenantsAboutissants(),
                p.getSuperficieHa(), p.getSuperficieA(), p.getSuperficieCa(), p.getSuperficiePct(), p.getSuperficieLettres(),
                superficie(p), m2(p),
                p.getObservationsBornage(), p.getObservationsAutres(), p.getBornesPlacees(), p.getBornesExistantes(),
                p.getImpossibiliteSommet(), p.getImpossibiliteCause(), p.getReperageSommet(), p.getDresseLieu(),
                p.getDresseDate(), p.getProprietaireSignataire(), p.getEchelleCroquis(), p.getObservations(),
                sommets, p.getCroquisImage() != null, p.getCroquisImageNom(), doc,
                p.getCreeLe(), p.getCreePar(), p.getModifieLe(), p.getModifiePar());
    }
}
