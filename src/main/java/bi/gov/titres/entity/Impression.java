package bi.gov.titres.entity;

import bi.gov.titres.entity.enums.TypeTitre;
import bi.gov.titres.entity.enums.TypeImpression;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Registre des impressions. Seule la dernière impression d'un titre est « valide ». */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "impression")
public class Impression {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "impression_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "titre_id")
    private TitreFoncier titre;

    @Column(name = "numero_serie", nullable = false, unique = true, length = 40)
    private String numeroSerie;

    @Column(name = "code_verification", nullable = false, unique = true, length = 64)
    private String codeVerification;

    @Column(name = "empreinte_sha256", nullable = false, length = 64)
    private String empreinteSha256;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_impression", nullable = false, length = 20)
    private TypeImpression typeImpression;

    @Column(name = "numero_ordre", nullable = false)
    private int numeroOrdre;

    /** ORIGINAL (remis au titulaire) ou DUPLICATA (archives) : les deux sont imprimés en même temps. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TypeTitre exemplaire = TypeTitre.ORIGINAL;

    @Column(nullable = false)
    private boolean valide = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "demande_id")
    private DemandeReimpression demande;

    @Column(name = "imprime_par", nullable = false, length = 60)
    private String imprimePar;

    @Column(name = "imprime_le", nullable = false)
    private LocalDateTime imprimeLe = LocalDateTime.now();

    @Column(name = "adresse_ip", length = 60)
    private String adresseIp;
}
