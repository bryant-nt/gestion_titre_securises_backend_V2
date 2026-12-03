package bi.gov.titres.repository;

import bi.gov.titres.entity.PvLocalite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PvLocaliteRepository extends JpaRepository<PvLocalite, Long> {
    List<PvLocalite> findByCommuneIdOrderByNomAsc(Long communeId);

    boolean existsByCommuneIdAndNomIgnoreCase(Long communeId, String nom);

    boolean existsByCommuneIdAndNomIgnoreCaseAndIdNot(Long communeId, String nom, Long id);
}
