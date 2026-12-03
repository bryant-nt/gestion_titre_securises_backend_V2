package bi.gov.titres.entity;

import bi.gov.titres.entity.enums.TypeDocument;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "document_scanne")
public class DocumentScanne {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "document_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "titre_id")
    private TitreFoncier titre;

    /** Code du type (table type_document) : ANCIEN_TITRE, PV_BORNAGE, CERTIFICAT_ENREGISTREMENT... */
    @Column(name = "type_document", nullable = false, length = 40)
    private String typeDocument;

    @Column(name = "nom_original", nullable = false, length = 255)
    private String nomOriginal;

    @Column(name = "nom_stockage", nullable = false, length = 255)
    private String nomStockage;

    @Column(name = "content_type", length = 100)
    private String contentType;

    private Long taille;

    @Column(name = "checksum_sha256", length = 64)
    private String checksumSha256;

    @Column(name = "cree_le", nullable = false)
    private LocalDateTime creeLe = LocalDateTime.now();

    @Column(name = "cree_par", length = 60)
    private String creePar;

    @Column(nullable = false)
    private boolean supprime = false;

    @Column(name = "supprime_le")
    private LocalDateTime supprimeLe;

    @Column(name = "supprime_par", length = 60)
    private String supprimePar;

    @Column(name = "motif_suppression", length = 500)
    private String motifSuppression;
}
