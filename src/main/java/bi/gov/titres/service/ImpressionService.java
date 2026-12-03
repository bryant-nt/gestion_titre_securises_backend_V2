package bi.gov.titres.service;

import bi.gov.titres.dto.response.DemandeReimpressionResponse;
import bi.gov.titres.dto.response.ImpressionResponse;
import bi.gov.titres.dto.response.PageResponse;
import bi.gov.titres.dto.response.VerificationResponse;
import bi.gov.titres.entity.DemandeReimpression;
import bi.gov.titres.entity.DocumentScanne;
import bi.gov.titres.entity.Impression;
import bi.gov.titres.entity.TitreFoncier;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.entity.enums.StatutDemande;
import bi.gov.titres.entity.enums.StatutTitre;
import bi.gov.titres.entity.enums.TypeDocument;
import bi.gov.titres.entity.enums.TypeImpression;
import bi.gov.titres.entity.enums.TypeNotification;
import bi.gov.titres.entity.enums.TypeTitre;
import bi.gov.titres.exception.BusinessException;
import bi.gov.titres.exception.ResourceNotFoundException;
import bi.gov.titres.pdf.TitreDocument;
import bi.gov.titres.pdf.TitrePdfGenerator;
import bi.gov.titres.repository.DemandeReimpressionRepository;
import bi.gov.titres.repository.ImpressionRepository;
import bi.gov.titres.security.SecurityUtils;
import bi.gov.titres.util.HashUtils;
import bi.gov.titres.util.Lettres;
import bi.gov.titres.util.RequestUtils;
import java.io.IOException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Impression sécurisée : aperçu (filigrane), impression unique, réimpression uniquement
 * après une demande motivée approuvée par l'administrateur. Chaque impression reçoit
 * un numéro de série et un code de vérification (QR code).
 */
@Service
@RequiredArgsConstructor
public class ImpressionService {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final TitreService titreService;
    private final TexteTitreService texteService;
    private final ImpressionRepository impressionRepository;
    private final DemandeReimpressionRepository demandeRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final DocumentService documentService;
    private final ArchiveService archiveService;

    public record PdfGenere(byte[] contenu, String nomFichier, String numeroSerie) {
    }

    // =====================================================================
    //  Aperçu et impression
    // =====================================================================
    @Transactional(readOnly = true)
    public PdfGenere apercu(Long titreId, TypeTitre exemplaire) {
        TitreFoncier t = titreService.charger(titreId);
        TypeTitre e = exemplaire == null ? TypeTitre.ORIGINAL : exemplaire;
        byte[] pdf = generer(t, true, null, null, e);
        return new PdfGenere(pdf, "apercu-" + e.name().toLowerCase() + "-" + t.getNumeroDossier() + ".pdf", null);
    }

