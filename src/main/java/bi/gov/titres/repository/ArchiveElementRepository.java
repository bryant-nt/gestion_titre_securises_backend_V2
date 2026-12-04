package bi.gov.titres.repository;

import bi.gov.titres.entity.ArchiveElement;
import bi.gov.titres.entity.enums.StatutArchive;
import bi.gov.titres.entity.enums.TypeElementArchive;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ArchiveElementRepository extends JpaRepository<ArchiveElement, Long> {

    @Query("select x from ArchiveElement x left join fetch x.classeur c left join fetch c.etagere e left join fetch e.magasin m "
            + "left join fetch m.bloc left join fetch x.division where x.dossier.id in :ids order by x.type")
    List<ArchiveElement> parDossiers(List<Long> ids);

    Optional<ArchiveElement> findByDossierIdAndType(Long dossierId, TypeElementArchive type);

    @Query("select x from ArchiveElement x join fetch x.dossier d left join fetch x.division "
            + "where x.classeur.id = :classeurId and d.supprime = false")
    List<ArchiveElement> parClasseur(Long classeurId);

    /** Duplicatas et fiches d'un type, avec les mêmes mots de recherche que le répertoire (t1..t6). */
    @Query(value = """
            select x from ArchiveElement x join fetch x.dossier d left join fetch x.classeur c left join fetch c.etagere e
            left join fetch e.magasin m left join fetch m.bloc left join fetch x.division dv
            where d.supprime = false and x.type = :type
            and (cast(:t1 as String) is null or d.texteRecherche like cast(:t1 as String)) and (cast(:t2 as String) is null or d.texteRecherche like cast(:t2 as String))
            and (cast(:t3 as String) is null or d.texteRecherche like cast(:t3 as String)) and (cast(:t4 as String) is null or d.texteRecherche like cast(:t4 as String))
            and (cast(:t5 as String) is null or d.texteRecherche like cast(:t5 as String)) and (cast(:t6 as String) is null or d.texteRecherche like cast(:t6 as String))
            and (:statut is null or x.statut = :statut)
            and (:divisionId is null or dv.id = :divisionId)
            order by x.cleTri, d.intitule
            """, countQuery = """
            select count(x) from ArchiveElement x join x.dossier d left join x.division dv
            where d.supprime = false and x.type = :type
            and (cast(:t1 as String) is null or d.texteRecherche like cast(:t1 as String)) and (cast(:t2 as String) is null or d.texteRecherche like cast(:t2 as String))
            and (cast(:t3 as String) is null or d.texteRecherche like cast(:t3 as String)) and (cast(:t4 as String) is null or d.texteRecherche like cast(:t4 as String))
            and (cast(:t5 as String) is null or d.texteRecherche like cast(:t5 as String)) and (cast(:t6 as String) is null or d.texteRecherche like cast(:t6 as String))
            and (:statut is null or x.statut = :statut)
            and (:divisionId is null or dv.id = :divisionId)
            """)
    Page<ArchiveElement> rechercher(@Param("type") TypeElementArchive type, @Param("t1") String t1, @Param("t2") String t2,
                                    @Param("t3") String t3, @Param("t4") String t4, @Param("t5") String t5, @Param("t6") String t6,
                                    @Param("statut") StatutArchive statut, @Param("divisionId") Long divisionId, Pageable pageable);

    /** Nombre d'éléments par classeur : [classeurId, nombre]. */
    @Query("select x.classeur.id, count(x) from ArchiveElement x where x.classeur is not null and x.dossier.supprime = false group by x.classeur.id")
    List<Object[]> occupation();

    long countByClasseurId(Long classeurId);

    long countByDivisionId(Long divisionId);

    @Query("select x.type, count(x) from ArchiveElement x where x.statut = bi.gov.titres.entity.enums.StatutArchive.NON_CLASSE "
            + "and x.dossier.supprime = false group by x.type")
    List<Object[]> nonClassesParType();
}
