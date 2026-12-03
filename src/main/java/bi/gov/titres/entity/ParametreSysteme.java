package bi.gov.titres.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "parametre_systeme")
public class ParametreSysteme {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "parametre_id")
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String cle;

    @Column(columnDefinition = "TEXT")
    private String valeur;

    @Column(nullable = false, length = 200)
    private String libelle;

    @Column(nullable = false, length = 60)
    private String groupe;

    @Column(nullable = false, length = 20)
    private String type = "TEXTE";

    @Column(name = "modifie_le")
    private LocalDateTime modifieLe;

    @Column(name = "modifie_par", length = 60)
    private String modifiePar;
}
