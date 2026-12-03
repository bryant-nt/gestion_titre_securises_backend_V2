package bi.gov.titres.entity;

import bi.gov.titres.entity.enums.MilieuCadastral;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Classement des PV d'une commune : division (milieu urbain), code (milieu rural) ou centre (rural / de négoce). */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "pv_secteur")
public class PvSecteur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "secteur_id")
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "commune_id")
    private Commune commune;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MilieuCadastral milieu;

    @Column(nullable = false, length = 30)
    private String code;

    @Column(nullable = false, length = 150)
    private String libelle;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private int ordre;

    @Column(nullable = false)
    private boolean actif = true;
}
