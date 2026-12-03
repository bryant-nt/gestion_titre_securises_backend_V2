package bi.gov.titres.service;

import bi.gov.titres.exception.BusinessException;
import bi.gov.titres.util.HashUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Stockage des PV numérisés sur le disque, dans le dossier du backend « pv-scannes »
 * (propriété app.pv.dossier, créé automatiquement) : pv-scannes/&lt;commune&gt;/PV-&lt;n°&gt;_&lt;date-heure&gt;_&lt;aléa&gt;.&lt;ext&gt;.
 * La base ne garde que le lien relatif.
 */
@Slf4j
@Component
public class PvFichierStockage {

    private static final Set<String> EXTENSIONS = Set.of("pdf", "tif", "tiff", "jpg", "jpeg", "png");
    private static final int LARGEUR_MAX = 1800;
    private static final DateTimeFormatter HORODATAGE = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    @Value("${app.pv.dossier:./pv-scannes}")
    private String dossier;

    public record Fichier(String lien, String contentType, long taille, String sha256) {
    }

    public Fichier enregistrer(byte[] contenu, String nomOriginal, String sousDossier, String prefixe) {
        if (contenu == null || contenu.length == 0) throw new BusinessException("Fichier vide");
        String ext = extension(nomOriginal);
        if (!EXTENSIONS.contains(ext)) throw new BusinessException("Format non accepté. Formats autorisés : PDF, TIFF, JPEG, PNG");
        verifierSignature(contenu, ext);
        try {
            Path racine = racine();
            String relatif = propre(sousDossier) + "/" + propre(prefixe) + "_" + LocalDateTime.now().format(HORODATAGE) + "_"
                    + UUID.randomUUID().toString().substring(0, 8) + "." + ext;
            Path cible = racine.resolve(relatif).normalize();
            if (!cible.startsWith(racine)) throw new BusinessException("Nom de fichier invalide");
            Files.createDirectories(cible.getParent());
            Files.write(cible, contenu);
            String sha;
            try (InputStream in = new ByteArrayInputStream(contenu)) {
                sha = HashUtils.sha256(in);
            }
            return new Fichier(racine.getFileName() + "/" + relatif, contentType(ext), contenu.length, sha);
        } catch (IOException e) {
            throw new BusinessException("Enregistrement du fichier impossible : " + e.getMessage());
        }
    }

    public byte[] lire(String lien) {
        try {
            return Files.readAllBytes(chemin(lien));
        } catch (IOException e) {
            throw new BusinessException("Fichier introuvable sur le serveur");
        }
    }

    public void supprimer(String lien) {
        if (lien == null) return;
        try {
            Files.deleteIfExists(chemin(lien));
        } catch (IOException | BusinessException e) {
            log.warn("Suppression du fichier {} impossible", lien, e);
        }
    }

    /** Page n (à partir de 1) en PNG, pour la visionneuse. */
    public byte[] page(String lien, int n) {
        try {
            BufferedImage img;
            if ("pdf".equals(extension(lien))) {
                try (PDDocument pdf = PDDocument.load(chemin(lien).toFile())) {
                    if (n < 1 || n > pdf.getNumberOfPages()) throw new BusinessException("Page inexistante");
                    img = new PDFRenderer(pdf).renderImageWithDPI(n - 1, 130, ImageType.RGB);
                }
            } else {
                try (ImageInputStream in = ImageIO.createImageInputStream(chemin(lien).toFile())) {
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
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(reduire(img), "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new BusinessException("Lecture du document impossible : " + e.getMessage());
        }
    }

    public int nombrePages(String lien) {
        if (lien == null) return 0;
        try {
            if ("pdf".equals(extension(lien))) {
                try (PDDocument pdf = PDDocument.load(chemin(lien).toFile())) {
                    return pdf.getNumberOfPages();
                }
            }
            try (ImageInputStream in = ImageIO.createImageInputStream(chemin(lien).toFile())) {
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
        } catch (IOException | BusinessException e) {
            return 1;
        }
    }

    private Path racine() throws IOException {
        Path r = Paths.get(dossier).toAbsolutePath().normalize();
        Files.createDirectories(r);
        return r;
    }

    private Path chemin(String lien) {
        try {
            Path racine = racine();
            String l = lien.replace('\\', '/');
            String prefixe = racine.getFileName() + "/";
            Path p = racine.resolve(l.startsWith(prefixe) ? l.substring(prefixe.length()) : l).normalize();
            if (!p.startsWith(racine)) throw new BusinessException("Lien de fichier invalide");
            return p;
        } catch (IOException e) {
            throw new BusinessException("Dossier de stockage inaccessible");
        }
    }

    private static String propre(String s) {
        String v = s == null || s.isBlank() ? "divers" : s.trim();
        return v.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private static String extension(String nom) {
        return nom != null && nom.contains(".") ? nom.substring(nom.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
    }

    private static void verifierSignature(byte[] h, String ext) {
        boolean ok = h.length >= 4 && switch (ext) {
            case "pdf" -> h[0] == '%' && h[1] == 'P' && h[2] == 'D' && h[3] == 'F';
            case "png" -> (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G';
            case "jpg", "jpeg" -> (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8;
            case "tif", "tiff" -> (h[0] == 'I' && h[1] == 'I') || (h[0] == 'M' && h[1] == 'M');
            default -> false;
        };
        if (!ok) throw new BusinessException("Le contenu du fichier ne correspond pas à son extension");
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
        int w = Math.min(src.getWidth(), LARGEUR_MAX);
        int h = (int) Math.round(src.getHeight() * (w / (double) src.getWidth()));
        BufferedImage dst = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = dst.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return dst;
    }
}
