package bi.gov.titres.service;

import bi.gov.titres.dto.response.ActiviteUtilisateurResponse;
import bi.gov.titres.dto.response.ImpressionResponse;
import bi.gov.titres.dto.response.JournalAuditResponse;
import bi.gov.titres.dto.response.PageResponse;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.entity.enums.StatutTitre;
import bi.gov.titres.entity.enums.TypeImpression;
import bi.gov.titres.mapper.TitreMapper;
import bi.gov.titres.repository.ImpressionRepository;
import bi.gov.titres.repository.JournalAuditRepository;
import bi.gov.titres.repository.TitreFoncierRepository;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Rapports : audit (qui a indexé / modifié / supprimé), activité par utilisateur, exports CSV (Excel). */
@Service
@RequiredArgsConstructor
public class RapportService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final JournalAuditRepository auditRepository;
    private final ImpressionRepository impressionRepository;
    private final TitreFoncierRepository titreRepository;
    private final TitreMapper titreMapper;

    @Transactional(readOnly = true)
    public PageResponse<JournalAuditResponse> audit(String username, ActionAudit action, String entite, String reference,
                                                    LocalDateTime debut, LocalDateTime fin, int page, int size) {
        return PageResponse.of(auditRepository.rechercher(v(username), action, v(entite), v(reference), debut, fin,
                PageRequest.of(page, Math.min(size, 5000), Sort.by(Sort.Direction.DESC, "dateAction"))), AuditService::toResponse);
    }

    @Transactional(readOnly = true)
    public List<ActiviteUtilisateurResponse> activite(LocalDateTime debut, LocalDateTime fin) {
        Map<String, Map<String, Long>> parUser = new LinkedHashMap<>();
        for (Object[] r : auditRepository.activiteParUtilisateur(debut, fin)) {
            parUser.computeIfAbsent((String) r[0], k -> new LinkedHashMap<>()).put(((ActionAudit) r[1]).name(), (Long) r[2]);
        }
        List<ActiviteUtilisateurResponse> res = new ArrayList<>();
        parUser.forEach((u, m) -> res.add(new ActiviteUtilisateurResponse(u, m.values().stream().mapToLong(Long::longValue).sum(), m)));
        res.sort(Comparator.comparingLong(ActiviteUtilisateurResponse::total).reversed());
        return res;
    }

    @Transactional(readOnly = true)
    public byte[] exportAudit(String username, ActionAudit action, String entite, String reference, LocalDateTime debut, LocalDateTime fin) {
        List<JournalAuditResponse> lignes = audit(username, action, entite, reference, debut, fin, 0, 5000).content();
        StringBuilder sb = entete("Date;Utilisateur;Action;Élément;Référence;Description;Adresse IP");
        for (JournalAuditResponse a : lignes) {
            ligne(sb, a.dateAction().format(FMT), a.username(), a.action(), a.entite(), a.reference(), a.description(), a.adresseIp());
        }
        return csv(sb);
    }

    @Transactional(readOnly = true)
    public byte[] exportImpressions(TypeImpression type, String q, LocalDateTime debut, LocalDateTime fin) {
        List<ImpressionResponse> lignes = impressionRepository.rechercher(type, v(q), debut, fin,
                PageRequest.of(0, 5000, Sort.by(Sort.Direction.DESC, "imprimeLe"))).map(ImpressionService::toResponse).getContent();
        StringBuilder sb = entete("Date;N° de série;Exemplaire;Dossier;Type;N° d'ordre;Valide;Imprimé par;Adresse IP");
        for (ImpressionResponse i : lignes) {
            ligne(sb, i.imprimeLe().format(FMT), i.numeroSerie(), i.exemplaire(), i.numeroDossier(), i.typeImpression(),
                    String.valueOf(i.numeroOrdre()), i.valide() ? "Oui" : "Non", i.imprimePar(), i.adresseIp());
        }
        return csv(sb);
    }

    @Transactional(readOnly = true)
    public byte[] exportTitres(String q, StatutTitre statut, Long communeId) {
        var page = titreRepository.rechercher(v(q), statut, communeId, null, null, PageRequest.of(0, 10000, Sort.by(Sort.Direction.DESC, "creeLe")));
        StringBuilder sb = entete("Dossier;Nature;Propriétaire;Commune;Localité;Volume;Folio;N° cadastral;N° PV;Superficie (m²);Statut;Indexé par;Indexé le;Impressions");
        page.getContent().stream().map(titreMapper::toListItem).forEach(t -> ligne(sb, t.numeroDossier(), t.natureLibelle(), t.proprietaire(),
                t.communeNom(), t.localite(), t.volume(), t.folio(), t.numeroCadastral(), t.numeroPv(),
                t.superficieM2() == null ? "" : t.superficieM2().toPlainString().replace('.', ','), t.statutLibelle(),
                t.creePar(), t.creeLe() == null ? "" : t.creeLe().format(FMT), String.valueOf(t.nombreImpressions())));
        return csv(sb);
    }

    private static StringBuilder entete(String colonnes) {
        return new StringBuilder(colonnes).append("\r\n");
    }

    private static void ligne(StringBuilder sb, String... valeurs) {
        for (int i = 0; i < valeurs.length; i++) {
            if (i > 0) sb.append(';');
            String val = valeurs[i] == null ? "" : valeurs[i];
            // Protection contre l'injection de formules dans Excel
            if (!val.isEmpty() && "=+-@".indexOf(val.charAt(0)) >= 0) val = "'" + val;
            sb.append('"').append(val.replace("\"", "\"\"").replace("\r", " ").replace("\n", " ")).append('"');
        }
        sb.append("\r\n");
    }

    /** CSV UTF-8 avec BOM : s'ouvre directement dans Excel avec les accents. */
    private static byte[] csv(StringBuilder sb) {
        byte[] bom = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
        byte[] corps = sb.toString().getBytes(StandardCharsets.UTF_8);
        byte[] out = new byte[bom.length + corps.length];
        System.arraycopy(bom, 0, out, 0, bom.length);
        System.arraycopy(corps, 0, out, bom.length, corps.length);
        return out;
    }

    private static String v(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
