package bi.gov.titres.repository;

import bi.gov.titres.entity.PvBornage;
import bi.gov.titres.entity.enums.MilieuCadastral;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PvBornageRepository extends JpaRepository<PvBornage, Long> {

    String FILTRE = """
            FROM PvBornage p LEFT JOIN p.localite l
            WHERE p.supprime = false
              AND (:provinceId IS NULL OR p.commune.province.id = :provinceId)
              AND (:communeId IS NULL OR p.commune.id = :communeId)
              AND (:milieu IS NULL OR p.secteur.milieu = :milieu)
              AND (:secteurId IS NULL OR p.secteur.id = :secteurId)
              AND (:localiteId IS NULL OR l.id = :localiteId)
              AND (cast(:q as String) IS NULL
                   OR LOWER(p.numeroPv) LIKE cast(:q as String) OR LOWER(p.numeroCadastral) LIKE cast(:q as String)
                   OR LOWER(p.demandeur) LIKE cast(:q as String) OR LOWER(p.situationParcelle) LIKE cast(:q as String)
                   OR LOWER(p.geometreNom) LIKE cast(:q as String) OR LOWER(l.nom) LIKE cast(:q as String)
                   OR LOWER(p.commune.nom) LIKE cast(:q as String) OR LOWER(p.secteur.libelle) LIKE cast(:q as String))
            """;

    @Query(value = "SELECT p " + FILTRE + " ORDER BY p.secteur.ordre, p.secteur.code, p.numeroPv, p.id",
           countQuery = "SELECT COUNT(p) " + FILTRE)
    Page<PvBornage> rechercher(@Param("provinceId") Long provinceId, @Param("communeId") Long communeId,
                               @Param("milieu") MilieuCadastral milieu, @Param("secteurId") Long secteurId,
                               @Param("localiteId") Long localiteId, @Param("q") String q, Pageable pageable);

    boolean existsByCommuneIdAndNumeroPvIgnoreCaseAndSupprimeFalse(Long communeId, String numeroPv);

    boolean existsByCommuneIdAndNumeroPvIgnoreCaseAndSupprimeFalseAndIdNot(Long communeId, String numeroPv, Long id);

    long countBySupprimeFalse();

    long countBySecteurId(Long secteurId);

    long countByLocaliteId(Long localiteId);

    /** [provinceId, nombre de PV] */
    @Query("SELECT p.commune.province.id, COUNT(p) FROM PvBornage p WHERE p.supprime = false GROUP BY p.commune.province.id")
    List<Object[]> compterParProvince();

    /** [communeId, milieu, nombre de PV] pour une province */
    @Query("""
            SELECT p.commune.id, p.secteur.milieu, COUNT(p) FROM PvBornage p
            WHERE p.supprime = false AND p.commune.province.id = :provinceId
            GROUP BY p.commune.id, p.secteur.milieu
            """)
    List<Object[]> compterParCommuneEtMilieu(@Param("provinceId") Long provinceId);

    /** [secteurId, nombre de PV] pour une commune */
    @Query("SELECT p.secteur.id, COUNT(p) FROM PvBornage p WHERE p.supprime = false AND p.commune.id = :communeId GROUP BY p.secteur.id")
    List<Object[]> compterParSecteur(@Param("communeId") Long communeId);

    /** [localiteId, nombre de PV] pour une commune */
    @Query("SELECT p.localite.id, COUNT(p) FROM PvBornage p WHERE p.supprime = false AND p.commune.id = :communeId AND p.localite IS NOT NULL GROUP BY p.localite.id")
    List<Object[]> compterParLocalite(@Param("communeId") Long communeId);
}
