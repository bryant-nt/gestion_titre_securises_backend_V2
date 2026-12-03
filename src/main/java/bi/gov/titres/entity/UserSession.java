package bi.gov.titres.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Session de connexion : liée au jeton (claim "sid"), révocable par l'administrateur. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "user_session")
public class UserSession {

    @Id
    @Column(name = "session_id", length = 36)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "utilisateur_id")
    private Utilisateur utilisateur;

    @Column(name = "refresh_token_hash", nullable = false, length = 100)
    private String refreshTokenHash;

    @Column(name = "adresse_ip", length = 60)
    private String adresseIp;

    @Column(name = "user_agent", length = 400)
    private String userAgent;

    @Column(name = "cree_le", nullable = false)
    private LocalDateTime creeLe;

    @Column(name = "derniere_activite", nullable = false)
    private LocalDateTime derniereActivite;

    @Column(name = "expire_le", nullable = false)
    private LocalDateTime expireLe;

    @Column(nullable = false)
    private boolean revoque = false;

    @Column(name = "revoque_le")
    private LocalDateTime revoqueLe;

    @Column(name = "motif_revocation", length = 255)
    private String motifRevocation;

    public void revoquer(String motif) {
        this.revoque = true;
        this.revoqueLe = LocalDateTime.now();
        this.motifRevocation = motif;
    }
}
