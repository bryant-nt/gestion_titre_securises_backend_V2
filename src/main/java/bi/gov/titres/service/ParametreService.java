package bi.gov.titres.service;

import bi.gov.titres.dto.request.ParametreUpdateRequest;
import bi.gov.titres.dto.response.ParametreResponse;
import bi.gov.titres.entity.ParametreSysteme;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.exception.BusinessException;
import bi.gov.titres.repository.ParametreSystemeRepository;
import bi.gov.titres.security.SecurityUtils;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ParametreService {

    private final ParametreSystemeRepository repository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public String get(String cle, String defaut) {
        return repository.findByCle(cle).map(ParametreSysteme::getValeur)
                .filter(v -> v != null && !v.isBlank()).orElse(defaut);
    }

    public int getInt(String cle, int defaut) {
        try {
            return Integer.parseInt(get(cle, String.valueOf(defaut)).trim());
        } catch (NumberFormatException e) {
            return defaut;
        }
    }

    public double getDouble(String cle, double defaut) {
        try {
            return Double.parseDouble(get(cle, String.valueOf(defaut)).trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return defaut;
        }
    }

    public boolean getBool(String cle, boolean defaut) {
        return Boolean.parseBoolean(get(cle, String.valueOf(defaut)).trim());
    }

    @Transactional(readOnly = true)
    public List<ParametreResponse> lister() {
        return repository.findAllByOrderByGroupeAscIdAsc().stream().map(this::toResponse).toList();
    }

    @Transactional
    public List<ParametreResponse> mettreAJour(List<ParametreUpdateRequest> requetes) {
        for (ParametreUpdateRequest r : requetes) {
            ParametreSysteme p = repository.findByCle(r.cle())
                    .orElseThrow(() -> new BusinessException("Paramètre inconnu : " + r.cle()));
            String valeur = r.valeur() == null ? "" : r.valeur().trim();
            if ("NOMBRE".equals(p.getType()) && !valeur.isEmpty()) {
                try {
                    Double.parseDouble(valeur.replace(',', '.'));
                } catch (NumberFormatException e) {
                    throw new BusinessException("Valeur numérique attendue pour « " + p.getLibelle() + " »");
                }
            }
            if (!valeur.equals(p.getValeur())) {
                String ancienne = p.getValeur();
                p.setValeur(valeur);
                p.setModifieLe(LocalDateTime.now());
                p.setModifiePar(SecurityUtils.username());
                auditService.log(ActionAudit.MODIFICATION, "PARAMETRE", p.getId(), p.getCle(),
                        "Paramètre « " + p.getLibelle() + " » modifié", ancienne, valeur);
            }
        }
        return lister();
    }

    private ParametreResponse toResponse(ParametreSysteme p) {
        return new ParametreResponse(p.getId(), p.getCle(), p.getValeur(), p.getLibelle(), p.getGroupe(),
                p.getType(), p.getModifieLe(), p.getModifiePar());
    }
}
