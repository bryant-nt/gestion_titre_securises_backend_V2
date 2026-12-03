package bi.gov.titres.service;

import bi.gov.titres.dto.response.TextesApercuResponse;
import bi.gov.titres.entity.Proprietaire;
import bi.gov.titres.entity.TitreFoncier;
import bi.gov.titres.entity.enums.Civilite;
import bi.gov.titres.entity.enums.NatureTitre;
import bi.gov.titres.entity.enums.TypeTitre;
import bi.gov.titres.pdf.TitreDocument;
import bi.gov.titres.util.Gabarit;
import bi.gov.titres.util.Lettres;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Construit les textes du titre à partir des modèles (textes fixes modifiables)
 * et des données indexées. Toutes les dates et superficies sont écrites en lettres automatiquement.
 */
@Service
@RequiredArgsConstructor
public class TexteTitreService {

    private final ModeleTexteService modeleService;
    private final ParametreService parametreService;
    private final CroquisImageStockage croquisImageStockage;

    /** Liste des variables utilisables dans les modèles (affichée dans l'éditeur). */
    public static final Map<String, String> VARIABLES = new LinkedHashMap<>();

    static {
        VARIABLES.put("proprietaires", "Tous les propriétaires (lignes formatées)");
        VARIABLES.put("civilite", "Monsieur / Madame / Mademoiselle");
        VARIABLES.put("nom", "Nom du propriétaire (majuscules)");
        VARIABLES.put("prenom", "Prénom du propriétaire");
        VARIABLES.put("filiation_complete", "« fils de X et de Y » / « fille de X et de Y »");
        VARIABLES.put("piece_complete", "« CNI n° … délivrée à … »");
        VARIABLES.put("acte_date", "Date de l'acte, en lettres");
        VARIABLES.put("acte_autorite", "Autorité ayant délivré l'acte");
        VARIABLES.put("ancien_volume", "Volume de l'ancien titre");
        VARIABLES.put("ancien_folio", "Folio de l'ancien titre");
        VARIABLES.put("notaire_lieu", "Lieu du notaire");
        VARIABLES.put("date_reception", "Date de réception au Registre-Journal, en lettres");
        VARIABLES.put("ordre_general", "N° d'ordre général");
        VARIABLES.put("ordre_special", "N° d'ordre spécial");
        VARIABLES.put("texte_acte_libre", "Texte libre de l'acte");
        VARIABLES.put("usage", "Usage de la parcelle");
        VARIABLES.put("localite", "Localité / lieu-dit");
        VARIABLES.put("commune", "Commune");
        VARIABLES.put("contiguite", "Phrase des contiguïtés (générée)");
        VARIABLES.put("constructions", "Description des constructions");
        VARIABLES.put("numero_cadastral", "Numéro cadastral");
        VARIABLES.put("numero_pv", "Numéro du PV de bornage");
        VARIABLES.put("date_pv", "Date du PV, en lettres");
        VARIABLES.put("superficie_lettres", "Superficie en lettres");
        VARIABLES.put("superficie_chiffres", "Superficie en chiffres (03a 69ca)");
        VARIABLES.put("echelle", "Dénominateur de l'échelle du croquis (500)");
        VARIABLES.put("lieu_delivrance", "Lieu de délivrance");
        VARIABLES.put("date_delivrance", "Date de délivrance, en lettres");
        VARIABLES.put("conservateur", "Nom du Conservateur");
        VARIABLES.put("ordonnance_numero", "N° de l'Ordonnance (paramètre)");
        VARIABLES.put("ordonnance_date", "Date de l'Ordonnance, en lettres (paramètre)");
        VARIABLES.put("loi_article", "Article de la loi des finances (paramètre)");
        VARIABLES.put("loi_exercice", "Exercice de la loi des finances (paramètre)");
        VARIABLES.put("quittance_numero", "N° de la quittance");
        VARIABLES.put("quittance_date", "Date de la quittance, en lettres");
    }

