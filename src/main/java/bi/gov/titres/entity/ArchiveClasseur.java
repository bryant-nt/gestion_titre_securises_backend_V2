package bi.gov.titres.entity;

import bi.gov.titres.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Classeur posé sur un niveau d'une étagère. Les dossiers y sont rangés par folio,
 * les fiches de propriété / facturier et les duplicatas par ordre alphabétique, les fiches parcellaires par division.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "archive_classeur")
public class ArchiveClasseur extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "classeur_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "etagere_id")
    private ArchiveEtagere etagere;

    @Column(nullable = false, unique = true, length = 60)
    private String code;

    /** Niveau (tablette) de l'étagère, 1 = en haut. */
    @Column(nullable = false)
    private int niveau = 1;

    /** Ordre du classeur sur le niveau, de gauche à droite. */
    @Column(nullable = false)
    private int rang = 1;

    /** Nombre maximum de dossiers / fiches. */
    @Column(nullable = false)
    private int capacite = 50;

    /** Repère écrit sur le dos : « Folios 1 à 50 », « A – C »... */
    @Column(length = 120)
    private String libelle;

    /** Classeur réservé à une division (fiches parcellaires), facultatif. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "division_id")
    private ArchiveDivision division;

    @Column(nullable = false)
    private boolean actif = true;
}
