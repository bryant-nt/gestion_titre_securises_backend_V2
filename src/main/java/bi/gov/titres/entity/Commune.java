package bi.gov.titres.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "commune")
public class Commune {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "commune_id")
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "province_id")
    private Province province;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    /** Numéro cadastral de la commune (ex. « 01 » → affiché « 01/Kayanza »). */
    @Column(name = "numero_cadastral", length = 10)
    private String numeroCadastral;

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(nullable = false)
    private boolean actif = true;
}
