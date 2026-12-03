package bi.gov.titres.entity;

import bi.gov.titres.entity.enums.TypeMouvementArchive;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Historique d'un dossier d'archive : création, versements, classements, sorties, retours. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "archive_mouvement")
public class ArchiveMouvement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "mouvement_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dossier_id")
    private ArchiveDossier dossier;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TypeMouvementArchive type;

    @Column(nullable = false, length = 1000)
    private String description;

    @Column(name = "emplacement_avant", length = 255)
    private String emplacementAvant;

    @Column(name = "emplacement_apres", length = 255)
    private String emplacementApres;

    @Column(name = "effectue_par", length = 60)
    private String effectuePar;

    @Column(name = "effectue_le", nullable = false)
    private LocalDateTime effectueLe = LocalDateTime.now();
}
