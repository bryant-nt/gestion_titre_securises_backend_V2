package bi.gov.titres.entity;

import bi.gov.titres.common.entity.SoftDeleteEntity;
import bi.gov.titres.entity.enums.StatutArchive;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Dossier d'archive d'un titre foncier : son intitulé « NOM Prénom / n° cadastral » le distingue même
 * quand deux propriétaires ont des noms proches. Il regroupe les pièces archivées et son emplacement physique.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "archive_dossier")
public class ArchiveDossier extends SoftDeleteEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "dossier_id")
    private Long id;

    /** Cote d'archive, ex. ARC-2026-000015 */
    @Column(nullable = false, unique = true, length = 30)
    private String cote;

    /** Un seul dossier d'archive par titre (contrainte UNIQUE en base). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "titre_id")
    private TitreFoncier titre;

    /** « NDAYISENGA Jean / 4564/N » */
    @Column(nullable = false, length = 255)
    private String intitule;

    @Column(length = 255)
    private String proprietaire;

    @Column(name = "numero_cadastral", length = 50)
    private String numeroCadastral;

    @Column(name = "commune_nom", length = 100)
    private String communeNom;

    @Column(length = 150)
    private String localite;

    @Column(length = 30)
    private String volume;

    @Column(length = 20)
    private String folio;

    @Column(name = "numero_dossier_titre", length = 30)
    private String numeroDossierTitre;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "classeur_id")
    private ArchiveClasseur classeur;

    /** Ancienne position manuelle (les dossiers sont désormais rangés par folio dans le classeur). */
    private Integer position;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutArchive statut = StatutArchive.NON_CLASSE;

    // Sortie en cours
    @Column(length = 150)
    private String emprunteur;

    @Column(name = "service_emprunteur", length = 150)
    private String serviceEmprunteur;

    @Column(name = "motif_sortie", length = 500)
    private String motifSortie;

    @Column(name = "date_sortie")
    private LocalDateTime dateSortie;

    @Column(name = "retour_prevu")
    private LocalDate retourPrevu;

    @Column(length = 1000)
    private String observations;

    /** Texte normalisé (minuscules, sans accents) de tous les éléments cherchables. */
    @Column(name = "texte_recherche", length = 2000)
    private String texteRecherche;
}
