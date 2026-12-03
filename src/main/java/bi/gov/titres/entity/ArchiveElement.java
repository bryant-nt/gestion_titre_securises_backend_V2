package bi.gov.titres.entity;

import bi.gov.titres.common.entity.BaseEntity;
import bi.gov.titres.entity.enums.StatutArchive;
import bi.gov.titres.entity.enums.TypeElementArchive;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Duplicata ou fiche (parcellaire, propriété, facturier) d'un dossier, rangé physiquement à part
 * dans le classeur choisi par l'archiviste. Il reste rattaché au dossier : la recherche par nom,
 * n° cadastral ou n° de dossier le retrouve.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "archive_element")   // unicité (dossier_id, type) assurée par la base
public class ArchiveElement extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "element_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dossier_id")
    private ArchiveDossier dossier;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TypeElementArchive type;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "classeur_id")
    private ArchiveClasseur classeur;

    /** Division (fiches parcellaires). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "division_id")
    private ArchiveDivision division;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutArchive statut = StatutArchive.NON_CLASSE;

    /** Clé d'ordre dans le classeur : nom normalisé, ou division + n° cadastral. */
    @Column(name = "cle_tri", length = 255)
    private String cleTri;

    @Column(name = "classe_le")
    private LocalDateTime classeLe;

    @Column(name = "classe_par", length = 60)
    private String classePar;

    @Column(length = 500)
    private String observations;
}
