package bi.gov.titres.entity;

import bi.gov.titres.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Bloc (bâtiment) des archives : Bloc 1, Bloc 2... Il contient des magasins. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "archive_bloc")
public class ArchiveBloc extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "bloc_id")
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 120)
    private String libelle;

    /** Adresse, bâtiment, étage... */
    @Column(length = 200)
    private String localisation;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private boolean actif = true;
}