    /**
     * Imprime UN exemplaire : l'ORIGINAL (papier sécurisé, remis au titulaire) ou le DUPLICATA
     * (papier simple, archives). Chacun ne s'imprime qu'une fois ; une réimpression exige une demande approuvée
     * pour cet exemplaire. Seul l'original fait passer le titre au statut « Imprimé ».
     */
    @Transactional
    public PdfGenere imprimer(Long titreId, TypeTitre exemplaire) {
        TypeTitre ex = exemplaire == null ? TypeTitre.ORIGINAL : exemplaire;
        boolean original = ex == TypeTitre.ORIGINAL;
        TitreFoncier t = titreService.charger(titreId);
        var actions = titreService.actions(t);
        boolean autorise = original ? actions.imprimer() : actions.imprimerDuplicata();
        if (!autorise) {
            String raison = original ? actions.raisonImpressionBloquee() : actions.raisonDuplicataBloque();
            throw new BusinessException(raison != null ? raison : "Impression non autorisée", HttpStatus.CONFLICT);
        }
        long deja = impressionRepository.countByTitreIdAndExemplaire(titreId, ex);
        TypeImpression type = deja > 0 ? TypeImpression.REIMPRESSION : TypeImpression.ORIGINALE;
        DemandeReimpression demande = null;
        if (type == TypeImpression.REIMPRESSION) {
            demande = demandeRepository.findFirstByTitreIdAndExemplaireAndStatutOrderByDateDemandeAsc(titreId, ex, StatutDemande.APPROUVEE)
                    .orElseThrow(() -> new BusinessException("Aucune réimpression approuvée pour cet exemplaire", HttpStatus.CONFLICT));
        }
        int ordre = (int) deja + 1;
        Long max = impressionRepository.maxId();
        String serie = numeroSerie((max == null ? 0 : max) + 1);
        String code = codeVerification();
        byte[] pdf = generer(t, false, serie, code, ex);

        impressionRepository.invaliderPrecedentes(titreId, ex);
        Impression i = new Impression();
        i.setTitre(t);
        i.setExemplaire(ex);
        i.setNumeroSerie(serie);
        i.setCodeVerification(code);
        i.setEmpreinteSha256(HashUtils.sha256(pdf));
        i.setTypeImpression(type);
        i.setNumeroOrdre(ordre);
        i.setValide(true);
        i.setDemande(demande);
        i.setImprimePar(SecurityUtils.username());
        i.setImprimeLe(LocalDateTime.now());
        i.setAdresseIp(RequestUtils.ipCourante());
        impressionRepository.save(i);

        if (demande != null) demande.setStatut(StatutDemande.UTILISEE);
        if (original) {
            t.setImprime(true);
            t.setStatut(StatutTitre.IMPRIME);
            t.setNombreImpressions(ordre);
            t.setDerniereImpressionLe(LocalDateTime.now());
        }

        // Archive : le dossier est créé s'il n'existe pas encore ; le PDF du DUPLICATA imprimé y est enregistré
        archiveService.versementAutomatique(t, original ? "impression de l'original" : "impression du duplicata");
        if (!original) {
            DocumentScanne doc = documentService.enregistrer(t, TypeDocument.DUPLICATA_TITRE.name(),
                    "Duplicata " + t.getNumeroDossier() + " " + serie + ".pdf", pdf);
            archiveService.archiverDocument(t, doc, "Duplicata imprimé (n° de série " + serie + ") enregistré dans l'archive");
        }

        String quoi = (original ? "de l'ORIGINAL (papier sécurisé)" : "du DUPLICATA (papier simple)");
        auditService.log(type == TypeImpression.ORIGINALE ? ActionAudit.IMPRESSION : ActionAudit.REIMPRESSION, TitreService.ENTITE,
                titreId, t.getNumeroDossier(), (type == TypeImpression.ORIGINALE ? "Impression " : "Réimpression ") + quoi
                        + " – n° de série " + serie + (demande != null ? " (demande n° " + demande.getId() + ")" : ""));
        return new PdfGenere(pdf, ex.name().toLowerCase() + "-" + t.getNumeroDossier() + "-" + serie + ".pdf", serie);
    }

