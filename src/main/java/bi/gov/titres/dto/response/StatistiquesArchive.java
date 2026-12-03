package bi.gov.titres.dto.response;

public record StatistiquesArchive(long dossiers, long enPlace, long nonClasses, long sortis, long enRetard, long pieces,
                           long blocs, long magasins, long etageres, long classeurs, long capacite,
                           /** Duplicatas et fiches encore à ranger, par type. */
                           java.util.Map<String, Long> elementsNonClasses) {
}
