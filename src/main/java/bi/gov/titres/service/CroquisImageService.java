package bi.gov.titres.service;

import bi.gov.titres.dto.response.TitreResponse;
import bi.gov.titres.entity.TitreFoncier;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.exception.BusinessException;
import bi.gov.titres.exception.ResourceNotFoundException;
import bi.gov.titres.mapper.TitreMapper;
import java.io.IOException;
import java.nio.file.Paths;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** Image du croquis choisie par l'utilisateur dans son répertoire (remplace le dessin automatique). */
@Service
@RequiredArgsConstructor
public class CroquisImageService {

    private final TitreService titreService;
    private final TitreMapper mapper;
    private final CroquisImageStockage stockage;
    private final AuditService auditService;

    @Transactional
    public TitreResponse televerser(Long titreId, MultipartFile fichier) {
        TitreFoncier t = modifiable(titreId);
        if (fichier == null || fichier.isEmpty()) throw new BusinessException("Fichier vide");
        String nom = fichier.getOriginalFilename() == null ? "croquis" : Paths.get(fichier.getOriginalFilename()).getFileName().toString();
        String stocke;
        try {
            stocke = stockage.enregistrer(fichier.getBytes(), nom);
        } catch (IOException e) {
            throw new BusinessException("Lecture du fichier impossible");
        }
        String ancien = t.getCroquisImage();
        t.setCroquisImage(stocke);
        t.setCroquisImageNom(nom.length() > 255 ? nom.substring(0, 255) : nom);
        stockage.supprimer(ancien);
        auditService.log(ActionAudit.TELEVERSEMENT, TitreService.ENTITE, t.getId(), t.getNumeroDossier(),
                "Image du croquis « " + nom + " » " + (ancien == null ? "ajoutée" : "remplacée") + " pour le titre " + t.getNumeroDossier());
        return mapper.toResponse(t, titreService.actions(t));
    }

    @Transactional(readOnly = true)
    public byte[] image(Long titreId) {
        TitreFoncier t = titreService.charger(titreId);
        byte[] b = stockage.lire(t.getCroquisImage());
        if (b == null) throw new ResourceNotFoundException("Image du croquis", titreId);
        return b;
    }

    @Transactional
    public TitreResponse retirer(Long titreId) {
        TitreFoncier t = modifiable(titreId);
        if (t.getCroquisImage() != null) {
            stockage.supprimer(t.getCroquisImage());
            auditService.log(ActionAudit.MODIFICATION, TitreService.ENTITE, t.getId(), t.getNumeroDossier(),
                    "Image du croquis « " + t.getCroquisImageNom() + " » retirée du titre " + t.getNumeroDossier());
            t.setCroquisImage(null);
            t.setCroquisImageNom(null);
        }
        return mapper.toResponse(t, titreService.actions(t));
    }

    private TitreFoncier modifiable(Long id) {
        TitreFoncier t = titreService.charger(id);
        if (!titreService.actions(t).modifier()) {
            throw new BusinessException("Ce titre ne peut plus être modifié (statut : " + t.getStatut().getLibelle() + ")", HttpStatus.CONFLICT);
        }
        return t;
    }
}
