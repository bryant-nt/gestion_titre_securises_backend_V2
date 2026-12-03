package bi.gov.titres.dto.response;

import bi.gov.titres.dto.commun.BorneDto;
import bi.gov.titres.dto.commun.ConstructionDto;
import bi.gov.titres.dto.commun.ProprietaireDto;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record TitreResponse(
        Long id, String numeroDossier, String typeTitre, String modele, String statut, String statutLibelle,
        String nature, String natureLibelle, String remplaceNumero, String remplaceVolume, String remplaceFolio,
        LocalDate remplaceDate, String remplaceEtat, String remplaceEtatLibelle,
        Long communeId, String communeNom, String provinceNom, String zone, String localite, String volume, String folio,
        String numeroCadastral,
        String typeActe, LocalDate acteDate, String acteAutorite, String ancienTitreVolume, String ancienTitreFolio,
        String notaireLieu, LocalDate dateReception, String ordreGeneral, String ordreSpecial, String texteActeLibre,
        String usageParcelle, String contiguNord, String contiguEst, String contiguSud, String contiguOuest,
        String texteContiguite, String descriptionConstructions,
        String numeroPv, LocalDate datePv, String geometre, BigDecimal superficieCalculeeM2,
        BigDecimal superficieOfficielleM2, BigDecimal superficieRetenueM2, String superficieLettres,
        String superficieChiffres, Integer echelleCroquis, boolean afficherLongueurs, boolean afficherNumerosBornes,
        boolean croquisImage, String croquisImageNom,
        String lieuDelivrance, LocalDate dateDelivrance, String dateDelivranceLettres, String conservateurNom,
        boolean inclureAnnotation, String quittanceNumero, LocalDate quittanceDate, String annotationsSupplementaires,
        String observations, String motifRejet,
        String soumisPar, LocalDateTime soumisLe, String verifiePar, LocalDateTime verifieLe, String validePar,
        LocalDateTime valideLe, boolean imprime, int nombreImpressions, LocalDateTime derniereImpressionLe,
        Long version, LocalDateTime creeLe, String creePar, LocalDateTime modifieLe, String modifiePar,
        List<ProprietaireDto> proprietaires, List<BorneDto> bornes, List<ConstructionDto> constructions,
        Actions actions) {

    /** Ce que l'utilisateur connecté peut faire sur ce titre (pilote les boutons de l'interface). */
    /** imprimer / demanderReimpression... concernent l'ORIGINAL (papier sécurisé) ; *Duplicata le DUPLICATA (papier simple). */
    public record Actions(boolean modifier, boolean supprimer, boolean soumettre, boolean verifier, boolean valider,
                          boolean rejeter, boolean imprimer, boolean demanderReimpression, boolean reimpressionAutorisee,
                          boolean demandeEnAttente, String raisonImpressionBloquee,
                          boolean imprimerDuplicata, boolean duplicataImprime, boolean demanderReimpressionDuplicata,
                          boolean reimpressionDuplicataAutorisee, boolean demandeDuplicataEnAttente, String raisonDuplicataBloque) {
    }
}
