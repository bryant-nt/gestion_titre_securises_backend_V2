package bi.gov.titres.repository;

import bi.gov.titres.entity.ArchiveDossier;
import bi.gov.titres.entity.enums.StatutArchive;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ArchiveDossierRepository extends JpaRepository<ArchiveDossier, Long> {

    /**
     * Recherche multi-critères : chaque mot saisi (t1..t6, déjà normalisé « %mot% ») doit apparaître
     * dans le texte de recherche (nom, prénom, n° cadastral, cote, Vol./folio, commune, localité, n° de dossier...).
     */
    /**
     * Recherche multi-critères : chaque mot saisi (t1..t6, déjà normalisé « %mot% ») doit apparaître
     * dans le texte de recherche (nom, prénom, n° cadastral, cote, Vol./folio, commune, localité, n° de dossier...).
     * Un emplacement choisi (bloc, magasin, étagère, classeur) retient le dossier s'il y est rangé
     * ou si son duplicata / une de ses fiches y est rangé.
     */
    @Query(value = """
            select d from ArchiveDossier d left join fetch d.classeur c left join fetch c.etagere e left join fetch e.magasin m left join fetch m.bloc
            where d.supprime = false
            and (cast(:t1 as String) is null or d.texteRecherche like cast(:t1 as String)) and (cast(:t2 as String) is null or d.texteRecherche like cast(:t2 as String))
            and (cast(:t3 as String) is null or d.texteRecherche like cast(:t3 as String)) and (cast(:t4 as String) is null or d.texteRecherche like cast(:t4 as String))
            and (cast(:t5 as String) is null or d.texteRecherche like cast(:t5 as String)) and (cast(:t6 as String) is null or d.texteRecherche like cast(:t6 as String))
            and (:statut is null or d.statut = :statut)
            and (:classeurId is null or c.id = :classeurId or exists (select 1 from ArchiveElement x where x.dossier = d and x.classeur.id = :classeurId))
            and (:etagereId is null or e.id = :etagereId or exists (select 1 from ArchiveElement x where x.dossier = d and x.classeur.etagere.id = :etagereId))
            and (:magasinId is null or m.id = :magasinId or exists (select 1 from ArchiveElement x where x.dossier = d and x.classeur.etagere.magasin.id = :magasinId))
            and (:blocId is null or m.bloc.id = :blocId or exists (select 1 from ArchiveElement x where x.dossier = d and x.classeur.etagere.magasin.bloc.id = :blocId))
            """, countQuery = """
            select count(d) from ArchiveDossier d left join d.classeur c left join c.etagere e left join e.magasin m
            where d.supprime = false
            and (cast(:t1 as String) is null or d.texteRecherche like cast(:t1 as String)) and (cast(:t2 as String) is null or d.texteRecherche like cast(:t2 as String))
            and (cast(:t3 as String) is null or d.texteRecherche like cast(:t3 as String)) and (cast(:t4 as String) is null or d.texteRecherche like cast(:t4 as String))
            and (cast(:t5 as String) is null or d.texteRecherche like cast(:t5 as String)) and (cast(:t6 as String) is null or d.texteRecherche like cast(:t6 as String))
            and (:statut is null or d.statut = :statut)
            and (:classeurId is null or c.id = :classeurId or exists (select 1 from ArchiveElement x where x.dossier = d and x.classeur.id = :classeurId))
            and (:etagereId is null or e.id = :etagereId or exists (select 1 from ArchiveElement x where x.dossier = d and x.classeur.etagere.id = :etagereId))
            and (:magasinId is null or m.id = :magasinId or exists (select 1 from ArchiveElement x where x.dossier = d and x.classeur.etagere.magasin.id = :magasinId))
            and (:blocId is null or m.bloc.id = :blocId or exists (select 1 from ArchiveElement x where x.dossier = d and x.classeur.etagere.magasin.bloc.id = :blocId))
            """)
    Page<ArchiveDossier> rechercher(@Param("t1") String t1, @Param("t2") String t2, @Param("t3") String t3,
                                   @Param("t4") String t4, @Param("t5") String t5, @Param("t6") String t6,
                                   @Param("statut") StatutArchive statut, @Param("blocId") Long blocId, @Param("magasinId") Long magasinId,
                                   @Param("etagereId") Long etagereId, @Param("classeurId") Long classeurId, Pageable pageable);


    Optional<ArchiveDossier> findByTitreIdAndSupprimeFalse(Long titreId);

    Optional<ArchiveDossier> findByTitreId(Long titreId);

    @Query("select max(d.id) from ArchiveDossier d")
    Long maxId();

    long countBySupprimeFalse();

    long countByStatutAndSupprimeFalse(StatutArchive statut);

    long countByClasseurIdAndSupprimeFalse(Long classeurId);

    /** Nombre de dossiers par classeur : [classeurId, nombre]. */
    @Query("select d.classeur.id, count(d) from ArchiveDossier d where d.classeur is not null and d.supprime = false group by d.classeur.id")
    List<Object[]> occupation();

    @Query("select d from ArchiveDossier d where d.classeur.id = :classeurId and d.supprime = false")
    List<ArchiveDossier> parClasseur(Long classeurId);

    @Query("select count(d) from ArchiveDossier d where d.statut = bi.gov.titres.entity.enums.StatutArchive.SORTI "
            + "and d.retourPrevu < CURRENT_DATE and d.supprime = false")
    long enRetard();
}
