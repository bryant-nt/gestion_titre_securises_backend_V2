package bi.gov.titres.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Sommet du périmètre d'un PV. Le côté porté par ce sommet va de lui au sommet suivant. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "pv_sommet")
public class PvSommet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "sommet_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pv_id")
    private PvBornage pv;

    @Column(nullable = false)
    private int ordre;

    @Column(nullable = false, length = 10)
    private String numero;

    @Column(length = 100)
    private String description;

    @Column(precision = 12, scale = 2)
    private BigDecimal longueur;

    @Column(precision = 10, scale = 4)
    private BigDecimal angle;

    @Column(name = "coord_x", precision = 14, scale = 2)
    private BigDecimal coordX;

    @Column(name = "coord_y", precision = 14, scale = 2)
    private BigDecimal coordY;

    @Column(length = 150)
    private String voisin;
}
