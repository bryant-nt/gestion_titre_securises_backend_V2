package bi.gov.titres.service;

import bi.gov.titres.croquis.CroquisInput;
import bi.gov.titres.croquis.CroquisMoteur;
import bi.gov.titres.croquis.CroquisResultat;
import bi.gov.titres.croquis.Pt;
import bi.gov.titres.croquis.SvgRenderer;
import bi.gov.titres.dto.commun.BorneDto;
import bi.gov.titres.dto.commun.ConstructionDto;
import bi.gov.titres.dto.request.CroquisApercuRequest;
import bi.gov.titres.dto.response.CroquisApercuResponse;
import bi.gov.titres.entity.TitreFoncier;
import bi.gov.titres.mapper.TitreMapper;
import bi.gov.titres.util.Lettres;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Passerelle entre les données saisies et le moteur de croquis. */
@Service
@RequiredArgsConstructor
public class CroquisService {

    /** Dimensions de référence du cadre (aperçu écran) – le PDF recalcule selon la place disponible. */
    public static final double CADRE_L = 116, CADRE_H = 80;

    private final ParametreService parametreService;
    private final TitreMapper mapper;

    public CroquisApercuResponse apercu(CroquisApercuRequest r) {
        CroquisResultat res = CroquisMoteur.calculer(input(r.bornes(), r.constructions(), r.echelleForcee(),
                Boolean.TRUE.equals(r.afficherLongueurs()), r.afficherNumeros() == null || r.afficherNumeros(),
                r.superficieOfficielleM2(), CADRE_L, CADRE_H));
        return toResponse(res, r.superficieOfficielleM2());
    }

    public CroquisApercuResponse apercu(TitreFoncier t) {
        return toResponse(calculer(t, CADRE_L, CADRE_H), t.getSuperficieOfficielleM2());
    }

    public CroquisResultat calculer(TitreFoncier t, double largeur, double hauteur) {
        List<BorneDto> bornes = t.getBornes().stream().map(b -> new BorneDto(b.getId(), b.getNumero(), b.getCoordX(),
                b.getCoordY(), b.getTypeBorne(), b.getLongueurDeclaree(), b.getAngleDeclareGrades(), b.getVoisin())).toList();
        List<ConstructionDto> constructions = t.getConstructions().stream().map(c -> new ConstructionDto(c.getId(),
                c.getLibelle(), c.getRemplissage(), mapper.points(c.getCoordonnees()))).toList();
        return CroquisMoteur.calculer(input(bornes, constructions, t.getEchelleCroquis(), t.isAfficherLongueurs(),
                t.isAfficherNumerosBornes(), t.getSuperficieOfficielleM2(), largeur, hauteur));
    }

    private CroquisInput input(List<BorneDto> bornes, List<ConstructionDto> constructions, Integer echelle,
                               boolean longueurs, boolean numeros, BigDecimal superficie, double l, double h) {
        List<CroquisInput.Sommet> sommets = new ArrayList<>();
        if (bornes != null) {
            for (BorneDto b : bornes) {
                if (b == null || b.x() == null || b.y() == null) continue;
                sommets.add(new CroquisInput.Sommet(b.numero() == null ? "?" : b.numero(), b.x().doubleValue(),
                        b.y().doubleValue(), b.voisin(),
                        b.longueurDeclaree() == null ? null : b.longueurDeclaree().doubleValue(),
                        b.angleDeclareGrades() == null ? null : b.angleDeclareGrades().doubleValue()));
            }
        }
        List<CroquisInput.Construction> cons = new ArrayList<>();
        if (constructions != null) {
            for (ConstructionDto c : constructions) {
                if (c == null || c.points() == null) continue;
                List<Pt> pts = c.points().stream().filter(p -> p != null && p.size() >= 2 && p.get(0) != null && p.get(1) != null)
                        .map(p -> new Pt(p.get(0), p.get(1))).toList();
                cons.add(new CroquisInput.Construction(c.libelle(), c.remplissage() == null ? "HACHURE" : c.remplissage().name(), pts));
            }
        }
        return new CroquisInput(sommets, cons, echelle, longueurs, numeros, l, h,
                parametreService.getDouble("ECART_LONGUEUR_TOLERE_M", 0.10),
                superficie == null ? null : superficie.doubleValue(),
                parametreService.getDouble("ECART_SUPERFICIE_TOLERE_PCT", 1));
    }

    private CroquisApercuResponse toResponse(CroquisResultat r, BigDecimal superficieOfficielle) {
        BigDecimal retenue = superficieOfficielle != null ? superficieOfficielle : BigDecimal.valueOf(r.superficieM2());
        return new CroquisApercuResponse(SvgRenderer.rendre(r.dessin()), r.superficieM2(),
                Lettres.superficieEnLettres(retenue), Lettres.superficieEnChiffres(retenue), r.perimetreM(), r.echelle(),
                r.cotes(), r.sommets(), r.erreurs(), r.alertes(), r.contiguitesSuggerees(), r.valide());
    }
}
