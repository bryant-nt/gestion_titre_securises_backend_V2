package bi.gov.titres.entity;

import bi.gov.titres.common.entity.SoftDeleteEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Texte fixe du titre, modifiable par l'admin et appliqué à tous les titres. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "modele_texte")
public class ModeleTexte extends SoftDeleteEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "modele_id")
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String code;

    @Column(nullable = false, length = 150)
    private String libelle;

    @Column(nullable = false, length = 30)
    private String categorie;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String contenu;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private boolean actif = true;

    @Column(name = "version_modele", nullable = false)
    private int versionModele = 1;
}