    private byte[] generer(TitreFoncier t, boolean apercu, String serie, String code, TypeTitre exemplaire) {
        try {
            return new TitrePdfGenerator().generer(texteService.document(t, apercu, serie, code, exemplaire));
        } catch (IOException e) {
            throw new BusinessException("Génération du PDF impossible : " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // =====================================================================
    //  Demandes de réimpression
    // =====================================================================
    @Transactional
    public DemandeReimpressionResponse demander(Long titreId, String motif, TypeTitre exemplaire) {
        TypeTitre ex = exemplaire == null ? TypeTitre.ORIGINAL : exemplaire;
        TitreFoncier t = titreService.charger(titreId);
        var actions = titreService.actions(t);
        if (ex == TypeTitre.ORIGINAL ? !actions.demanderReimpression() : !actions.demanderReimpressionDuplicata()) {
            throw new BusinessException("Demande impossible : cet exemplaire doit être imprimé et sans demande en cours", HttpStatus.CONFLICT);
        }
        DemandeReimpression d = new DemandeReimpression();
        d.setExemplaire(ex);
        d.setTitre(t);
        d.setDemandeur(SecurityUtils.username());
        d.setMotif(motif.trim());
        d.setDateDemande(LocalDateTime.now());
        demandeRepository.save(d);
        auditService.log(ActionAudit.DEMANDE_REIMPRESSION, TitreService.ENTITE, titreId, t.getNumeroDossier(),
                "Demande de réimpression n° " + d.getId() + " (" + ex.getMention() + "). Motif : " + motif);
        notificationService.notifierPermission("REIMPRESSION_APPROVE", "Demande de réimpression",
                SecurityUtils.username() + " demande la réimpression de l'exemplaire " + ex.getMention() + " du titre "
                        + t.getNumeroDossier() + ". Motif : " + motif,
                TypeNotification.ACTION, "/impressions/demandes");
        return toResponse(d);
    }

    @Transactional
    public DemandeReimpressionResponse approuver(Long demandeId, String commentaire) {
        DemandeReimpression d = enAttente(demandeId);
        d.setStatut(StatutDemande.APPROUVEE);
        traiter(d, commentaire);
        auditService.log(ActionAudit.APPROBATION_REIMPRESSION, TitreService.ENTITE, d.getTitre().getId(),
                d.getTitre().getNumeroDossier(), "Réimpression de l'exemplaire " + d.getExemplaire().getMention()
                        + " approuvée (demande n° " + d.getId() + ")"
                        + (commentaire == null || commentaire.isBlank() ? "" : ". Commentaire : " + commentaire));
        notificationService.notifierUtilisateur(d.getDemandeur(), "Réimpression approuvée",
                "Votre demande de réimpression du titre " + d.getTitre().getNumeroDossier() + " a été approuvée.",
                TypeNotification.SUCCES, "/titres/" + d.getTitre().getId());
        notificationService.notifierPermission("TITRE_PRINT", "Réimpression autorisée",
                "L'exemplaire " + d.getExemplaire().getMention() + " du titre " + d.getTitre().getNumeroDossier()
                        + " peut être réimprimé une fois (" + d.getExemplaire().getPapier() + ").", TypeNotification.INFO,
                "/titres/" + d.getTitre().getId());
        return toResponse(d);
    }

    @Transactional
    public DemandeReimpressionResponse rejeter(Long demandeId, String motif) {
        DemandeReimpression d = enAttente(demandeId);
        d.setStatut(StatutDemande.REJETEE);
        traiter(d, motif);
        auditService.log(ActionAudit.REJET_REIMPRESSION, TitreService.ENTITE, d.getTitre().getId(), d.getTitre().getNumeroDossier(),
                "Réimpression refusée (demande n° " + d.getId() + "). Motif : " + motif);
        notificationService.notifierUtilisateur(d.getDemandeur(), "Réimpression refusée",
                "Votre demande de réimpression du titre " + d.getTitre().getNumeroDossier() + " a été refusée. Motif : " + motif,
                TypeNotification.ALERTE, "/titres/" + d.getTitre().getId());
        return toResponse(d);
    }

    private void traiter(DemandeReimpression d, String commentaire) {
        if (d.getDemandeur().equals(SecurityUtils.username())
                && !SecurityUtils.principal().map(p -> "SUPER_ADMIN".equals(p.getRole())).orElse(false)) {
            throw new BusinessException("Vous ne pouvez pas traiter votre propre demande", HttpStatus.CONFLICT);
        }
        d.setTraitePar(SecurityUtils.username());
        d.setDateTraitement(LocalDateTime.now());
        d.setCommentaire(commentaire);
    }

    private DemandeReimpression enAttente(Long id) {
        DemandeReimpression d = demandeRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Demande", id));
        if (d.getStatut() != StatutDemande.EN_ATTENTE) throw new BusinessException("Cette demande a déjà été traitée", HttpStatus.CONFLICT);
        return d;
    }

    @Transactional(readOnly = true)
    public PageResponse<DemandeReimpressionResponse> demandes(StatutDemande statut, boolean miennes, int page, int size) {
        return PageResponse.of(demandeRepository.rechercher(statut, miennes ? SecurityUtils.username() : null,
                PageRequest.of(page, Math.min(size, 200), Sort.by(Sort.Direction.DESC, "dateDemande"))), ImpressionService::toResponse);
    }

    @Transactional(readOnly = true)
    public PageResponse<ImpressionResponse> registre(TypeImpression type, String q, LocalDateTime debut, LocalDateTime fin, int page, int size) {
        return PageResponse.of(impressionRepository.rechercher(type, q == null || q.isBlank() ? null : q.trim(), debut, fin,
                PageRequest.of(page, Math.min(size, 1000), Sort.by(Sort.Direction.DESC, "imprimeLe"))), ImpressionService::toResponse);
    }

    // =====================================================================
    //  Vérification publique (QR code)
    // =====================================================================
    @Transactional(readOnly = true)
    public VerificationResponse verifier(String code) {
        Optional<Impression> opt = impressionRepository.findByCodeVerification(code == null ? "" : code.trim().toUpperCase());
        if (opt.isEmpty()) {
            return new VerificationResponse(false, "Code inconnu : ce document n'a pas été émis par le système.",
                    null, null, null, null, null, null, null, null, null, null, null, null);
        }
        Impression i = opt.get();
        TitreFoncier t = i.getTitre();
        if (t.isSupprime()) {
            return new VerificationResponse(false, "Ce titre a été annulé.", i.getNumeroSerie(), null, null, null, null,
                    null, null, null, null, i.getImprimeLe(), i.getTypeImpression().name(), i.getExemplaire().name());
        }
        String message = i.isValide() ? "Titre authentique : " + i.getExemplaire().getMention() + " (" + i.getExemplaire().getDestination()
                + "), conforme à la dernière impression enregistrée de cet exemplaire."
                : "ATTENTION : cet exemplaire a été remplacé par une réimpression plus récente. Il n'est plus valable.";
        String titulaire = t.getProprietaires().isEmpty() ? "" : masquer(t.getProprietaires().get(0).getNom(), t.getProprietaires().get(0).getPrenom());
        return new VerificationResponse(i.isValide(), message, i.getNumeroSerie(), t.getNumeroDossier(), t.getVolume(),
                t.getFolio(), t.getNumeroCadastral(), t.getCommune().getNom(), t.getLocalite(), titulaire,
                Lettres.superficieEnChiffres(t.getSuperficieRetenueM2()), i.getImprimeLe(), i.getTypeImpression().name(),
                i.getExemplaire().name());
    }

    private static String masquer(String nom, String prenom) {
        String p = prenom == null || prenom.isBlank() ? "" : " " + prenom.charAt(0) + ".";
        return nom + p;
    }

    // =====================================================================
    //  Numéros
    // =====================================================================
    private static String numeroSerie(long rang) {
        return String.format("TFS-%d-%07d", Year.now().getValue(), rang);
    }

    /** Code lisible de 16 caractères (sans 0/O ni 1/I) : XXXX-XXXX-XXXX-XXXX */
    private static String codeVerification() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            if (i > 0 && i % 4 == 0) sb.append('-');
            sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }

    public static ImpressionResponse toResponse(Impression i) {
        return new ImpressionResponse(i.getId(), i.getTitre().getId(), i.getTitre().getNumeroDossier(), i.getNumeroSerie(),
                i.getCodeVerification(), i.getTypeImpression().name(), i.getNumeroOrdre(), i.isValide(), i.getImprimePar(),
                i.getImprimeLe(), i.getAdresseIp(), i.getDemande() == null ? null : i.getDemande().getId(),
                i.getExemplaire().name());
    }

    public static DemandeReimpressionResponse toResponse(DemandeReimpression d) {
        return new DemandeReimpressionResponse(d.getId(), d.getTitre().getId(), d.getTitre().getNumeroDossier(),
                d.getTitre().getProprietairePrincipal(), d.getDemandeur(), d.getMotif(), d.getStatut().name(),
                d.getDateDemande(), d.getTraitePar(), d.getDateTraitement(), d.getCommentaire(), d.getExemplaire().name());
    }

    public List<ImpressionResponse> impressionsTitre(Long titreId) {
        return impressionRepository.findByTitreIdOrderByImprimeLeDesc(titreId).stream().map(ImpressionService::toResponse).toList();
    }
}
