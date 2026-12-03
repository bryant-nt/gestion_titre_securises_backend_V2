package bi.gov.titres.entity;

import bi.gov.titres.entity.enums.TypeTitre;

import bi.gov.titres.entity.enums.StatutDemande;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "demande_reimpression")
public class DemandeReimpression {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "demande_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "titre_id")
    private TitreFoncier titre;

    @Column(nullable = false, length = 60)
    private String demandeur;

    @Column(nullable = false, length = 1000)
    private String motif;

    /** Exemplaire à réimprimer : ORIGINAL (papier sécurisé) ou DUPLICATA (papier simple). */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TypeTitre exemplaire = TypeTitre.ORIGINAL;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutDemande statut = StatutDemande.EN_ATTENTE;

    @Column(name = "date_demande", nullable = false)
    private LocalDateTime dateDemande = LocalDateTime.now();

    @Column(name = "traite_par", length = 60)
    private String traitePar;

    @Column(name = "date_traitement")
    private LocalDateTime dateTraitement;

    @Column(length = 1000)
    private String commentaire;
}