    public Map<String, String> variables(TitreFoncier t) {
        Map<String, String> v = new HashMap<>();
        v.put("proprietaires", proprietaires(t));
        if (!t.getProprietaires().isEmpty()) {
            Proprietaire p = t.getProprietaires().get(0);
            v.putAll(variablesProprietaire(p));
        }
        v.put("acte_date", Lettres.date(t.getActeDate()));
        v.put("acte_autorite", t.getActeAutorite());
        v.put("ancien_volume", t.getAncienTitreVolume());
        v.put("ancien_folio", t.getAncienTitreFolio());
        v.put("notaire_lieu", t.getNotaireLieu());
        v.put("date_reception", Lettres.date(t.getDateReception()));
        v.put("ordre_general", t.getOrdreGeneral());
        v.put("ordre_special", t.getOrdreSpecial());
        v.put("texte_acte_libre", t.getTexteActeLibre());
        v.put("usage", t.getUsageParcelle());
        v.put("localite", t.getLocalite());
        v.put("commune", t.getCommune() == null ? null : t.getCommune().getNom());
        v.put("contiguite", contiguite(t));
        v.put("constructions", t.getDescriptionConstructions() == null || t.getDescriptionConstructions().isBlank()
                ? "Aucune construction n'y était érigée" : t.getDescriptionConstructions().replaceAll("[.\\s]+$", ""));
        v.put("numero_cadastral", t.getNumeroCadastral());
        v.put("numero_pv", t.getNumeroPv());
        v.put("date_pv", Lettres.date(t.getDatePv()));
        v.put("superficie_lettres", Lettres.superficieEnLettres(t.getSuperficieRetenueM2()));
        v.put("superficie_chiffres", Lettres.superficieEnChiffres(t.getSuperficieRetenueM2()));
        v.put("lieu_delivrance", t.getLieuDelivrance());
        v.put("date_delivrance", Lettres.date(t.getDateDelivrance()));
        v.put("conservateur", t.getConservateurNom());
        v.put("ordonnance_numero", parametreService.get("ORDONNANCE_NUMERO", ""));
        v.put("ordonnance_date", dateParametre(parametreService.get("ORDONNANCE_DATE", "")));
        v.put("loi_article", parametreService.get("LOI_FINANCES_ARTICLE", "133"));
        v.put("loi_exercice", parametreService.get("LOI_FINANCES_EXERCICE", ""));
        v.put("quittance_numero", t.getQuittanceNumero());
        v.put("quittance_date", Lettres.date(t.getQuittanceDate()));
        // Remplacement d'un titre existant
        v.put("remplace_numero", t.getRemplaceNumero() == null || t.getRemplaceNumero().isBlank() ? "" : " n° " + t.getRemplaceNumero());
        v.put("remplace_volume", t.getRemplaceVolume());
        v.put("remplace_folio", t.getRemplaceFolio());
        v.put("remplace_date", t.getRemplaceDate() == null ? "" : ", délivré le " + Lettres.date(t.getRemplaceDate()));
        v.put("remplace_etat", t.getRemplaceEtat() == null ? "" : t.getRemplaceEtat().getMention());
        return v;
    }

    private Map<String, String> variablesProprietaire(Proprietaire p) {
        Map<String, String> v = new HashMap<>();
        v.put("civilite", p.getCivilite().getLibelle());
        v.put("nom", p.getNom());
        v.put("prenom", p.getPrenom() == null ? "" : p.getPrenom());
        String filiation = "";
        if (p.getCivilite() != Civilite.PERSONNE_MORALE && (notBlank(p.getNomPere()) || notBlank(p.getNomMere()))) {
            filiation = p.getCivilite().getFiliation() + " de " + (notBlank(p.getNomPere()) ? p.getNomPere() : "père inconnu")
                    + (notBlank(p.getNomMere()) ? " et de " + p.getNomMere() : "");
        }
        v.put("filiation_complete", filiation);
        String piece = "";
        if (notBlank(p.getNumeroPiece())) {
            piece = (notBlank(p.getTypePiece()) ? p.getTypePiece() : "CNI") + " n° " + p.getNumeroPiece()
                    + (notBlank(p.getLieuDelivrancePiece()) ? " délivrée à " + p.getLieuDelivrancePiece() : "");
        }
        v.put("piece_complete", piece);
        return v;
    }

