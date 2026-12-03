package bi.gov.titres.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Localité (colline, quartier) d'une commune, éventuellement rattachée à une zone. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "pv_localite")
public class PvLocalite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "localite_id")
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "commune_id")
    private Commune commune;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "zone_id")
    private Zone zone;

    @Column(nullable = false, length = 150)
    private String nom;

    @Column(nullable = false)
    private boolean actif = true;
}
