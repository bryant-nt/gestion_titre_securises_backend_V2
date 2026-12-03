package bi.gov.titres.entity;

import bi.gov.titres.common.entity.SoftDeleteEntity;
import bi.gov.titres.entity.enums.StatutTitre;
import bi.gov.titres.entity.enums.TypeTitre;
import bi.gov.titres.entity.enums.NatureTitre;
import bi.gov.titres.entity.enums.EtatTitreRemplace;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "titre_foncier")
public class TitreFoncier extends SoftDeleteEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "titre_id")
    private Long id;

    @Column(name = "numero_dossier", nullable = false, unique = true, length = 30)
    private String numeroDossier;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_titre", nullable = false, length = 20)
    private TypeTitre typeTitre = TypeTitre.DUPLICATA;

    @Column(nullable = false, length = 10)
    private String modele = "B";

    // ---- Nature du dossier : remplacement d'un titre existant ou première délivrance
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NatureTitre nature = NatureTitre.PREMIERE_DELIVRANCE;

    /** Ancien titre (non sécurisé) remplacé — renseigné seulement pour un REMPLACEMENT. */
    @Column(name = "remplace_numero", length = 40)
    private String remplaceNumero;

    @Column(name = "remplace_volume", length = 30)
    private String remplaceVolume;

    @Column(name = "remplace_folio", length = 20)
    private String remplaceFolio;

    @Column(name = "remplace_date")
    private java.time.LocalDate remplaceDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "remplace_etat", length = 20)
    private EtatTitreRemplace remplaceEtat;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutTitre statut = StatutTitre.BROUILLON;

    // ---- Localisation / Livre foncier
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "commune_id")
    private Commune commune;

    @Column(length = 100)
    private String zone;

    @Column(nullable = false, length = 150)
    private String localite;

    @Column(nullable = false, length = 30)
    private String volume;

    @Column(nullable = false, length = 20)
    private String folio;

    @Column(name = "numero_cadastral", length = 40)
    private String numeroCadastral;

    // ---- Acte d'origine
    @Column(name = "type_acte", nullable = false, length = 60)
    private String typeActe;

    @Column(name = "acte_date")
    private LocalDate acteDate;

    @Column(name = "acte_autorite", length = 400)
    private String acteAutorite;

    @Column(name = "ancien_titre_volume", length = 30)
    private String ancienTitreVolume;

    @Column(name = "ancien_titre_folio", length = 20)
    private String ancienTitreFolio;

    @Column(name = "notaire_lieu", length = 100)
    private String notaireLieu;

    @Column(name = "date_reception")
    private LocalDate dateReception;

    @Column(name = "ordre_general", length = 40)
    private String ordreGeneral;

    @Column(name = "ordre_special", length = 40)
    private String ordreSpecial;

    @Column(name = "texte_acte_libre", columnDefinition = "TEXT")
    private String texteActeLibre;

    // ---- Description de l'immeuble
    @Column(name = "usage_parcelle", nullable = false, length = 100)
    private String usageParcelle = "résidentiel";

    @Column(name = "contigu_nord", length = 200)
    private String contiguNord;

    @Column(name = "contigu_est", length = 200)
    private String contiguEst;

    @Column(name = "contigu_sud", length = 200)
    private String contiguSud;

    @Column(name = "contigu_ouest", length = 200)
    private String contiguOuest;

    @Column(name = "texte_contiguite", length = 1000)
    private String texteContiguite;

    @Column(name = "description_constructions", length = 1000)
    private String descriptionConstructions;

    // ---- Procès-verbal
    @Column(name = "numero_pv", nullable = false, length = 40)
    private String numeroPv;

    @Column(name = "date_pv", nullable = false)
    private LocalDate datePv;

    @Column(length = 150)
    private String geometre;

    @Column(name = "superficie_calculee_m2", precision = 14, scale = 2)
    private BigDecimal superficieCalculeeM2;

    @Column(name = "superficie_officielle_m2", precision = 14, scale = 2)
    private BigDecimal superficieOfficielleM2;

    @Column(name = "echelle_croquis")
    private Integer echelleCroquis;

    @Column(name = "afficher_longueurs", nullable = false)
    private boolean afficherLongueurs = false;

    @Column(name = "afficher_numeros_bornes", nullable = false)
    private boolean afficherNumerosBornes = true;

    /** Image du croquis choisie par l'utilisateur (PNG stocké dans le dossier de stockage). */
    @Column(name = "croquis_image", length = 255)
    private String croquisImage;

    @Column(name = "croquis_image_nom", length = 255)
    private String croquisImageNom;

    // ---- Délivrance
    @Column(name = "lieu_delivrance", nullable = false, length = 100)
    private String lieuDelivrance;

    @Column(name = "date_delivrance", nullable = false)
    private LocalDate dateDelivrance;

    @Column(name = "conservateur_nom", nullable = false, length = 150)
    private String conservateurNom;

    // ---- Verso
    @Column(name = "inclure_annotation", nullable = false)
    private boolean inclureAnnotation = true;

    @Column(name = "quittance_numero", length = 60)
    private String quittanceNumero;

    @Column(name = "quittance_date")
    private LocalDate quittanceDate;

    @Column(name = "annotations_supplementaires", columnDefinition = "TEXT")
    private String annotationsSupplementaires;

    // ---- Workflow
    @Column(columnDefinition = "TEXT")
    private String observations;

    @Column(name = "motif_rejet", length = 1000)
    private String motifRejet;

    @Column(name = "soumis_par", length = 60)
    private String soumisPar;

    @Column(name = "soumis_le")
    private LocalDateTime soumisLe;

    @Column(name = "verifie_par", length = 60)
    private String verifiePar;

    @Column(name = "verifie_le")
    private LocalDateTime verifieLe;

    @Column(name = "valide_par", length = 60)
    private String validePar;

    @Column(name = "valide_le")
    private LocalDateTime valideLe;

    @Column(nullable = false)
    private boolean imprime = false;

    @Column(name = "nombre_impressions", nullable = false)
    private int nombreImpressions = 0;

    @Column(name = "derniere_impression_le")
    private LocalDateTime derniereImpressionLe;

    @Version
    private Long version;

    // ---- Collections
    @OneToMany(mappedBy = "titre", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordre ASC")
    private List<Proprietaire> proprietaires = new ArrayList<>();

    @OneToMany(mappedBy = "titre", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordre ASC")
    private List<TitreBorne> bornes = new ArrayList<>();

    @OneToMany(mappedBy = "titre", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordre ASC")
    private List<TitreConstruction> constructions = new ArrayList<>();

    public BigDecimal getSuperficieRetenueM2() {
        return superficieOfficielleM2 != null ? superficieOfficielleM2 : superficieCalculeeM2;
    }

    public String getProprietairePrincipal() {
        if (proprietaires.isEmpty()) return "";
        Proprietaire p = proprietaires.get(0);
        return (p.getNom() + " " + (p.getPrenom() == null ? "" : p.getPrenom())).trim();
    }
}
