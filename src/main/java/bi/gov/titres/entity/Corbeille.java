package bi.gov.titres.entity;

import bi.gov.titres.entity.enums.StatutCorbeille;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Élément supprimé : instantané JSON + motif, restaurable ou purgeable. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "corbeille")
public class Corbeille {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "corbeille_id")
    private Long id;

    @Column(nullable = false, length = 60)
    private String entite;

    @Column(name = "entite_id", nullable = false)
    private Long entiteId;

    @Column(length = 120)
    private String reference;

    @Column(length = 255)
    private String libelle;

    @Column(columnDefinition = "TEXT")
    private String donnees;

    @Column(nullable = false, length = 500)
    private String motif;

    @Column(name = "supprime_par", nullable = false, length = 60)
    private String supprimePar;

    @Column(name = "supprime_le", nullable = false)
    private LocalDateTime supprimeLe = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutCorbeille statut = StatutCorbeille.EN_CORBEILLE;

    @Column(name = "traite_par", length = 60)
    private String traitePar;

    @Column(name = "traite_le")
    private LocalDateTime traiteLe;
}
