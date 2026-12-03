package bi.gov.titres.entity;

import bi.gov.titres.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Division servant au classement des fiches parcellaires (Division A, Division B...), créée par l'archiviste. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "archive_division")
public class ArchiveDivision extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "division_id")
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 120)
    private String libelle;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private boolean actif = true;
}
