package bi.gov.titres.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Zone (quartier, colline…) rattachée à une commune ; proposée dans le formulaire d'indexation. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "zone", uniqueConstraints = @UniqueConstraint(name = "uk_zone_commune_nom", columnNames = {"commune_id", "nom"}))
public class Zone {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "zone_id")
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "commune_id")
    private Commune commune;

    @Column(length = 20)
    private String code;

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(nullable = false)
    private boolean actif = true;
}
