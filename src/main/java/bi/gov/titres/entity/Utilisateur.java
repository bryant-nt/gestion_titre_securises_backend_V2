package bi.gov.titres.entity;

import bi.gov.titres.common.entity.SoftDeleteEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "utilisateur")
public class Utilisateur extends SoftDeleteEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "utilisateur_id")
    private Long id;

    @Column(length = 40)
    private String matricule;

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(nullable = false, length = 100)
    private String prenom;

    @Column(nullable = false, unique = true, length = 60)
    private String username;

    @Column(unique = true, length = 150)
    private String email;

    @Column(length = 30)
    private String telephone;

    @Column(length = 120)
    private String fonction;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "role_id")
    private Role role;

    @Column(nullable = false)
    private boolean actif = true;

    @Column(name = "tentatives_echouees", nullable = false)
    private int tentativesEchouees = 0;

    @Column(name = "verrouille_jusqua")
    private LocalDateTime verrouilleJusqua;

    @Column(name = "doit_changer_mdp", nullable = false)
    private boolean doitChangerMdp = true;

    @Column(name = "derniere_connexion")
    private LocalDateTime derniereConnexion;

    @Column(name = "mdp_modifie_le")
    private LocalDateTime mdpModifieLe;

    public String getNomComplet() {
        return prenom + " " + nom;
    }

    public boolean estVerrouille() {
        return verrouilleJusqua != null && verrouilleJusqua.isAfter(LocalDateTime.now());
    }
}
