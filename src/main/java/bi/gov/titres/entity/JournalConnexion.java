package bi.gov.titres.entity;

import bi.gov.titres.entity.enums.TypeEvenementConnexion;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "journal_connexion")
public class JournalConnexion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "connexion_id")
    private Long id;

    @Column(name = "utilisateur_id")
    private Long utilisateurId;

    @Column(nullable = false, length = 60)
    private String username;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_evenement", nullable = false, length = 30)
    private TypeEvenementConnexion typeEvenement;

    @Column(nullable = false)
    private boolean succes;

    @Column(length = 255)
    private String motif;

    @Column(name = "adresse_ip", length = 60)
    private String adresseIp;

    @Column(name = "user_agent", length = 400)
    private String userAgent;

    @Column(name = "session_id", length = 36)
    private String sessionId;

    @Column(name = "date_evenement", nullable = false)
    private LocalDateTime dateEvenement = LocalDateTime.now();
}
