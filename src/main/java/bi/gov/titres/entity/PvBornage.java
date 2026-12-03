package bi.gov.titres.entity;

import bi.gov.titres.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Procès-verbal d'arpentage et de bornage, classé par commune et par division / code / centre. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "pv_bornage")
public class PvBornage extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "pv_id")
    private Long id;

    @Column(name = "numero_pv", nullable = false, length = 30)
    private String numeroPv;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "commune_id")
    private Commune commune;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "secteur_id")
    private PvSecteur secteur;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "zone_id")
    private Zone zone;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "localite_id")
    private PvLocalite localite;

    // ---- Recto
    private LocalDate dateBornage;
    @Column(length = 150) private String geometreNom;
    @Column(length = 60) private String geometreCadastre;
    @Column(length = 255) private String demandeur;
    @Column(length = 255) private String situationParcelle;
    @Column(columnDefinition = "TEXT") private String contiguites;
    @Column(length = 40) private String numeroCadastral;
    @Column(length = 30) private String volume;
    @Column(length = 20) private String folio;
    @Column(length = 40) private String morcellementNumero;
    @Column(length = 30) private String morcellementVolume;
    @Column(length = 20) private String morcellementFolio;
    @Column(columnDefinition = "TEXT") private String constructions;
    @Column(length = 255) private String instruments;

    // ---- Renseignements du conservateur et du cadastre
    @Column(length = 30) private String certificatVolume;
    @Column(length = 20) private String certificatFolio;
    @Column(length = 150) private String chefServiceNom;
    private LocalDate chefServiceDate;
    @Column(length = 40) private String cadastreNumero;
    private LocalDate cadastreDate;
    @Column(length = 150) private String directeurNom;

    // ---- Verso : superficie, observations, croquis
    @Column(name = "angle_unite", nullable = false, length = 10) private String angleUnite = "GRADES";
    @Column(length = 255) private String descriptionCotes;
    @Column(length = 255) private String tenantsAboutissants;
    private Integer superficieHa;
    @Column(name = "superficie_a") private Integer superficieA;
    private Integer superficieCa;
    @Column(length = 10) private String superficiePct;
    @Column(length = 255) private String superficieLettres;
    @Column(columnDefinition = "TEXT") private String observationsBornage;
    @Column(columnDefinition = "TEXT") private String observationsAutres;
    @Column(length = 100) private String bornesPlacees;
    @Column(length = 100) private String bornesExistantes;
    @Column(length = 100) private String impossibiliteSommet;
    @Column(length = 255) private String impossibiliteCause;
    @Column(length = 100) private String reperageSommet;
    @Column(length = 150) private String dresseLieu;
    private LocalDate dresseDate;
    @Column(length = 150) private String proprietaireSignataire;
    private Integer echelleCroquis;
    @Column(columnDefinition = "TEXT") private String observations;

    // ---- Fichiers (liens seulement)
    @Column(length = 255) private String croquisImage;
    @Column(length = 255) private String croquisImageNom;
    @Column(length = 500) private String documentLien;
    @Column(length = 255) private String documentNom;
    @Column(length = 100) private String documentType;
    private Long documentTaille;
    @Column(name = "document_sha256", length = 64) private String documentSha256;
    private LocalDateTime documentLe;
    @Column(length = 60) private String documentPar;

    @Column(nullable = false)
    private boolean supprime = false;

    @Column(length = 1000)
    private String motifSuppression;

    @OneToMany(mappedBy = "pv", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordre ASC")
    private List<PvSommet> sommets = new ArrayList<>();
}
