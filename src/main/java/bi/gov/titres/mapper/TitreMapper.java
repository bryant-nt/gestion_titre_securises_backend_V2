package bi.gov.titres.mapper;

import bi.gov.titres.dto.commun.BorneDto;
import bi.gov.titres.dto.commun.ConstructionDto;
import bi.gov.titres.dto.commun.ProprietaireDto;
import bi.gov.titres.dto.request.TitreRequest;
import bi.gov.titres.dto.response.TitreListItem;
import bi.gov.titres.dto.response.TitreResponse;
import bi.gov.titres.entity.Commune;
import bi.gov.titres.entity.Proprietaire;
import bi.gov.titres.entity.TitreBorne;
import bi.gov.titres.entity.TitreConstruction;
import bi.gov.titres.entity.TitreFoncier;
import bi.gov.titres.entity.enums.NatureTitre;
import bi.gov.titres.entity.enums.Remplissage;
import bi.gov.titres.entity.enums.TypeTitre;
import bi.gov.titres.util.Lettres;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class TitreMapper {

    private static final ObjectMapper JSON = new ObjectMapper();

    /** Copie les champs saisis dans l'entité (les collections sont remplacées). */
    public void appliquer(TitreFoncier t, TitreRequest r, Commune commune, String conservateurDefaut) {
        t.setTypeTitre(r.typeTitre() == null ? TypeTitre.DUPLICATA : r.typeTitre());
        t.setNature(r.nature() == null ? NatureTitre.PREMIERE_DELIVRANCE : r.nature());
        boolean remplacement = t.getNature() == NatureTitre.REMPLACEMENT;
        t.setRemplaceNumero(remplacement ? trim(r.remplaceNumero()) : null);
        t.setRemplaceVolume(remplacement && r.remplaceVolume() != null ? trim(r.remplaceVolume()).toUpperCase() : null);
        t.setRemplaceFolio(remplacement ? trim(r.remplaceFolio()) : null);
        t.setRemplaceDate(remplacement ? r.remplaceDate() : null);
        t.setRemplaceEtat(remplacement ? r.remplaceEtat() : null);
        t.setCommune(commune);
        t.setZone(trim(r.zone()));
        t.setLocalite(trim(r.localite()));
        t.setVolume(trim(r.volume()).toUpperCase());
        t.setFolio(trim(r.folio()));
        t.setNumeroCadastral(trim(r.numeroCadastral()));
        t.setTypeActe(r.typeActe());
        t.setActeDate(r.acteDate());
        t.setActeAutorite(trim(r.acteAutorite()));
        t.setAncienTitreVolume(trim(r.ancienTitreVolume()));
        t.setAncienTitreFolio(trim(r.ancienTitreFolio()));
        t.setNotaireLieu(trim(r.notaireLieu()));
        t.setDateReception(r.dateReception());
        t.setOrdreGeneral(trim(r.ordreGeneral()));
        t.setOrdreSpecial(trim(r.ordreSpecial()));
        t.setTexteActeLibre(trim(r.texteActeLibre()));
        t.setUsageParcelle(trim(r.usageParcelle()));
        t.setContiguNord(trim(r.contiguNord()));
        t.setContiguEst(trim(r.contiguEst()));
        t.setContiguSud(trim(r.contiguSud()));
        t.setContiguOuest(trim(r.contiguOuest()));
        t.setTexteContiguite(trim(r.texteContiguite()));
        t.setDescriptionConstructions(trim(r.descriptionConstructions()));
        t.setNumeroPv(trim(r.numeroPv()));
        t.setDatePv(r.datePv());
        t.setGeometre(trim(r.geometre()));
        t.setSuperficieOfficielleM2(r.superficieOfficielleM2());
        t.setEchelleCroquis(r.echelleCroquis() != null && r.echelleCroquis() > 0 ? r.echelleCroquis() : null);
        t.setAfficherLongueurs(Boolean.TRUE.equals(r.afficherLongueurs()));
        t.setAfficherNumerosBornes(r.afficherNumerosBornes() == null || r.afficherNumerosBornes());
        t.setLieuDelivrance(trim(r.lieuDelivrance()));
        t.setDateDelivrance(r.dateDelivrance());
        t.setConservateurNom(r.conservateurNom() == null || r.conservateurNom().isBlank() ? conservateurDefaut : r.conservateurNom().trim());
        t.setInclureAnnotation(r.inclureAnnotation() == null || r.inclureAnnotation());
        t.setQuittanceNumero(trim(r.quittanceNumero()));
        t.setQuittanceDate(r.quittanceDate());
        t.setAnnotationsSupplementaires(trim(r.annotationsSupplementaires()));
        t.setObservations(trim(r.observations()));

        t.getProprietaires().clear();
        int ordre = 1;
        for (ProprietaireDto p : r.proprietaires()) {
            Proprietaire e = new Proprietaire();
            e.setTitre(t);
            e.setOrdre(ordre++);
            e.setCivilite(p.civilite());
            e.setNom(trim(p.nom()).toUpperCase());
            e.setPrenom(trim(p.prenom()));
            e.setNomPere(trim(p.nomPere()) == null ? null : p.nomPere().trim().toUpperCase());
            e.setNomMere(trim(p.nomMere()) == null ? null : p.nomMere().trim().toUpperCase());
            e.setTypePiece(p.typePiece() == null || p.typePiece().isBlank() ? "CNI" : p.typePiece().trim());
            e.setNumeroPiece(trim(p.numeroPiece()));
            e.setLieuDelivrancePiece(trim(p.lieuDelivrancePiece()));
            t.getProprietaires().add(e);
        }
        t.getBornes().clear();
        ordre = 1;
        for (BorneDto b : r.bornes()) {
            TitreBorne e = new TitreBorne();
            e.setTitre(t);
            e.setOrdre(ordre++);
            e.setNumero(trim(b.numero()));
            e.setCoordX(b.x());
            e.setCoordY(b.y());
            e.setTypeBorne(b.typeBorne() == null || b.typeBorne().isBlank() ? "BORNE" : b.typeBorne());
            e.setLongueurDeclaree(b.longueurDeclaree());
            e.setAngleDeclareGrades(b.angleDeclareGrades());
            e.setVoisin(trim(b.voisin()));
            t.getBornes().add(e);
        }
        t.getConstructions().clear();
        ordre = 1;
        if (r.constructions() != null) {
            for (ConstructionDto c : r.constructions()) {
                TitreConstruction e = new TitreConstruction();
                e.setTitre(t);
                e.setOrdre(ordre++);
                e.setLibelle(trim(c.libelle()));
                e.setRemplissage(c.remplissage() == null ? Remplissage.HACHURE : c.remplissage());
                e.setCoordonnees(versJson(c.points()));
                t.getConstructions().add(e);
            }
        }
    }

    public TitreResponse toResponse(TitreFoncier t, TitreResponse.Actions actions) {
        return new TitreResponse(t.getId(), t.getNumeroDossier(), t.getTypeTitre().name(), t.getModele(),
                t.getStatut().name(), t.getStatut().getLibelle(),
                t.getNature().name(), t.getNature().getLibelle(), t.getRemplaceNumero(), t.getRemplaceVolume(),
                t.getRemplaceFolio(), t.getRemplaceDate(),
                t.getRemplaceEtat() == null ? null : t.getRemplaceEtat().name(),
                t.getRemplaceEtat() == null ? null : t.getRemplaceEtat().getLibelle(),
                t.getCommune().getId(), t.getCommune().getNom(), t.getCommune().getProvince().getNom(), t.getZone(),
                t.getLocalite(), t.getVolume(), t.getFolio(), t.getNumeroCadastral(),
                t.getTypeActe(), t.getActeDate(), t.getActeAutorite(), t.getAncienTitreVolume(), t.getAncienTitreFolio(),
                t.getNotaireLieu(), t.getDateReception(), t.getOrdreGeneral(), t.getOrdreSpecial(), t.getTexteActeLibre(),
                t.getUsageParcelle(), t.getContiguNord(), t.getContiguEst(), t.getContiguSud(), t.getContiguOuest(),
                t.getTexteContiguite(), t.getDescriptionConstructions(),
                t.getNumeroPv(), t.getDatePv(), t.getGeometre(), t.getSuperficieCalculeeM2(), t.getSuperficieOfficielleM2(),
                t.getSuperficieRetenueM2(), Lettres.superficieEnLettres(t.getSuperficieRetenueM2()),
                Lettres.superficieEnChiffres(t.getSuperficieRetenueM2()), t.getEchelleCroquis(),
                t.isAfficherLongueurs(), t.isAfficherNumerosBornes(),
                t.getCroquisImage() != null, t.getCroquisImageNom(),
                t.getLieuDelivrance(), t.getDateDelivrance(), Lettres.date(t.getDateDelivrance()), t.getConservateurNom(),
                t.isInclureAnnotation(), t.getQuittanceNumero(), t.getQuittanceDate(), t.getAnnotationsSupplementaires(),
                t.getObservations(), t.getMotifRejet(),
                t.getSoumisPar(), t.getSoumisLe(), t.getVerifiePar(), t.getVerifieLe(), t.getValidePar(), t.getValideLe(),
                t.isImprime(), t.getNombreImpressions(), t.getDerniereImpressionLe(),
                t.getVersion(), t.getCreeLe(), t.getCreePar(), t.getModifieLe(), t.getModifiePar(),
                t.getProprietaires().stream().map(p -> new ProprietaireDto(p.getId(), p.getCivilite(), p.getNom(), p.getPrenom(),
                        p.getNomPere(), p.getNomMere(), p.getTypePiece(), p.getNumeroPiece(), p.getLieuDelivrancePiece())).toList(),
                t.getBornes().stream().map(b -> new BorneDto(b.getId(), b.getNumero(), b.getCoordX(), b.getCoordY(),
                        b.getTypeBorne(), b.getLongueurDeclaree(), b.getAngleDeclareGrades(), b.getVoisin())).toList(),
                t.getConstructions().stream().map(c -> new ConstructionDto(c.getId(), c.getLibelle(), c.getRemplissage(),
                        points(c.getCoordonnees()))).toList(),
                actions);
    }

    public TitreListItem toListItem(TitreFoncier t) {
        return new TitreListItem(t.getId(), t.getNumeroDossier(), t.getProprietairePrincipal(), t.getCommune().getNom(),
                t.getLocalite(), t.getVolume(), t.getFolio(), t.getNumeroCadastral(), t.getNumeroPv(), t.getStatut().name(),
                t.getStatut().getLibelle(), t.getSuperficieRetenueM2(), t.getCreePar(), t.getCreeLe(), t.isImprime(),
                t.getNombreImpressions(), t.getNature().name(), t.getNature().getLibelle(),
                t.getOrdreGeneral(), t.getOrdreSpecial());
    }

    /** Instantané lisible pour l'audit et la corbeille. */
    public Map<String, Object> instantane(TitreFoncier t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("numeroDossier", t.getNumeroDossier());
        m.put("statut", t.getStatut().name());
        m.put("nature", t.getNature().name());
        m.put("remplaceNumero", t.getRemplaceNumero());
        m.put("remplaceVolume", t.getRemplaceVolume());
        m.put("remplaceFolio", t.getRemplaceFolio());
        m.put("remplaceDate", t.getRemplaceDate());
        m.put("remplaceEtat", t.getRemplaceEtat() == null ? null : t.getRemplaceEtat().name());
        m.put("commune", t.getCommune().getNom());
        m.put("localite", t.getLocalite());
        m.put("volume", t.getVolume());
        m.put("folio", t.getFolio());
        m.put("numeroCadastral", t.getNumeroCadastral());
        m.put("typeActe", t.getTypeActe());
        m.put("acteDate", t.getActeDate());
        m.put("acteAutorite", t.getActeAutorite());
        m.put("ordreGeneral", t.getOrdreGeneral());
        m.put("ordreSpecial", t.getOrdreSpecial());
        m.put("usage", t.getUsageParcelle());
        m.put("contiguites", List.of(nz(t.getContiguNord()), nz(t.getContiguEst()), nz(t.getContiguSud()), nz(t.getContiguOuest())));
        m.put("constructions", t.getDescriptionConstructions());
        m.put("numeroPv", t.getNumeroPv());
        m.put("datePv", t.getDatePv());
        m.put("superficieM2", t.getSuperficieRetenueM2());
        m.put("lieuDelivrance", t.getLieuDelivrance());
        m.put("dateDelivrance", t.getDateDelivrance());
        m.put("quittance", nz(t.getQuittanceNumero()));
        m.put("proprietaires", t.getProprietaires().stream().map(p -> p.getCivilite() + " " + p.getNom() + " "
                + nz(p.getPrenom()) + " / " + nz(p.getTypePiece()) + " " + nz(p.getNumeroPiece())).toList());
        m.put("bornes", t.getBornes().stream().map(b -> b.getNumero() + " (" + b.getCoordX() + " ; " + b.getCoordY() + ") "
                + nz(b.getVoisin())).toList());
        return m;
    }

    public List<List<Double>> points(String json) {
        try {
            return json == null ? List.of() : JSON.readValue(json, new TypeReference<List<List<Double>>>() { });
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private String versJson(Object o) {
        try {
            return JSON.writeValueAsString(o);
        } catch (Exception e) {
            throw new IllegalArgumentException("Coordonnées de construction invalides");
        }
    }

    private static String trim(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
