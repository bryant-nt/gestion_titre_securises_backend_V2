package bi.gov.titres.repository;

import bi.gov.titres.entity.Corbeille;
import bi.gov.titres.entity.enums.StatutCorbeille;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CorbeilleRepository extends JpaRepository<Corbeille, Long> {

    @Query("""
            select c from Corbeille c
            where (:statut is null or c.statut = :statut)
            and (cast(:entite as String) is null or c.entite = cast(:entite as String))
            and (cast(:q as String) is null or lower(c.reference) like lower(concat('%', cast(:q as String), '%'))
                 or lower(c.libelle) like lower(concat('%', cast(:q as String), '%'))
                 or lower(c.motif) like lower(concat('%', cast(:q as String), '%')))
            """)
    Page<Corbeille> rechercher(@Param("statut") StatutCorbeille statut, @Param("entite") String entite,
                               @Param("q") String q, Pageable pageable);

    long countByStatut(StatutCorbeille statut);
}
