package bi.gov.titres.entity;

import bi.gov.titres.entity.enums.ActionAudit;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "journal_audit")
public class JournalAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "audit_id")
    private Long id;

    @Column(name = "utilisateur_id")
    private Long utilisateurId;

    @Column(nullable = false, length = 60)
    private String username;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private ActionAudit action;

    @Column(nullable = false, length = 60)
    private String entite;

    @Column(name = "entite_id")
    private Long entiteId;

    @Column(length = 120)
    private String reference;

    @Column(length = 1000)
    private String description;

    @Column(name = "anciennes_valeurs", columnDefinition = "TEXT")
    private String anciennesValeurs;

    @Column(name = "nouvelles_valeurs", columnDefinition = "TEXT")
    private String nouvellesValeurs;

    @Column(name = "adresse_ip", length = 60)
    private String adresseIp;

    @Column(name = "date_action", nullable = false)
    private LocalDateTime dateAction = LocalDateTime.now();
}
