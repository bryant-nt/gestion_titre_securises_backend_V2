package bi.gov.titres.service;

import bi.gov.titres.dto.response.DocumentResponse;
import bi.gov.titres.entity.DocumentScanne;
import bi.gov.titres.entity.TitreFoncier;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.entity.enums.TypeDocument;
import bi.gov.titres.exception.BusinessException;
import bi.gov.titres.exception.ResourceNotFoundException;
import bi.gov.titres.repository.DocumentScanneRepository;
import bi.gov.titres.repository.TitreFoncierRepository;
import bi.gov.titres.security.SecurityUtils;
import bi.gov.titres.util.HashUtils;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Documents scannés (ancien titre, PV de bornage, attestation...) affichés à côté du formulaire
 * d'indexation. Les TIFF et PDF sont convertis page par page en PNG pour la visionneuse.
 * <p>
 * Les fichiers ne sont PAS enregistrés dans la base : ils sont rangés sur le disque du serveur, dans
 * « documents-scannes/&lt;n° de dossier&gt;/ » (propriété app.documents.dossier). La base garde seulement
 * le lien relatif du fichier (colonne nom_stockage), son empreinte SHA-256 et ses métadonnées.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentService implements CorbeilleHandler {

    private static final Set<String> EXTENSIONS = Set.of("pdf", "tif", "tiff", "jpg", "jpeg", "png");
    private static final int LARGEUR_MAX = 1800;

    private final DocumentScanneRepository repository;
    private final TitreFoncierRepository titreRepository;
    private final AuditService auditService;
    private final CorbeilleService corbeilleService;
    private final TypeDocumentService typeDocumentService;

    private static final DateTimeFormatter HORODATAGE = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    @Value("${app.documents.dossier:./documents-scannes}")
    private String dossier;

    /** Ancien emplacement (fichiers sans sous-dossier, versions précédentes). */
    @Value("${app.stockage.dossier:./stockage-documents}")
    private String ancienDossier;

    @Transactional
    public DocumentResponse televerser(Long titreId, String typeChoisi, MultipartFile fichier) {
        String type = typeDocumentService.verifier(typeChoisi);
        TitreFoncier t = titreRepository.findById(titreId).filter(x -> !x.isSupprime())
                .orElseThrow(() -> new ResourceNotFoundException("Titre", titreId));
        if (fichier == null || fichier.isEmpty()) throw new BusinessException("Fichier vide");
        String nom = fichier.getOriginalFilename() == null ? "document" : Paths.get(fichier.getOriginalFilename()).getFileName().toString();
        String ext = nom.contains(".") ? nom.substring(nom.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        if (!EXTENSIONS.contains(ext)) throw new BusinessException("Format non accepté. Formats autorisés : PDF, TIFF, JPEG, PNG");
        try (InputStream in = fichier.getInputStream()) {
            return toResponse(enregistrer(t, type, nom, in));
        } catch (IOException e) {
            throw new BusinessException("Enregistrement du fichier impossible : " + e.getMessage());
        }
    }

    /** Enregistre un fichier produit par le logiciel (ex. PDF du duplicata) comme document du titre. */
    @Transactional
    public DocumentScanne enregistrer(TitreFoncier t, String type, String nom, byte[] contenu) {
        try (InputStream in = new java.io.ByteArrayInputStream(contenu)) {
            return enregistrer(t, type, nom, in);
        } catch (IOException e) {
            throw new BusinessException("Enregistrement du fichier impossible : " + e.getMessage());
        }
    }

    /** Copie le fichier dans documents-scannes/<n° de dossier>/ et enregistre son lien en base. */
    private DocumentScanne enregistrer(TitreFoncier t, String type, String nom, InputStream source) throws IOException {
        String ext = nom.contains(".") ? nom.substring(nom.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        if (!EXTENSIONS.contains(ext)) throw new BusinessException("Format non accepté. Formats autorisés : PDF, TIFF, JPEG, PNG");
        {
            Path racine = racine();
            // documents-scannes/<n° de dossier>/<TYPE>_<date-heure>_<aléa>.<ext>
            String relatif = dossierTitre(t) + "/" + type + "_" + LocalDateTime.now().format(HORODATAGE) + "_"
                    + UUID.randomUUID().toString().substring(0, 8) + "." + ext;
            Path cible = racine.resolve(relatif).normalize();
            if (!cible.startsWith(racine)) throw new BusinessException("Nom de fichier invalide");
            Files.createDirectories(cible.getParent());
            String stockage = racine.getFileName() + "/" + relatif;   // lien enregistré en base
            Files.copy(source, cible, StandardCopyOption.REPLACE_EXISTING);
            verifierSignature(cible, ext);
            String sha;
            try (InputStream in = Files.newInputStream(cible)) {
                sha = HashUtils.sha256(in);
            }
            DocumentScanne d = new DocumentScanne();
            d.setTitre(t);
            d.setTypeDocument(type);
            d.setNomOriginal(nom.length() > 255 ? nom.substring(0, 255) : nom);
            d.setNomStockage(stockage);
            d.setContentType(contentType(ext));
            d.setTaille(Files.size(cible));
            d.setChecksumSha256(sha);
            d.setCreePar(SecurityUtils.username());
            d.setCreeLe(LocalDateTime.now());
            repository.save(d);
            auditService.log(ActionAudit.TELEVERSEMENT, "DOCUMENT", d.getId(), t.getNumeroDossier(),
                    "Document « " + nom + " » (" + type + ") ajouté au titre " + t.getNumeroDossier());
            return d;
        }
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> lister(Long titreId) {
        return repository.findByTitreIdAndSupprimeFalseOrderByCreeLeAsc(titreId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public DocumentScanne charger(Long id) {
        DocumentScanne d = repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Document", id));
        if (d.isSupprime()) throw new ResourceNotFoundException("Document", id);
        return d;
    }

    public byte[] fichier(DocumentScanne d) {
        try {
            return Files.readAllBytes(chemin(d));
        } catch (IOException e) {
            throw new BusinessException("Fichier introuvable sur le serveur");
        }
    }

    /** Page n (à partir de 1) du document, en PNG. */
    public byte[] page(DocumentScanne d, int n) {
        try {
            BufferedImage img;
            String ext = extension(d);
            if ("pdf".equals(ext)) {
                try (PDDocument pdf = PDDocument.load(chemin(d).toFile())) {
                    if (n < 1 || n > pdf.getNumberOfPages()) throw new BusinessException("Page inexistante");
                    img = new PDFRenderer(pdf).renderImageWithDPI(n - 1, 130, ImageType.RGB);
                }
            } else {
                try (ImageInputStream in = ImageIO.createImageInputStream(chemin(d).toFile())) {
                    Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
                    if (!readers.hasNext()) throw new BusinessException("Format d'image non lisible");
                    ImageReader r = readers.next();
                    try {
                        r.setInput(in);
                        if (n < 1 || n > r.getNumImages(true)) throw new BusinessException("Page inexistante");
                        img = r.read(n - 1);
                    } finally {
                        r.dispose();
                    }
                }
            }
            img = reduire(img);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(img, "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            log.warn("Lecture du document {} impossible", d.getId(), e);
            throw new BusinessException("Lecture du document impossible : " + e.getMessage());
        }
    }

    public int nombrePages(DocumentScanne d) {
        try {
            String ext = extension(d);
            if ("pdf".equals(ext)) {
                try (PDDocument pdf = PDDocument.load(chemin(d).toFile())) {
                    return pdf.getNumberOfPages();
                }
            }
            try (ImageInputStream in = ImageIO.createImageInputStream(chemin(d).toFile())) {
                Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
                if (!readers.hasNext()) return 1;
                ImageReader r = readers.next();
                try {
                    r.setInput(in);
                    return r.getNumImages(true);
                } finally {
                    r.dispose();
                }
            }
        } catch (IOException e) {
            return 1;
        }
    }

    @Transactional
    public void supprimer(Long id, String motif) {
        DocumentScanne d = charger(id);
        d.setSupprime(true);
        d.setSupprimeLe(LocalDateTime.now());
        d.setSupprimePar(SecurityUtils.username());
        d.setMotifSuppression(motif);
        corbeilleService.envoyer(entite(), id, d.getTitre().getNumeroDossier(),
                "Document " + d.getNomOriginal(), toResponse(d), motif);
    }

    @Override
    public String entite() {
        return "DOCUMENT";
    }

    @Override
    @Transactional
    public void restaurer(Long id) {
        DocumentScanne d = repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Document", id));
        d.setSupprime(false);
        d.setSupprimeLe(null);
        d.setSupprimePar(null);
        d.setMotifSuppression(null);
    }

    @Override
    @Transactional
    public void purger(Long id) {
        DocumentScanne d = repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Document", id));
        supprimerFichier(d);
        repository.delete(d);
    }

    public void supprimerFichier(DocumentScanne d) {
        try {
            Files.deleteIfExists(chemin(d));
        } catch (IOException e) {
            log.warn("Suppression du fichier {} impossible", d.getNomStockage());
        }
    }

    public DocumentResponse toResponse(DocumentScanne d) {
        return new DocumentResponse(d.getId(), d.getTitre().getId(), d.getTypeDocument(), d.getNomOriginal(),
                d.getContentType(), d.getTaille(), d.getChecksumSha256(), nombrePages(d), d.getCreeLe(), d.getCreePar(),
                d.getNomStockage());
    }

    private Path racine() throws IOException {
        Path r = Paths.get(dossier).toAbsolutePath().normalize();
        Files.createDirectories(r);
        return r;
    }

    /** Fichier sur le disque à partir du lien enregistré en base. */
    private Path chemin(DocumentScanne d) {
        try {
            String lien = d.getNomStockage().replace('\\', '/');
            if (!lien.contains("/")) {
                // Document enregistré par une version précédente (dossier plat)
                return Paths.get(ancienDossier).toAbsolutePath().normalize().resolve(lien);
            }
            Path racine = racine();
            String prefixe = racine.getFileName() + "/";
            Path p = racine.resolve(lien.startsWith(prefixe) ? lien.substring(prefixe.length()) : lien).normalize();
            if (!p.startsWith(racine)) throw new BusinessException("Lien de document invalide");
            return p;
        } catch (IOException e) {
            throw new BusinessException("Dossier de stockage inaccessible");
        }
    }

    /** Nom du sous-dossier d'un titre : son n° de dossier, sans caractère spécial. */
    private static String dossierTitre(TitreFoncier t) {
        String n = t.getNumeroDossier() == null ? "titre-" + t.getId() : t.getNumeroDossier();
        return n.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private static String extension(DocumentScanne d) {
        String n = d.getNomStockage();
        return n.substring(n.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    /** Vérifie que le contenu correspond bien à l'extension (signature binaire). */
    private static void verifierSignature(Path p, String ext) throws IOException {
        byte[] h = new byte[4];
        try (InputStream in = Files.newInputStream(p)) {
            if (in.read(h) < 4) throw new BusinessException("Fichier invalide");
        }
        boolean ok = switch (ext) {
            case "pdf" -> h[0] == '%' && h[1] == 'P' && h[2] == 'D' && h[3] == 'F';
            case "png" -> (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G';
            case "jpg", "jpeg" -> (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8;
            case "tif", "tiff" -> (h[0] == 'I' && h[1] == 'I') || (h[0] == 'M' && h[1] == 'M');
            default -> false;
        };
        if (!ok) {
            Files.deleteIfExists(p);
            throw new BusinessException("Le contenu du fichier ne correspond pas à son extension");
        }
    }

    private static String contentType(String ext) {
        return switch (ext) {
            case "pdf" -> "application/pdf";
            case "png" -> "image/png";
            case "jpg", "jpeg" -> "image/jpeg";
            default -> "image/tiff";
        };
    }

    private static BufferedImage reduire(BufferedImage src) {
        if (src.getWidth() <= LARGEUR_MAX) return convertirRgb(src);
        int w = LARGEUR_MAX, h = (int) Math.round(src.getHeight() * (LARGEUR_MAX / (double) src.getWidth()));
        BufferedImage dst = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = dst.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return dst;
    }

    private static BufferedImage convertirRgb(BufferedImage src) {
        if (src.getType() == BufferedImage.TYPE_INT_RGB) return src;
        BufferedImage dst = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = dst.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return dst;
    }
}
