package bi.gov.titres.repository;

import bi.gov.titres.entity.PvSecteur;
import bi.gov.titres.entity.enums.MilieuCadastral;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PvSecteurRepository extends JpaRepository<PvSecteur, Long> {
    List<PvSecteur> findByCommuneIdOrderByMilieuAscOrdreAscCodeAsc(Long communeId);

    List<PvSecteur> findByCommuneIdAndMilieuOrderByOrdreAscCodeAsc(Long communeId, MilieuCadastral milieu);

    boolean existsByCommuneIdAndMilieuAndCodeIgnoreCase(Long communeId, MilieuCadastral milieu, String code);

    boolean existsByCommuneIdAndMilieuAndCodeIgnoreCaseAndIdNot(Long communeId, MilieuCadastral milieu, String code, Long id);
}
