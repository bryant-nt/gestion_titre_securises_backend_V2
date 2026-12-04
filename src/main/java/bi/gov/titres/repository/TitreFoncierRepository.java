package bi.gov.titres.repository;

import bi.gov.titres.entity.TitreFoncier;
import bi.gov.titres.entity.enums.StatutTitre;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface TitreFoncierRepository extends JpaRepository<TitreFoncier, Long> {

    @Query(value = """
            select distinct t from TitreFoncier t left join t.proprietaires p
            where t.supprime = false
            and (:statut is null or t.statut = :statut)
            and (:communeId is null or t.commune.id = :communeId)
            and (cast(:creePar as String) is null or t.creePar = cast(:creePar as String))
            and (:nature is null or t.nature = :nature)
            and (cast(:q as String) is null
                 or lower(t.numeroDossier) like lower(concat('%', cast(:q as String), '%'))
                 or lower(t.numeroCadastral) like lower(concat('%', cast(:q as String), '%'))
                 or lower(t.numeroPv) like lower(concat('%', cast(:q as String), '%'))
                 or lower(t.localite) like lower(concat('%', cast(:q as String), '%'))
                 or lower(concat(t.volume, ' ', t.folio)) like lower(concat('%', cast(:q as String), '%'))
                 or lower(concat(coalesce(t.remplaceVolume, ''), ' ', coalesce(t.remplaceFolio, ''))) like lower(concat('%', cast(:q as String), '%'))
                 or lower(t.remplaceNumero) like lower(concat('%', cast(:q as String), '%'))
                 or lower(p.nom) like lower(concat('%', cast(:q as String), '%'))
                 or lower(p.prenom) like lower(concat('%', cast(:q as String), '%'))
                 or lower(p.numeroPiece) like lower(concat('%', cast(:q as String), '%')))
            """,
            countQuery = """
            select count(distinct t) from TitreFoncier t left join t.proprietaires p
            where t.supprime = false
            and (:statut is null or t.statut = :statut)
            and (:communeId is null or t.commune.id = :communeId)
            and (cast(:creePar as String) is null or t.creePar = cast(:creePar as String))
            and (:nature is null or t.nature = :nature)
            and (cast(:q as String) is null
                 or lower(t.numeroDossier) like lower(concat('%', cast(:q as String), '%'))
                 or lower(t.numeroCadastral) like lower(concat('%', cast(:q as String), '%'))
                 or lower(t.numeroPv) like lower(concat('%', cast(:q as String), '%'))
                 or lower(t.localite) like lower(concat('%', cast(:q as String), '%'))
                 or lower(concat(t.volume, ' ', t.folio)) like lower(concat('%', cast(:q as String), '%'))
                 or lower(concat(coalesce(t.remplaceVolume, ''), ' ', coalesce(t.remplaceFolio, ''))) like lower(concat('%', cast(:q as String), '%'))
                 or lower(t.remplaceNumero) like lower(concat('%', cast(:q as String), '%'))
                 or lower(p.nom) like lower(concat('%', cast(:q as String), '%'))
                 or lower(p.prenom) like lower(concat('%', cast(:q as String), '%'))
                 or lower(p.numeroPiece) like lower(concat('%', cast(:q as String), '%')))
            """)
    Page<TitreFoncier> rechercher(@Param("q") String q, @Param("statut") StatutTitre statut,
                                  @Param("communeId") Long communeId, @Param("creePar") String creePar,
                                  @Param("nature") bi.gov.titres.entity.enums.NatureTitre nature,
                                  Pageable pageable);

    boolean existsByVolumeAndFolioAndSupprimeFalseAndIdNot(String volume, String folio, Long id);

    boolean existsByNatureAndRemplaceVolumeAndRemplaceFolioAndSupprimeFalseAndIdNot(
            bi.gov.titres.entity.enums.NatureTitre nature, String volume, String folio, Long id);

    boolean existsByNumeroCadastralAndSupprimeFalseAndIdNot(String numeroCadastral, Long id);

    long countBySupprimeFalse();

    long countByStatutAndSupprimeFalse(StatutTitre statut);

    /** Volumes du livre foncier : [volume, nombre de titres]. */
    @Query("select t.volume, count(t) from TitreFoncier t where t.supprime = false and t.volume is not null and t.volume <> '' group by t.volume")
    List<Object[]> volumes();

    /** Titres inscrits dans un volume (comparaison sans tenir compte de la casse). */
    @Query("select t from TitreFoncier t join fetch t.commune where t.supprime = false and upper(trim(t.volume)) = upper(trim(:volume))")
    List<TitreFoncier> parVolume(@Param("volume") String volume);

    @Query("select t.statut, count(t) from TitreFoncier t where t.supprime = false group by t.statut")
    List<Object[]> compterParStatut();

    @Query("select t.commune.nom, count(t) from TitreFoncier t where t.supprime = false group by t.commune.nom order by count(t) desc")
    List<Object[]> compterParCommune();

    @Query("select t.creePar, count(t) from TitreFoncier t where t.supprime = false group by t.creePar order by count(t) desc")
    List<Object[]> compterParIndexeur();

    @Query("select t.creeLe from TitreFoncier t where t.supprime = false and t.creeLe >= :depuis")
    List<LocalDateTime> datesCreationDepuis(@Param("depuis") LocalDateTime depuis);

    @Query("select max(t.id) from TitreFoncier t")
    Long maxId();
}
