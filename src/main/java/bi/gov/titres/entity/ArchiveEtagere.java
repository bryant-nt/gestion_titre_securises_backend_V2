package bi.gov.titres.entity;

import bi.gov.titres.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Étagère d'un magasin, découpée en niveaux (tablettes) numérotés de haut en bas ; elle porte des classeurs. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "archive_etagere")   // unicité (magasin_id, code) assurée par la base
public class ArchiveEtagere extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "etagere_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "magasin_id")
    private ArchiveMagasin magasin;

    @Column(nullable = false, length = 20)
    private String code;

    @Column(length = 120)
    private String libelle;

    @Column(name = "nombre_niveaux", nullable = false)
    private int nombreNiveaux = 5;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private boolean actif = true;
}
