package bi.gov.titres.entity;

import bi.gov.titres.entity.enums.Remplissage;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "titre_construction")
public class TitreConstruction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "construction_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "titre_id")
    private TitreFoncier titre;

    @Column(nullable = false)
    private int ordre = 1;

    @Column(length = 150)
    private String libelle;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Remplissage remplissage = Remplissage.HACHURE;

    /** JSON : [[x,y],[x,y],...] */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String coordonnees;
}
