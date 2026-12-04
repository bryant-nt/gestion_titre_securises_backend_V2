package bi.gov.titres.repository;

import bi.gov.titres.entity.enums.TypeTitre;

import bi.gov.titres.entity.DemandeReimpression;
import bi.gov.titres.entity.enums.StatutDemande;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DemandeReimpressionRepository extends JpaRepository<DemandeReimpression, Long> {

    @Query("""
            select d from DemandeReimpression d join fetch d.titre t
            where (:statut is null or d.statut = :statut)
            and (cast(:demandeur as String) is null or d.demandeur = cast(:demandeur as String))
            """)
    Page<DemandeReimpression> rechercher(@Param("statut") StatutDemande statut, @Param("demandeur") String demandeur, Pageable pageable);

    Optional<DemandeReimpression> findFirstByTitreIdAndExemplaireAndStatutOrderByDateDemandeAsc(Long titreId, TypeTitre exemplaire,
                                                                                               StatutDemande statut);

    boolean existsByTitreIdAndExemplaireAndStatutIn(Long titreId, TypeTitre exemplaire, List<StatutDemande> statuts);

    List<DemandeReimpression> findByTitreIdOrderByDateDemandeDesc(Long titreId);

    long countByStatut(StatutDemande statut);
}