    private String proprietaires(TitreFoncier t) {
        String modeleLigne = modeleService.contenu("RECTO_PROPRIETAIRE_LIGNE");
        List<String> lignes = new ArrayList<>();
        for (Proprietaire p : t.getProprietaires()) {
            Map<String, String> vp = variablesProprietaire(p);
            // les segments facultatifs vides ne doivent pas produire « ........ »
            vp.replaceAll((k, val) -> val == null ? "" : val);
            String ligne = modeleLigne;
            for (Map.Entry<String, String> e : vp.entrySet()) ligne = ligne.replace("{" + e.getKey() + "}", e.getValue());
            lignes.add(Gabarit.remplir(ligne, Map.of()));
        }
        if (lignes.size() <= 1) return lignes.isEmpty() ? "" : lignes.get(0);
        return String.join(", ", lignes.subList(0, lignes.size() - 1)) + " et " + lignes.get(lignes.size() - 1);
    }

    /** « contiguë au Nord et à l'Ouest à X, à l'Est à Y » (texte libre prioritaire). */
    public String contiguite(TitreFoncier t) {
        if (notBlank(t.getTexteContiguite())) return t.getTexteContiguite().replaceAll("[.\\s]+$", "");
        Map<String, List<String>> groupes = new LinkedHashMap<>();
        ajouter(groupes, t.getContiguNord(), "au Nord");
        ajouter(groupes, t.getContiguEst(), "à l'Est");
        ajouter(groupes, t.getContiguSud(), "au Sud");
        ajouter(groupes, t.getContiguOuest(), "à l'Ouest");
        if (groupes.isEmpty()) return "";
        List<String> morceaux = new ArrayList<>();
        groupes.forEach((voisin, dirs) -> morceaux.add(joindre(dirs) + " " + voisin));
        return "contiguë " + String.join(", ", morceaux);
    }

    private static void ajouter(Map<String, List<String>> g, String voisin, String direction) {
        if (!notBlank(voisin)) return;
        String v = voisin.trim();
        String cle = v.toLowerCase().startsWith("à ") || v.toLowerCase().startsWith("a ") ? v : "à " + v;
        g.computeIfAbsent(cle, k -> new ArrayList<>()).add(direction);
    }

    private static String joindre(List<String> l) {
        if (l.size() == 1) return l.get(0);
        return String.join(", ", l.subList(0, l.size() - 1)) + " et " + l.get(l.size() - 1);
    }

    /** Mention imprimée quand le titre sécurisé remplace un titre existant (modifiable : modèle RECTO_REMPLACEMENT). */
    public static final String MODELE_REMPLACEMENT = "Le présent titre foncier sécurisé remplace le titre foncier{remplace_numero} "
            + "inscrit au Vol. {remplace_volume} folio {remplace_folio}{remplace_date}, {remplace_etat}, lequel est annulé.";

    public List<String> paragraphesRecto(TitreFoncier t, Map<String, String> v) {
        List<String> p = new ArrayList<>();
        p.add(Gabarit.remplir(modeleService.contenu("RECTO_PROPRIETAIRE"), v));
        p.add(Gabarit.remplir(modeleService.contenu(t.getTypeActe()), v));
        p.add(Gabarit.remplir(modeleService.contenu("RECTO_IMMEUBLE"), v).replace(", .", ".").replace(",.", "."));
        if (notBlank(t.getNumeroCadastral())) p.add(Gabarit.remplir(modeleService.contenu("RECTO_CADASTRE"), v));
        p.add(Gabarit.remplir(modeleService.contenu("RECTO_PV"), v));
        if (t.getNature() == NatureTitre.REMPLACEMENT) {
            p.add(Gabarit.remplir(modeleService.contenuOu("RECTO_REMPLACEMENT", MODELE_REMPLACEMENT), v));
        }
        return p;
    }

    public TextesApercuResponse apercu(TitreFoncier t) {
        Map<String, String> v = variables(t);
        return new TextesApercuResponse(paragraphesRecto(t, v), mentionCroquis(t, v),
                t.isInclureAnnotation() ? Gabarit.remplir(modeleService.contenu("VERSO_ANNOTATION"), v) : null,
                "Délivré à " + t.getLieuDelivrance().toUpperCase() + ", le " + Lettres.jourMois(t.getDateDelivrance()).toUpperCase(),
                "Deux mille " + Lettres.anneeApresDeuxMille(t.getDateDelivrance()));
    }

