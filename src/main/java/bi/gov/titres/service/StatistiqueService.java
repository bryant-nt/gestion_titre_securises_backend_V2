package bi.gov.titres.service;

import bi.gov.titres.dto.response.TableauDeBordResponse.Libelle;
import bi.gov.titres.dto.response.TableauDeBordResponse.Serie;
import bi.gov.titres.dto.response.TableauDeBordResponse;
import bi.gov.titres.entity.enums.StatutCorbeille;
import bi.gov.titres.entity.enums.StatutDemande;
import bi.gov.titres.entity.enums.StatutTitre;
import bi.gov.titres.entity.enums.TypeEvenementConnexion;
import bi.gov.titres.entity.enums.TypeImpression;
import bi.gov.titres.repository.CorbeilleRepository;
import bi.gov.titres.repository.DemandeReimpressionRepository;
import bi.gov.titres.repository.DocumentScanneRepository;
import bi.gov.titres.repository.ImpressionRepository;
import bi.gov.titres.repository.JournalAuditRepository;
import bi.gov.titres.repository.JournalConnexionRepository;
import bi.gov.titres.repository.TitreFoncierRepository;
import bi.gov.titres.repository.UtilisateurRepository;
import bi.gov.titres.util.Lettres;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class StatistiqueService {

    private final TitreFoncierRepository titreRepository;
    private final ImpressionRepository impressionRepository;
    private final DemandeReimpressionRepository demandeRepository;
    private final DocumentScanneRepository documentRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final JournalConnexionRepository connexionRepository;
    private final JournalAuditRepository auditRepository;
    private final CorbeilleRepository corbeilleRepository;

    @Transactional(readOnly = true)
    public TableauDeBordResponse tableauDeBord() {
        Map<String, Long> parStatut = new LinkedHashMap<>();
        for (StatutTitre s : StatutTitre.values()) parStatut.put(s.name(), 0L);
        for (Object[] r : titreRepository.compterParStatut()) parStatut.put(((StatutTitre) r[0]).name(), (Long) r[1]);

        List<Libelle> parCommune = titreRepository.compterParCommune().stream()
                .map(r -> new Libelle((String) r[0], (Long) r[1])).limit(10).toList();
        List<Libelle> parIndexeur = titreRepository.compterParIndexeur().stream()
                .map(r -> new Libelle(r[0] == null ? "?" : (String) r[0], (Long) r[1])).limit(10).toList();

        YearMonth courant = YearMonth.now();
        LocalDateTime depuis = courant.minusMonths(11).atDay(1).atStartOfDay();
        Map<YearMonth, long[]> mois = new LinkedHashMap<>();
        for (int i = 11; i >= 0; i--) mois.put(courant.minusMonths(i), new long[2]);
        titreRepository.datesCreationDepuis(depuis).forEach(d -> {
            long[] v = mois.get(YearMonth.from(d));
            if (v != null) v[0]++;
        });
        impressionRepository.datesImpressionDepuis(depuis).forEach(d -> {
            long[] v = mois.get(YearMonth.from(d));
            if (v != null) v[1]++;
        });
        List<Serie> evolution = new ArrayList<>();
        mois.forEach((ym, v) -> evolution.add(new Serie(Lettres.mois(ym.getMonthValue()).substring(0, 3) + " " + ym.getYear(), v[0], v[1])));

        LocalDateTime aujourdhui = LocalDate.now().atStartOfDay();
        return new TableauDeBordResponse(
                titreRepository.countBySupprimeFalse(), parStatut,
                impressionRepository.countByTypeImpression(TypeImpression.ORIGINALE),
                impressionRepository.countByTypeImpression(TypeImpression.REIMPRESSION),
                demandeRepository.countByStatut(StatutDemande.EN_ATTENTE),
                documentRepository.countBySupprimeFalse(),
                utilisateurRepository.countBySupprimeFalseAndActifTrue(),
                connexionRepository.countByTypeEvenementAndDateEvenementAfter(TypeEvenementConnexion.CONNEXION, aujourdhui),
                connexionRepository.countByTypeEvenementAndDateEvenementAfter(TypeEvenementConnexion.ECHEC, aujourdhui),
                corbeilleRepository.countByStatut(StatutCorbeille.EN_CORBEILLE),
                parCommune, parIndexeur, evolution,
                auditRepository.findTop10ByOrderByDateActionDesc().stream().map(AuditService::toResponse).toList());
    }
}
