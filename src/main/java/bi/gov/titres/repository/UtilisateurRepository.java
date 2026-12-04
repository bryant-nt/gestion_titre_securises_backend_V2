package bi.gov.titres.repository;

import bi.gov.titres.entity.Utilisateur;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    Optional<Utilisateur> findByUsernameIgnoreCaseAndSupprimeFalse(String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    boolean existsByEmailIgnoreCase(String email);

    long countByRoleId(Long roleId);

    @Query("""
            select u from Utilisateur u where u.supprime = false
            and (cast(:q as String) is null or lower(u.nom) like lower(concat('%', cast(:q as String), '%'))
                 or lower(u.prenom) like lower(concat('%', cast(:q as String), '%'))
                 or lower(u.username) like lower(concat('%', cast(:q as String), '%'))
                 or lower(u.email) like lower(concat('%', cast(:q as String), '%')))
            and (:roleId is null or u.role.id = :roleId)
            """)
    Page<Utilisateur> rechercher(@Param("q") String q, @Param("roleId") Long roleId, Pageable pageable);

    /** Utilisateurs actifs possédant une permission donnée (pour les notifications). */
    @Query("""
            select distinct u from Utilisateur u join u.role r join r.permissions p
            where u.supprime = false and u.actif = true and p.code = :code
            """)
    List<Utilisateur> findActifsAvecPermission(@Param("code") String code);

    long countBySupprimeFalseAndActifTrue();
}