    /** Assemble le document complet prêt pour le générateur PDF (A4, sans élément de sécurité imprimé). */
    public TitreDocument document(TitreFoncier t, boolean apercu, String numeroSerie, String codeVerification, TypeTitre exemplaire) {
        Map<String, String> v = variables(t);
        List<String> supplementaires = new ArrayList<>();
        if (notBlank(t.getAnnotationsSupplementaires())) {
            for (String bloc : t.getAnnotationsSupplementaires().split("\\n\\s*\\n")) supplementaires.add(bloc.trim());
        }
        List<TitreDocument.Borne> bornes = t.getBornes().stream().map(b -> new TitreDocument.Borne(b.getNumero(),
                String.format(Locale.US, "%.2f", b.getCoordX()), String.format(Locale.US, "%.2f", b.getCoordY()))).toList();
        String superficie = Lettres.superficieEnChiffres(t.getSuperficieRetenueM2());
        String pv = "N° " + t.getNumeroPv() + (t.getDatePv() == null ? "" : " du " + t.getDatePv().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        return new TitreDocument(apercu,
                parametreService.get("REPUBLIQUE", "République du Burundi"),
                parametreService.get("MINISTERE_TUTELLE", ""),
                parametreService.get("NOM_INSTITUTION", ""),
                exemplaire.getMention(), exemplaire.getDestination(),
                !"NON".equalsIgnoreCase(parametreService.get("IMPRESSION_LOGOS", "OUI")),
                t.getNumeroDossier(), t.getVolume(), t.getFolio(), t.getCommune().getNom(),
                t.getCommune().getProvince() == null ? "" : t.getCommune().getProvince().getNom(),
                t.getLocalite(), t.getNumeroCadastral(), titulaires(t), t.getUsageParcelle(), superficie, pv,
                paragraphesRecto(t, v), mentionCroquis(t, v), croquisImageStockage.lire(t.getCroquisImage()), t.getEchelleCroquis(), bornes,
                Gabarit.remplir(modeleService.contenu("RECTO_CHARGES"), v),
                "Fait à " + t.getLieuDelivrance().toUpperCase() + ",|le " + Lettres.date(t.getDateDelivrance()),
                "Le Conservateur des Titres Fonciers", t.getConservateurNom(),
                Gabarit.remplir(modeleService.contenu("VERSO_TITRE"), v),
                t.isInclureAnnotation() ? Gabarit.remplir(modeleService.contenu("VERSO_ANNOTATION"), v) : null,
                supplementaires, numeroSerie, codeVerification, parametreService.get("URL_VERIFICATION", null),
                parametreService.getDouble("PAPIER_LARGEUR_MM", 210), parametreService.getDouble("PAPIER_HAUTEUR_MM", 297),
                parametreService.getDouble("IMPRESSION_DECALAGE_X_MM", 0), parametreService.getDouble("IMPRESSION_DECALAGE_Y_MM", 0));
    }

    /**
     * Mention du croquis. Le croquis étant une image fournie par l'utilisateur, l'échelle n'est citée
     * que si elle a été renseignée ; sinon le passage « fait à l'échelle de 1/{echelle} » est retiré.
     */
    private String mentionCroquis(TitreFoncier t, Map<String, String> v) {
        String modele = modeleService.contenu("RECTO_CROQUIS");
        Map<String, String> v2 = new HashMap<>(v);
        if (t.getEchelleCroquis() != null) {
            v2.put("echelle", String.valueOf(t.getEchelleCroquis()));
        } else {
            modele = modele.replaceAll(",?\\s*(fait|faite|dressé|dressée)?\\s*à l['’]échelle de 1/\\{echelle}", "");
            v2.put("echelle", "........");
        }
        return Gabarit.remplir(modele, v2);
    }

    private static String titulaires(TitreFoncier t) {
        List<String> noms = t.getProprietaires().stream()
                .map(p -> (p.getNom() + " " + (p.getPrenom() == null ? "" : p.getPrenom())).trim()).toList();
        return noms.isEmpty() ? "" : noms.size() == 1 ? noms.get(0) : noms.get(0) + " et " + (noms.size() - 1) + " autre(s)";
    }

    private static String dateParametre(String iso) {
        try {
            return Lettres.date(LocalDate.parse(iso.trim()));
        } catch (Exception e) {
            return iso;
        }
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
