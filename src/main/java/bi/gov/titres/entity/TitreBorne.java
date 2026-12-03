package bi.gov.titres.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Sommet du périmètre. Le côté porté par ce sommet va de lui au sommet suivant. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "titre_borne")
public class TitreBorne {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "borne_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "titre_id")
    private TitreFoncier titre;

    @Column(nullable = false)
    private int ordre;

    @Column(nullable = false, length = 10)
    private String numero;

    @Column(name = "coord_x", nullable = false, precision = 14, scale = 3)
    private BigDecimal coordX;

    @Column(name = "coord_y", nullable = false, precision = 14, scale = 3)
    private BigDecimal coordY;

    @Column(name = "type_borne", nullable = false, length = 20)
    private String typeBorne = "BORNE";

    @Column(name = "longueur_declaree", precision = 10, scale = 2)
    private BigDecimal longueurDeclaree;

    @Column(name = "angle_declare_grades", precision = 8, scale = 2)
    private BigDecimal angleDeclareGrades;

    @Column(length = 150)
    private String voisin;
}
