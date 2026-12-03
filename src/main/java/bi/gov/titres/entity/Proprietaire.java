package bi.gov.titres.entity;

import bi.gov.titres.entity.enums.Civilite;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "proprietaire")
public class Proprietaire {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "proprietaire_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "titre_id")
    private TitreFoncier titre;

    @Column(nullable = false)
    private int ordre = 1;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Civilite civilite;

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(length = 100)
    private String prenom;

    @Column(name = "nom_pere", length = 150)
    private String nomPere;

    @Column(name = "nom_mere", length = 150)
    private String nomMere;

    @Column(name = "type_piece", length = 20)
    private String typePiece = "CNI";

    @Column(name = "numero_piece", length = 60)
    private String numeroPiece;

    @Column(name = "lieu_delivrance_piece", length = 100)
    private String lieuDelivrancePiece;
}
