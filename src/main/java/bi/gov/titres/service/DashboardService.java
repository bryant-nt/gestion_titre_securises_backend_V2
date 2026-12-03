package bi.gov.titres.service;

import bi.gov.titres.dto.stat.DashboardDto.Dashboard;
import bi.gov.titres.dto.stat.DashboardDto.Graphe;
import bi.gov.titres.dto.stat.DashboardDto.Kpi;
import bi.gov.titres.dto.stat.DashboardDto.Serie;
import bi.gov.titres.dto.stat.DashboardDto.Tableau;
import bi.gov.titres.entity.enums.ActionAudit;
import bi.gov.titres.entity.enums.MilieuCadastral;
import bi.gov.titres.entity.enums.NatureTitre;
import bi.gov.titres.entity.enums.StatutArchive;
import bi.gov.titres.entity.enums.StatutTitre;
import bi.gov.titres.entity.enums.TypeElementArchive;
import bi.gov.titres.entity.enums.TypeEvenementConnexion;
import bi.gov.titres.entity.enums.TypeImpression;
import bi.gov.titres.entity.enums.TypeMouvementArchive;
import bi.gov.titres.entity.enums.TypeTitre;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Tableaux de bord thématiques. Toutes les requêtes sont en lecture seule (JPQL) ;
 * les regroupements par mois / jour / heure sont faits en Java pour rester portables.
 */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final String[] MOIS = {"Janv.", "Févr.", "Mars", "Avr.", "Mai", "Juin",
            "Juil.", "Août", "Sept.", "Oct.", "Nov.", "Déc."};
    private static final String[] JOURS = {"Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim"};
    private static final DateTimeFormatter JJ_MM = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final Map<String, String> ACTIONS = Map.ofEntries(
            Map.entry("CREATION", "Création"), Map.entry("MODIFICATION", "Modification"),
            Map.entry("SUPPRESSION", "Suppression"), Map.entry("RESTAURATION", "Restauration"),
            Map.entry("SUPPRESSION_DEFINITIVE", "Suppression définitive"), Map.entry("SOUMISSION", "Soumission"),
            Map.entry("VERIFICATION", "Vérification"), Map.entry("VALIDATION", "Validation"), Map.entry("REJET", "Rejet"),
            Map.entry("APERCU", "Aperçu"), Map.entry("IMPRESSION", "Impression"), Map.entry("REIMPRESSION", "Réimpression"),
            Map.entry("DEMANDE_REIMPRESSION", "Demande réimpr."), Map.entry("APPROBATION_REIMPRESSION", "Approbation réimpr."),
            Map.entry("REJET_REIMPRESSION", "Refus réimpr."), Map.entry("TELEVERSEMENT", "Téléversement"),
            Map.entry("CHANGEMENT_MOT_DE_PASSE", "Changement mdp"), Map.entry("REINITIALISATION_MOT_DE_PASSE", "Réinit. mdp"),
            Map.entry("ACTIVATION", "Activation"), Map.entry("DESACTIVATION", "Désactivation"),
            Map.entry("REVOCATION_SESSION", "Révocation session"));

    @PersistenceContext
    private EntityManager em;

    // =====================================================================
    //  Production des titres
    // =====================================================================
    public Dashboard titres() {
        String base = " from TitreFoncier t where t.supprime = false";
        long total = compter("select count(t)" + base);
        Map<StatutTitre, Long> statuts = new EnumMap<>(StatutTitre.class);
        for (StatutTitre s : StatutTitre.values()) statuts.put(s, 0L);
        for (Object[] r : lignes("select t.statut, count(t)" + base + " group by t.statut")) statuts.put((StatutTitre) r[0], (Long) r[1]);

        LocalDateTime depuis = debut12Mois();
        long[] crees = parMois(dates("select t.creeLe" + base + " and t.creeLe >= :d", depuis));
        long[] soumis = parMois(dates("select t.soumisLe" + base + " and t.soumisLe >= :d", depuis));
        long[] valides = parMois(dates("select t.valideLe" + base + " and t.valideLe >= :d", depuis));

        // Délai moyen entre la création et la validation
        double delai = lignes("select t.creeLe, t.valideLe" + base + " and t.valideLe is not null").stream()
                .mapToDouble(r -> Duration.between((LocalDateTime) r[0], (LocalDateTime) r[1]).toHours() / 24.0)
                .average().orElse(0);

        // Superficies
        List<Object> surfaces = valeurs("select coalesce(t.superficieOfficielleM2, t.superficieCalculeeM2)" + base);
        String[] classes = {"< 5 a", "5 – 10 a", "10 – 25 a", "25 a – 1 ha", "1 – 5 ha", "> 5 ha"};
        long[] parClasse = new long[classes.length];
        BigDecimal totalM2 = BigDecimal.ZERO;
        for (Object o : surfaces) {
            if (o == null) continue;
            BigDecimal m2 = (BigDecimal) o;
            totalM2 = totalM2.add(m2);
            double v = m2.doubleValue();
            parClasse[v < 500 ? 0 : v < 1000 ? 1 : v < 2500 ? 2 : v < 10000 ? 3 : v < 50000 ? 4 : 5]++;
        }

        // Jour de la semaine des indexations (12 mois)
        long[] jours = new long[7];
        dates("select t.creeLe" + base + " and t.creeLe >= :d", depuis)
                .forEach(d -> jours[d.getDayOfWeek().getValue() - 1]++);

        Map<NatureTitre, Long> natures = new EnumMap<>(NatureTitre.class);
        for (Object[] r : lignes("select t.nature, count(t)" + base + " group by t.nature")) natures.put((NatureTitre) r[0], (Long) r[1]);

        List<Object[]> provinces = lignes("select t.commune.province.nom, count(t)" + base + " group by t.commune.province.nom order by count(t) desc");
        List<Object[]> communes = top("select t.commune.nom, count(t)" + base + " group by t.commune.nom order by count(t) desc", 10);
        List<Object[]> indexeurs = top("select t.creePar, count(t)" + base + " group by t.creePar order by count(t) desc", 8);
        List<Object[]> verificateurs = top("select t.verifiePar, count(t)" + base + " and t.verifiePar is not null group by t.verifiePar order by count(t) desc", 8);

        Map<String, String> typesDoc = new HashMap<>();
        lignes("select r.code, r.libelle from TypeDocumentRef r").forEach(r -> typesDoc.put((String) r[0], (String) r[1]));
        List<Object[]> documents = lignes("select d.typeDocument, count(d) from DocumentScanne d where d.supprime = false group by d.typeDocument order by count(d) desc");
        long totalDocs = documents.stream().mapToLong(r -> (Long) r[1]).sum();

        long enCircuit = statuts.get(StatutTitre.SOUMIS) + statuts.get(StatutTitre.VERIFIE);
        List<Kpi> kpis = List.of(
                kpi("Titres indexés", nombre(total), crees[11] + " ce mois-ci", "journal-text", "bleu", crees),
                kpi("En circuit", nombre(enCircuit), statuts.get(StatutTitre.SOUMIS) + " à vérifier · " + statuts.get(StatutTitre.VERIFIE) + " à valider", "arrow-repeat", "violet", soumis),
                kpi("Validés", nombre(statuts.get(StatutTitre.VALIDE) + statuts.get(StatutTitre.IMPRIME)), valides[11] + " validés ce mois-ci", "patch-check", "vert", valides),
                kpi("Rejetés", nombre(statuts.get(StatutTitre.REJETE)), pourcent(statuts.get(StatutTitre.REJETE), total) + " des dossiers", "x-octagon", "rouge", null),
                new Kpi("Délai moyen de validation", String.format(Locale.FRANCE, "%.1f j", delai), "de l'indexation à la validation", "stopwatch", "orange", null, List.of()),
                new Kpi("Superficie indexée", hectares(totalM2), surfaces.size() + " parcelles mesurées", "bounding-box", "cyan", null, List.of()),
                new Kpi("Premières délivrances", nombre(natures.getOrDefault(NatureTitre.PREMIERE_DELIVRANCE, 0L)), natures.getOrDefault(NatureTitre.REMPLACEMENT, 0L) + " remplacement(s)", "stars", "marine", null, List.of()),
                new Kpi("Documents scannés", nombre(totalDocs), total == 0 ? "—" : String.format(Locale.FRANCE, "%.1f par titre", (double) totalDocs / total), "files", "rose", null, List.of()));

        List<Graphe> graphes = new ArrayList<>();
        graphes.add(new Graphe("titres-evolution", "Flux de production", "Titres créés, soumis et validés sur 12 mois", "graph-up-arrow", "aire", 2,
                moisEtiquettes(), List.of(serie("Créés", crees, "#2563eb"), serie("Soumis", soumis, "#7c3aed"), serie("Validés", valides, "#059669"))));
        graphes.add(new Graphe("titres-statut", "Répartition par statut", total + " titres", "pie-chart", "anneau", 1,
                Arrays.stream(StatutTitre.values()).map(StatutTitre::getLibelle).toList(),
                List.of(new Serie("Titres", Arrays.stream(StatutTitre.values()).map(s -> (Number) statuts.get(s)).toList(), null))));
        graphes.add(new Graphe("titres-province", "Titres par province", null, "map", "barre", 1,
                colonne(provinces, 0), List.of(new Serie("Titres", nombres(provinces), "#12355b"))));
        graphes.add(new Graphe("titres-commune", "Top 10 des communes", null, "geo-alt", "barre-h", 1,
                colonne(communes, 0), List.of(new Serie("Titres", nombres(communes), "#0891b2"))));
        graphes.add(new Graphe("titres-nature", "Nature des demandes", null, "diagram-2", "secteur", 1,
                Arrays.stream(NatureTitre.values()).map(NatureTitre::getLibelle).toList(),
                List.of(new Serie("Titres", Arrays.stream(NatureTitre.values()).map(n -> (Number) natures.getOrDefault(n, 0L)).toList(), null))));
        graphes.add(new Graphe("titres-superficie", "Taille des parcelles", "Nombre de titres par classe de superficie", "rulers", "barre", 1,
                List.of(classes), List.of(serie("Parcelles", parClasse, "#d97706"))));
        graphes.add(new Graphe("titres-indexeurs", "Indexations par agent", null, "person-workspace", "barre-h", 1,
                colonne(indexeurs, 0), List.of(new Serie("Titres créés", nombres(indexeurs), "#2563eb"))));
        graphes.add(new Graphe("titres-verificateurs", "Vérifications par agent", null, "person-check", "barre-h", 1,
                colonne(verificateurs, 0), List.of(new Serie("Titres vérifiés", nombres(verificateurs), "#7c3aed"))));
        graphes.add(new Graphe("titres-jours", "Rythme de la semaine", "Indexations par jour (12 mois)", "calendar-week", "radar", 1,
                List.of(JOURS), List.of(serie("Indexations", jours, "#e11d48"))));
        graphes.add(new Graphe("titres-documents", "Documents scannés par type", totalDocs + " fichiers", "files", "polaire", 2,
                documents.stream().map(r -> typesDoc.getOrDefault((String) r[0], (String) r[0])).toList(),
                List.of(new Serie("Documents", nombres(documents), null))));

        return new Dashboard("TITRES", "Production des titres", LocalDateTime.now(), kpis, graphes, List.of());
    }

    // =====================================================================
    //  Impression sécurisée
    // =====================================================================
    public Dashboard impressions() {
        LocalDateTime depuis = debut12Mois();
        LocalDateTime depuis30 = LocalDate.now().minusDays(29).atStartOfDay();
        List<Object[]> recentes = lignes("select i.imprimeLe, i.typeImpression, i.exemplaire from Impression i where i.imprimeLe >= :d", depuis);
        long[] originales = new long[12], reimpr = new long[12], jour = new long[30];
        long[] dupMois = new long[12];
        for (Object[] r : recentes) {
            LocalDateTime d = (LocalDateTime) r[0];
            int m = indexMois(d);
            if (m < 0) continue;
            if (r[1] == TypeImpression.REIMPRESSION) reimpr[m]++; else originales[m]++;
            if (r[2] == TypeTitre.DUPLICATA) dupMois[m]++;
            int j = (int) Duration.between(depuis30, d).toDays();
            if (j >= 0 && j < 30) jour[j]++;
        }
        long total = compter("select count(i) from Impression i");
        Map<String, Long> parType = map(lignes("select i.typeImpression, count(i) from Impression i group by i.typeImpression"));
        Map<String, Long> parExemplaire = map(lignes("select i.exemplaire, count(i) from Impression i group by i.exemplaire"));
        long annulees = compter("select count(i) from Impression i where i.valide = false");
        Map<String, Long> demandes = map(lignes("select d.statut, count(d) from DemandeReimpression d group by d.statut"));
        double delaiH = lignes("select d.dateDemande, d.dateTraitement from DemandeReimpression d where d.dateTraitement is not null").stream()
                .mapToDouble(r -> Duration.between((LocalDateTime) r[0], (LocalDateTime) r[1]).toMinutes() / 60.0).average().orElse(0);
        List<Object[]> agents = top("select i.imprimePar, count(i) from Impression i group by i.imprimePar order by count(i) desc", 8);
        List<Object[]> communes = top("select i.titre.commune.nom, count(i) from Impression i group by i.titre.commune.nom order by count(i) desc", 8);
        long valides = compter("select count(t) from TitreFoncier t where t.supprime = false and t.statut = :s", StatutTitre.VALIDE);

        long attente = demandes.getOrDefault("EN_ATTENTE", 0L);
        long traitees = demandes.getOrDefault("APPROUVEE", 0L) + demandes.getOrDefault("UTILISEE", 0L) + demandes.getOrDefault("REJETEE", 0L);
        long approuvees = demandes.getOrDefault("APPROUVEE", 0L) + demandes.getOrDefault("UTILISEE", 0L);
        long[] totalMois = new long[12];
        for (int i = 0; i < 12; i++) totalMois[i] = originales[i] + reimpr[i];

        List<Kpi> kpis = List.of(
                kpi("Impressions", nombre(total), totalMois[11] + " ce mois-ci", "printer", "marine", totalMois),
                kpi("Originaux", nombre(parType.getOrDefault("ORIGINALE", 0L)), "premières impressions", "file-earmark-check", "vert", originales),
                kpi("Réimpressions", nombre(parType.getOrDefault("REIMPRESSION", 0L)), pourcent(parType.getOrDefault("REIMPRESSION", 0L), total) + " du total", "arrow-clockwise", "orange", reimpr),
                kpi("Duplicatas", nombre(parExemplaire.getOrDefault("DUPLICATA", 0L)), "exemplaires de conservation", "files", "violet", dupMois),
                new Kpi("Prêts à imprimer", nombre(valides), "titres validés en attente", "hourglass-split", "bleu", null, List.of()),
                new Kpi("Demandes en attente", nombre(attente), "réimpressions à traiter", "inbox", attente > 0 ? "rouge" : "vert", null, List.of()),
                new Kpi("Taux d'approbation", traitees == 0 ? "—" : pourcent(approuvees, traitees), traitees + " demande(s) traitée(s)", "check2-circle", "cyan", null, List.of()),
                new Kpi("Délai de traitement", String.format(Locale.FRANCE, "%.1f h", delaiH), annulees + " impression(s) annulée(s)", "clock-history", "rose", null, List.of()));

        List<String> jours30 = new ArrayList<>();
        for (int i = 0; i < 30; i++) jours30.add(depuis30.plusDays(i).format(JJ_MM));

        List<Graphe> graphes = List.of(
                new Graphe("imp-mois", "Impressions par mois", "Originaux et réimpressions sur 12 mois", "bar-chart-steps", "empile", 2,
                        moisEtiquettes(), List.of(serie("Originaux", originales, "#12355b"), serie("Réimpressions", reimpr, "#f59e0b"))),
                new Graphe("imp-exemplaire", "Exemplaires imprimés", null, "layers", "anneau", 1,
                        List.of("Original", "Duplicata"), List.of(new Serie("Impressions",
                        List.of(parExemplaire.getOrDefault("ORIGINAL", 0L), parExemplaire.getOrDefault("DUPLICATA", 0L)), null))),
                new Graphe("imp-30j", "30 derniers jours", "Impressions par jour", "activity", "aire", 2,
                        jours30, List.of(serie("Impressions", jour, "#0891b2"))),
                new Graphe("imp-demandes", "Demandes de réimpression", null, "inboxes", "secteur", 1,
                        List.of("En attente", "Approuvées", "Utilisées", "Refusées"), List.of(new Serie("Demandes", List.of(
                        attente, demandes.getOrDefault("APPROUVEE", 0L), demandes.getOrDefault("UTILISEE", 0L), demandes.getOrDefault("REJETEE", 0L)), null))),
                new Graphe("imp-agents", "Impressions par agent", null, "person-badge", "barre-h", 1,
                        colonne(agents, 0), List.of(new Serie("Impressions", nombres(agents), "#12355b"))),
                new Graphe("imp-communes", "Impressions par commune", null, "geo", "barre", 2,
                        colonne(communes, 0), List.of(new Serie("Impressions", nombres(communes), "#059669"))));
        return new Dashboard("IMPRESSION", "Impression sécurisée", LocalDateTime.now(), kpis, graphes, List.of());
    }

    // =====================================================================
    //  Archives
    // =====================================================================
    public Dashboard archives() {
        String base = " from ArchiveDossier a where a.supprime = false";
        long total = compter("select count(a)" + base);
        Map<String, Long> statuts = map(lignes("select a.statut, count(a)" + base + " group by a.statut"));
        LocalDate aujourdhui = LocalDate.now();
        List<Object[]> retards = lignes("select a.cote, a.emprunteur, a.serviceEmprunteur, a.retourPrevu" + base
                + " and a.statut = :s and a.retourPrevu < :j order by a.retourPrevu", StatutArchive.SORTI, aujourdhui);

        Map<TypeElementArchive, long[]> elements = new EnumMap<>(TypeElementArchive.class);
        for (TypeElementArchive t : TypeElementArchive.values()) elements.put(t, new long[3]);
        for (Object[] r : lignes("select e.type, e.statut, count(e) from ArchiveElement e where e.dossier.supprime = false group by e.type, e.statut"))
            elements.get((TypeElementArchive) r[0])[((StatutArchive) r[1]).ordinal()] += (Long) r[2];
        long elementsTotal = elements.values().stream().mapToLong(v -> v[0] + v[1] + v[2]).sum();
        long elementsNonClasses = elements.values().stream().mapToLong(v -> v[StatutArchive.NON_CLASSE.ordinal()]).sum();

        LocalDateTime depuis = debut12Mois();
        List<Object[]> mvts = lignes("select m.effectueLe, m.type from ArchiveMouvement m where m.effectueLe >= :d", depuis);
        long[] mvtMois = new long[12], versements = new long[12], sorties = new long[12];
        Map<TypeMouvementArchive, Long> mvtType = new EnumMap<>(TypeMouvementArchive.class);
        for (Object[] r : mvts) {
            int m = indexMois((LocalDateTime) r[0]);
            TypeMouvementArchive t = (TypeMouvementArchive) r[1];
            mvtType.merge(t, 1L, Long::sum);
            if (m < 0) continue;
            mvtMois[m]++;
            if (t == TypeMouvementArchive.VERSEMENT || t == TypeMouvementArchive.CREATION) versements[m]++;
            if (t == TypeMouvementArchive.SORTIE) sorties[m]++;
        }

        // Occupation des blocs : dossiers + éléments rangés / capacité des classeurs actifs
        Map<String, Long> capacite = map(lignes("select c.etagere.magasin.bloc.code, sum(c.capacite) from ArchiveClasseur c where c.actif = true group by c.etagere.magasin.bloc.code"));
        Map<String, Long> occupes = new LinkedHashMap<>();
        lignes("select a.classeur.etagere.magasin.bloc.code, count(a)" + base + " and a.classeur is not null group by a.classeur.etagere.magasin.bloc.code")
                .forEach(r -> occupes.merge((String) r[0], (Long) r[1], Long::sum));
        lignes("select e.classeur.etagere.magasin.bloc.code, count(e) from ArchiveElement e where e.dossier.supprime = false and e.classeur is not null group by e.classeur.etagere.magasin.bloc.code")
                .forEach(r -> occupes.merge((String) r[0], (Long) r[1], Long::sum));
        List<String> blocs = new ArrayList<>(capacite.keySet());
        blocs.sort(String::compareTo);
        long capTotale = capacite.values().stream().mapToLong(Long::longValue).sum();
        long occTotal = occupes.values().stream().mapToLong(Long::longValue).sum();

        List<Object[]> communes = top("select a.communeNom, count(a)" + base + " and a.communeNom is not null group by a.communeNom order by count(a) desc", 10);
        long classesMois = compter("select count(m) from ArchiveMouvement m where m.type = :t and m.effectueLe >= :d",
                TypeMouvementArchive.CLASSEMENT, YearMonth.now().atDay(1).atStartOfDay());

        List<Kpi> kpis = List.of(
                kpi("Dossiers d'archive", nombre(total), versements[11] + " versé(s) ce mois-ci", "archive", "marine", versements),
                new Kpi("En place", nombre(statuts.getOrDefault("EN_PLACE", 0L)), pourcent(statuts.getOrDefault("EN_PLACE", 0L), total) + " des dossiers", "check2-square", "vert", null, List.of()),
                new Kpi("Non classés", nombre(statuts.getOrDefault("NON_CLASSE", 0L)), "dossiers à ranger", "inbox", "orange", null, List.of()),
                kpi("Sortis", nombre(statuts.getOrDefault("SORTI", 0L)), retards.size() + " en retard de retour", "box-arrow-right", retards.isEmpty() ? "bleu" : "rouge", sorties),
                new Kpi("Éléments à part", nombre(elementsTotal), elementsNonClasses + " non classé(s)", "collection", "violet", null, List.of()),
                kpi("Mouvements", nombre(mvts.size()), "sur 12 mois · " + classesMois + " classement(s) ce mois", "arrow-left-right", "cyan", mvtMois),
                new Kpi("Taux d'occupation", capTotale == 0 ? "—" : pourcent(occTotal, capTotale), occTotal + " / " + capTotale + " places", "bricks", "rose", null, List.of()),
                new Kpi("Retards de retour", nombre(retards.size()), retards.isEmpty() ? "aucun retard" : "à relancer", "alarm", retards.isEmpty() ? "vert" : "rouge", null, List.of()));

        List<Graphe> graphes = new ArrayList<>();
        graphes.add(new Graphe("arc-mouvements", "Activité de l'archive", "Mouvements, versements et sorties sur 12 mois", "graph-up", "aire", 2,
                moisEtiquettes(), List.of(serie("Mouvements", mvtMois, "#0891b2"), serie("Versements", versements, "#059669"), serie("Sorties", sorties, "#e11d48"))));
        graphes.add(new Graphe("arc-statut", "État des dossiers", total + " dossiers", "pie-chart", "anneau", 1,
                List.of("Non classés", "En place", "Sortis"), List.of(new Serie("Dossiers", List.of(
                statuts.getOrDefault("NON_CLASSE", 0L), statuts.getOrDefault("EN_PLACE", 0L), statuts.getOrDefault("SORTI", 0L)), null))));
        List<String> typesEl = Arrays.stream(TypeElementArchive.values()).map(TypeElementArchive::getLibelle).toList();
        graphes.add(new Graphe("arc-elements", "Duplicatas et fiches", "Classement des éléments rangés à part", "collection", "empile", 2, typesEl, List.of(
                new Serie("Non classés", Arrays.stream(TypeElementArchive.values()).map(t -> (Number) elements.get(t)[0]).toList(), "#f59e0b"),
                new Serie("En place", Arrays.stream(TypeElementArchive.values()).map(t -> (Number) elements.get(t)[1]).toList(), "#059669"),
                new Serie("Sortis", Arrays.stream(TypeElementArchive.values()).map(t -> (Number) elements.get(t)[2]).toList(), "#e11d48"))));
        graphes.add(new Graphe("arc-types-mvt", "Nature des mouvements", "12 derniers mois", "shuffle", "polaire", 1,
                Arrays.stream(TypeMouvementArchive.values()).map(TypeMouvementArchive::getLibelle).toList(),
                List.of(new Serie("Mouvements", Arrays.stream(TypeMouvementArchive.values()).map(t -> (Number) mvtType.getOrDefault(t, 0L)).toList(), null))));
        graphes.add(new Graphe("arc-occupation", "Occupation des blocs", "Places occupées et libres", "bricks", "empile", 1, blocs, List.of(
                new Serie("Occupées", blocs.stream().map(b -> (Number) occupes.getOrDefault(b, 0L)).toList(), "#12355b"),
                new Serie("Libres", blocs.stream().map(b -> (Number) Math.max(0, capacite.get(b) - occupes.getOrDefault(b, 0L))).toList(), "#cbd5e1"))));
        graphes.add(new Graphe("arc-communes", "Dossiers par commune", null, "geo-alt", "barre-h", 2,
                colonne(communes, 0), List.of(new Serie("Dossiers", nombres(communes), "#7c3aed"))));

        List<Tableau> tableaux = List.of(new Tableau("Dossiers sortis en retard", "alarm",
                List.of("Cote", "Emprunteur", "Service", "Retour prévu", "Retard"),
                retards.stream().limit(10).map(r -> List.of(texte(r[0]), texte(r[1]), texte(r[2]), ((LocalDate) r[3]).format(DATE),
                        java.time.temporal.ChronoUnit.DAYS.between((LocalDate) r[3], aujourdhui) + " j")).toList(),
                "Aucun dossier en retard"));
        return new Dashboard("ARCHIVES", "Archives", LocalDateTime.now(), kpis, graphes, tableaux);
    }

    // =====================================================================
    //  Archives cadastrales (PV)
    // =====================================================================
    public Dashboard cadastre() {
        String base = " from PvBornage p where p.supprime = false";
        long total = compter("select count(p)" + base);
        long numerises = compter("select count(p)" + base + " and p.documentNom is not null");
        long avecCroquis = compter("select count(p)" + base + " and p.croquisImage is not null");
        long communesCouvertes = compter("select count(distinct p.commune)" + base);
        long communesTotal = compter("select count(c) from Commune c where c.actif = true");
        long sommets = compter("select count(s) from PvSommet s where s.pv.supprime = false");

        Map<MilieuCadastral, Long> milieux = new EnumMap<>(MilieuCadastral.class);
        for (Object[] r : lignes("select p.secteur.milieu, count(p)" + base + " group by p.secteur.milieu")) milieux.put((MilieuCadastral) r[0], (Long) r[1]);
        List<Object[]> provinces = lignes("select p.commune.province.nom, count(p)" + base + " group by p.commune.province.nom order by count(p) desc");
        List<Object[]> communes = top("select p.commune.nom, count(p)" + base + " group by p.commune.nom order by count(p) desc", 10);
        List<Object[]> secteurs = top("select concat(p.commune.nom, ' · ', p.secteur.code), count(p)" + base
                + " group by p.commune.nom, p.secteur.code order by count(p) desc", 10);
        List<Object[]> geometres = top("select p.geometreNom, count(p)" + base + " and p.geometreNom is not null group by p.geometreNom order by count(p) desc", 8);

        LocalDateTime depuis = debut12Mois();
        long[] saisis = parMois(dates("select p.creeLe" + base + " and p.creeLe >= :d", depuis));
        long[] scannes = parMois(dates("select p.documentLe" + base + " and p.documentLe >= :d", depuis));
        long[] bornes = new long[12];
        for (Object o : valeurs("select p.dateBornage" + base + " and p.dateBornage >= :j", depuis.toLocalDate())) {
            int m = indexMois(((LocalDate) o).atStartOfDay());
            if (m >= 0) bornes[m]++;
        }

        String[] classes = {"< 5 a", "5 – 10 a", "10 – 25 a", "25 a – 1 ha", "1 – 5 ha", "> 5 ha"};
        long[] parClasse = new long[classes.length];
        double totalM2 = 0;
        long mesures = 0;
        for (Object[] r : lignes("select p.superficieHa, p.superficieA, p.superficieCa" + base)) {
            long m2 = (r[0] == null ? 0 : ((Integer) r[0]) * 10000L) + (r[1] == null ? 0 : ((Integer) r[1]) * 100L) + (r[2] == null ? 0 : (Integer) r[2]);
            if (m2 <= 0) continue;
            mesures++;
            totalM2 += m2;
            parClasse[m2 < 500 ? 0 : m2 < 1000 ? 1 : m2 < 2500 ? 2 : m2 < 10000 ? 3 : m2 < 50000 ? 4 : 5]++;
        }

        List<Kpi> kpis = List.of(
                kpi("PV enregistrés", nombre(total), saisis[11] + " saisi(s) ce mois-ci", "file-earmark-ruled", "marine", saisis),
                kpi("PV numérisés", pourcent(numerises, total), numerises + " PDF joints", "file-earmark-pdf", "rouge", scannes),
                new Kpi("Croquis joints", pourcent(avecCroquis, total), avecCroquis + " image(s) de croquis", "vector-pen", "violet", null, List.of()),
                new Kpi("Communes couvertes", communesCouvertes + " / " + communesTotal, pourcent(communesCouvertes, communesTotal) + " du territoire", "map", "vert", null, List.of()),
                new Kpi("Superficie bornée", hectares(BigDecimal.valueOf(totalM2)), mesures + " parcelles", "bounding-box-circles", "cyan", null, List.of()),
                new Kpi("Sommets saisis", nombre(sommets), total == 0 ? "—" : String.format(Locale.FRANCE, "%.1f par PV", (double) sommets / total), "pentagon", "orange", null, List.of()),
                new Kpi("Milieu urbain", nombre(milieux.getOrDefault(MilieuCadastral.URBAIN, 0L)), pourcent(milieux.getOrDefault(MilieuCadastral.URBAIN, 0L), total) + " des PV", "buildings", "bleu", null, List.of()),
                new Kpi("Milieu rural", nombre(milieux.getOrDefault(MilieuCadastral.RURAL, 0L)), (milieux.getOrDefault(MilieuCadastral.CENTRE_RURAL, 0L) + milieux.getOrDefault(MilieuCadastral.CENTRE_NEGOCE, 0L)) + " en centres", "tree", "vert", null, List.of()));

        List<Graphe> graphes = List.of(
                new Graphe("pv-evolution", "Saisie et numérisation", "PV saisis, numérisés et bornés sur 12 mois", "graph-up-arrow", "aire", 2,
                        moisEtiquettes(), List.of(serie("Saisis", saisis, "#12355b"), serie("Numérisés", scannes, "#e11d48"), serie("Bornés", bornes, "#059669"))),
                new Graphe("pv-milieu", "PV par milieu", total + " PV", "signpost-split", "anneau", 1,
                        Arrays.stream(MilieuCadastral.values()).map(MilieuCadastral::getLibelle).toList(),
                        List.of(new Serie("PV", Arrays.stream(MilieuCadastral.values()).map(m -> (Number) milieux.getOrDefault(m, 0L)).toList(), null))),
                new Graphe("pv-province", "PV par province", null, "map", "barre", 1,
                        colonne(provinces, 0), List.of(new Serie("PV", nombres(provinces), "#0891b2"))),
                new Graphe("pv-communes", "Top 10 des communes", null, "geo-alt", "barre-h", 1,
                        colonne(communes, 0), List.of(new Serie("PV", nombres(communes), "#12355b"))),
                new Graphe("pv-numerisation", "Numérisation", null, "file-earmark-pdf", "secteur", 1,
                        List.of("PDF joint", "Sans PDF"), List.of(new Serie("PV", List.of(numerises, total - numerises), null))),
                new Graphe("pv-secteurs", "Divisions / codes les plus fournis", null, "grid-3x3-gap", "barre-h", 1,
                        colonne(secteurs, 0), List.of(new Serie("PV", nombres(secteurs), "#7c3aed"))),
                new Graphe("pv-superficie", "Taille des parcelles bornées", null, "rulers", "barre", 1,
                        List.of(classes), List.of(serie("Parcelles", parClasse, "#d97706"))),
                new Graphe("pv-geometres", "PV par géomètre", null, "person-gear", "barre-h", 1,
                        colonne(geometres, 0), List.of(new Serie("PV", nombres(geometres), "#059669"))));
        return new Dashboard("CADASTRE", "Archives cadastrales", LocalDateTime.now(), kpis, graphes, List.of());
    }

    // =====================================================================
    //  Sécurité et activité
    // =====================================================================
    public Dashboard securite() {
        LocalDateTime maintenant = LocalDateTime.now();
        LocalDateTime jour = LocalDate.now().atStartOfDay();
        LocalDateTime depuis30 = LocalDate.now().minusDays(29).atStartOfDay();

        long actifs = compter("select count(u) from Utilisateur u where u.supprime = false and u.actif = true");
        long inactifs = compter("select count(u) from Utilisateur u where u.supprime = false and u.actif = false");
        long verrouilles = compter("select count(u) from Utilisateur u where u.supprime = false and u.verrouilleJusqua > :d", maintenant);
        long sessions = compter("select count(s) from UserSession s where s.revoque = false and s.expireLe > :d", maintenant);

        long[] connexions = new long[30], echecs = new long[30], heures = new long[24];
        long connJour = 0, echecJour = 0;
        for (Object[] r : lignes("select j.dateEvenement, j.typeEvenement from JournalConnexion j where j.dateEvenement >= :d and j.typeEvenement in :t",
                depuis30, List.of(TypeEvenementConnexion.CONNEXION, TypeEvenementConnexion.ECHEC))) {
            LocalDateTime d = (LocalDateTime) r[0];
            int i = (int) Duration.between(depuis30, d).toDays();
            boolean ok = r[1] == TypeEvenementConnexion.CONNEXION;
            if (i >= 0 && i < 30) { if (ok) connexions[i]++; else echecs[i]++; }
            if (ok) heures[d.getHour()]++;
            if (!d.isBefore(jour)) { if (ok) connJour++; else echecJour++; }
        }
        long actionsJour = compter("select count(a) from JournalAudit a where a.dateAction >= :d", jour);
        List<Object[]> actions = lignes("select a.action, count(a) from JournalAudit a where a.dateAction >= :d group by a.action order by count(a) desc", depuis30);
        List<Object[]> agents = top("select a.username, count(a) from JournalAudit a where a.dateAction >= :d group by a.username order by count(a) desc", 10, depuis30);
        List<Object[]> roles = lignes("select u.role.libelle, count(u) from Utilisateur u where u.supprime = false group by u.role.libelle order by count(u) desc");
        List<Object[]> derniersEchecs = top("select j.dateEvenement, j.username, j.adresseIp, j.motif from JournalConnexion j where j.typeEvenement = :t order by j.dateEvenement desc", 8, TypeEvenementConnexion.ECHEC);
        long totalConn = Arrays.stream(connexions).sum();
        long totalEchecs = Arrays.stream(echecs).sum();

        List<Kpi> kpis = List.of(
                new Kpi("Agents actifs", nombre(actifs), inactifs + " compte(s) désactivé(s)", "people", "bleu", null, List.of()),
                new Kpi("Sessions ouvertes", nombre(sessions), "jetons en cours de validité", "pc-display", "vert", null, List.of()),
                kpi("Connexions aujourd'hui", nombre(connJour), totalConn + " sur 30 jours", "box-arrow-in-right", "marine", derniers12(connexions)),
                kpi("Échecs aujourd'hui", nombre(echecJour), pourcent(totalEchecs, totalConn + totalEchecs) + " d'échecs sur 30 j", "shield-exclamation", echecJour > 0 ? "rouge" : "vert", derniers12(echecs)),
                new Kpi("Comptes verrouillés", nombre(verrouilles), verrouilles == 0 ? "aucun blocage" : "après trop d'échecs", "lock", verrouilles == 0 ? "vert" : "rouge", null, List.of()),
                new Kpi("Actions aujourd'hui", nombre(actionsJour), "inscrites au journal d'audit", "journal-check", "violet", null, List.of()),
                new Kpi("Agents actifs (30 j)", nombre(agents.size()), agents.isEmpty() ? "—" : "le plus actif : " + agents.get(0)[0], "person-lines-fill", "cyan", null, List.of()),
                new Kpi("Heure de pointe", pointe(heures), "connexions les plus fréquentes", "clock", "orange", null, List.of()));

        List<String> jours30 = new ArrayList<>();
        for (int i = 0; i < 30; i++) jours30.add(depuis30.plusDays(i).format(JJ_MM));
        List<String> h = new ArrayList<>();
        for (int i = 0; i < 24; i++) h.add(i + " h");

        List<Graphe> graphes = List.of(
                new Graphe("sec-connexions", "Connexions sur 30 jours", "Réussies et échouées", "graph-up", "aire", 2,
                        jours30, List.of(serie("Connexions", connexions, "#059669"), serie("Échecs", echecs, "#e11d48"))),
                new Graphe("sec-roles", "Agents par rôle", null, "person-vcard", "anneau", 1,
                        colonne(roles, 0), List.of(new Serie("Agents", nombres(roles), null))),
                new Graphe("sec-heures", "Heures de connexion", "Répartition sur 30 jours", "clock", "barre", 2,
                        h, List.of(serie("Connexions", heures, "#2563eb"))),
                new Graphe("sec-actions", "Nature des actions", "30 derniers jours", "list-check", "polaire", 1,
                        actions.stream().map(r -> ACTIONS.getOrDefault(((ActionAudit) r[0]).name(), ((ActionAudit) r[0]).name())).toList(),
                        List.of(new Serie("Actions", nombres(actions), null))),
                new Graphe("sec-agents", "Agents les plus actifs", "Actions sur 30 jours", "trophy", "barre-h", 3,
                        colonne(agents, 0), List.of(new Serie("Actions", nombres(agents), "#7c3aed"))));

        List<Tableau> tableaux = List.of(new Tableau("Dernières tentatives échouées", "shield-x",
                List.of("Date", "Identifiant", "Adresse IP", "Motif"),
                derniersEchecs.stream().map(r -> List.of(((LocalDateTime) r[0]).format(DATE_HEURE), texte(r[1]), texte(r[2]), texte(r[3]))).toList(),
                "Aucune tentative échouée"));
        return new Dashboard("SECURITE", "Sécurité et activité", LocalDateTime.now(), kpis, graphes, tableaux);
    }

    // =====================================================================
    //  Outils
    // =====================================================================
    private long compter(String jpql, Object... params) {
        TypedQuery<Long> q = em.createQuery(jpql, Long.class);
        lier(q, jpql, params);
        Long v = q.getSingleResult();
        return v == null ? 0 : v;
    }

    private List<Object[]> lignes(String jpql, Object... params) {
        TypedQuery<Object[]> q = em.createQuery(jpql, Object[].class);
        lier(q, jpql, params);
        return q.getResultList();
    }

    private List<Object[]> top(String jpql, int n, Object... params) {
        TypedQuery<Object[]> q = em.createQuery(jpql, Object[].class);
        lier(q, jpql, params);
        return q.setMaxResults(n).getResultList();
    }

    private List<Object> valeurs(String jpql, Object... params) {
        TypedQuery<Object> q = em.createQuery(jpql, Object.class);
        lier(q, jpql, params);
        return q.getResultList();
    }

    private List<LocalDateTime> dates(String jpql, LocalDateTime depuis) {
        return valeurs(jpql, depuis).stream().map(o -> (LocalDateTime) o).toList();
    }

    /** Lie les paramètres dans l'ordre où ils apparaissent (:d, :s, :t, :j). */
    private static void lier(TypedQuery<?> q, String jpql, Object... params) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(":([a-z])\\b").matcher(jpql);
        List<String> noms = new ArrayList<>();
        while (m.find()) if (!noms.contains(m.group(1))) noms.add(m.group(1));
        for (int i = 0; i < noms.size() && i < params.length; i++) q.setParameter(noms.get(i), params[i]);
    }

    private static LocalDateTime debut12Mois() {
        return YearMonth.now().minusMonths(11).atDay(1).atStartOfDay();
    }

    private static int indexMois(LocalDateTime d) {
        if (d == null) return -1;
        YearMonth debut = YearMonth.now().minusMonths(11);
        long i = java.time.temporal.ChronoUnit.MONTHS.between(debut, YearMonth.from(d));
        return i < 0 || i > 11 ? -1 : (int) i;
    }

    private static long[] parMois(List<LocalDateTime> dates) {
        long[] v = new long[12];
        dates.forEach(d -> { int i = indexMois(d); if (i >= 0) v[i]++; });
        return v;
    }

    private static List<String> moisEtiquettes() {
        YearMonth debut = YearMonth.now().minusMonths(11);
        List<String> l = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            YearMonth ym = debut.plusMonths(i);
            l.add(MOIS[ym.getMonthValue() - 1] + " " + String.valueOf(ym.getYear()).substring(2));
        }
        return l;
    }

    private static Map<String, Long> map(List<Object[]> l) {
        Map<String, Long> m = new LinkedHashMap<>();
        l.forEach(r -> m.put(r[0] == null ? "?" : (r[0] instanceof Enum<?> e ? e.name() : r[0].toString()), ((Number) r[1]).longValue()));
        return m;
    }

    private static List<String> colonne(List<Object[]> l, int i) {
        return l.stream().map(r -> r[i] == null ? "—" : r[i].toString()).toList();
    }

    private static List<Number> nombres(List<Object[]> l) {
        return l.stream().map(r -> (Number) r[r.length - 1]).toList();
    }

    private static Serie serie(String nom, long[] v, String couleur) {
        return new Serie(nom, Arrays.stream(v).mapToObj(x -> (Number) x).toList(), couleur);
    }

    /** Indicateur avec mini-courbe et tendance (dernier mois / mois précédent). */
    private static Kpi kpi(String libelle, String valeur, String detail, String icone, String ton, long[] historique) {
        if (historique == null) return new Kpi(libelle, valeur, detail, icone, ton, null, List.of());
        int n = historique.length;
        Double tendance = null;
        if (n >= 2 && historique[n - 2] > 0) tendance = Math.round((historique[n - 1] - historique[n - 2]) * 1000.0 / historique[n - 2]) / 10.0;
        else if (n >= 2 && historique[n - 1] > 0) tendance = 100.0;
        return new Kpi(libelle, valeur, detail, icone, ton, tendance, Arrays.stream(historique).boxed().toList());
    }

    private static long[] derniers12(long[] v) {
        return Arrays.copyOfRange(v, Math.max(0, v.length - 12), v.length);
    }

    private static String pointe(long[] heures) {
        int max = 0;
        for (int i = 1; i < heures.length; i++) if (heures[i] > heures[max]) max = i;
        return heures[max] == 0 ? "—" : max + " h – " + (max + 1) + " h";
    }

    private static String nombre(long v) {
        return NumberFormat.getIntegerInstance(Locale.FRANCE).format(v);
    }

    private static String pourcent(long v, long total) {
        return total == 0 ? "0 %" : String.format(Locale.FRANCE, "%.0f %%", v * 100.0 / total);
    }

    private static String hectares(BigDecimal m2) {
        double ha = m2.doubleValue() / 10000.0;
        return ha >= 1 ? String.format(Locale.FRANCE, "%.2f ha", ha) : String.format(Locale.FRANCE, "%.0f a", m2.doubleValue() / 100.0);
    }

    private static String texte(Object o) {
        return o == null ? "—" : o.toString();
    }
}
