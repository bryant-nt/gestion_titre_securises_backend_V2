package bi.gov.titres.entity;

import bi.gov.titres.common.entity.BaseEntity;
import bi.gov.titres.entity.enums.VocationMagasin;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Magasin (salle) d'un bloc ; il contient des étagères. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "archive_magasin")   // unicité (bloc_id, code) assurée par la base
public class ArchiveMagasin extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "magasin_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bloc_id")
    private ArchiveBloc bloc;

    @Column(nullable = false, length = 20)
    private String code;

    @Column(length = 120)
    private String libelle;

    /** Ce qu'on y range : dossiers, duplicatas, fiches... (indicatif). */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private VocationMagasin vocation = VocationMagasin.MIXTE;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private boolean actif = true;
}
