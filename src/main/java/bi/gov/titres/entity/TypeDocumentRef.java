package bi.gov.titres.entity;

import bi.gov.titres.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Type de document scanné (table type_document), géré dans Paramétrage › Types de documents.
 * Les types « système » sont utilisés par les règles du logiciel (pièces obligatoires, duplicata, fiches) :
 * leur code ne change pas et ils ne se suppriment pas, mais leur libellé et leur icône sont modifiables.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "type_document")
public class TypeDocumentRef extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "type_document_id")
    private Long id;

    /** Code enregistré avec chaque document : CERTIFICAT_ENREGISTREMENT */
    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 120)
    private String libelle;

    /** Icône Bootstrap : bi-file-earmark, bi-receipt... */
    @Column(nullable = false, length = 40)
    private String icone = "bi-file-earmark";

    @Column(length = 500)
    private String description;

    /** Ordre d'affichage dans les listes et dans le dossier. */
    @Column(nullable = false)
    private int ordre = 100;

    @Column(nullable = false)
    private boolean actif = true;

    /** Type utilisé par les règles du logiciel : code figé, suppression interdite. */
    @Column(nullable = false)
    private boolean systeme = false;

    /** Proposé dans « Type du document à ajouter » (non pour le duplicata, produit par l'impression). */
    @Column(name = "ajout_manuel", nullable = false)
    private boolean ajoutManuel = true;
}
