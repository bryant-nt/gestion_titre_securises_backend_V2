package bi.gov.titres.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Pièce d'un dossier d'archive. Le fichier n'est pas copié : la pièce pointe vers le document scanné
 * (stocké sur le disque dans documents-scannes/, lien en base). Retirer une pièce ne supprime pas le scan.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "archive_piece")   // unicité (dossier_id, document_id) assurée par la base
public class ArchivePiece {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "piece_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dossier_id")
    private ArchiveDossier dossier;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "document_id")
    private DocumentScanne document;

    @Column(name = "verse_le", nullable = false)
    private LocalDateTime verseLe = LocalDateTime.now();

    @Column(name = "verse_par", length = 60)
    private String versePar;

    @Column(nullable = false)
    private boolean retire = false;

    @Column(name = "retire_le")
    private LocalDateTime retireLe;

    @Column(name = "retire_par", length = 60)
    private String retirePar;

    @Column(name = "motif_retrait", length = 500)
    private String motifRetrait;
}
