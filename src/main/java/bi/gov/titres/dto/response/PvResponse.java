package bi.gov.titres.dto.response;

import bi.gov.titres.dto.commun.SommetDto;
import bi.gov.titres.entity.enums.MilieuCadastral;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record PvResponse(
        Long id, String numeroPv,
        Long provinceId, String provinceNom, Long communeId, String communeNom, String numeroCadastralCommune,
        String libelleCommune, MilieuCadastral milieu, String milieuLibelle, Long secteurId, String secteurCode,
        String secteurLibelle, Long zoneId, String zoneNom, Long localiteId, String localiteNom,
        LocalDate dateBornage, String geometreNom, String geometreCadastre, String demandeur, String situationParcelle,
        String contiguites, String numeroCadastral, String volume, String folio, String morcellementNumero,
        String morcellementVolume, String morcellementFolio, String constructions, String instruments,
        String certificatVolume, String certificatFolio, String chefServiceNom, LocalDate chefServiceDate,
        String cadastreNumero, LocalDate cadastreDate, String directeurNom,
        String angleUnite, String descriptionCotes, String tenantsAboutissants,
        Integer superficieHa, Integer superficieA, Integer superficieCa, String superficiePct, String superficieLettres,
        String superficie, BigDecimal superficieM2,
        String observationsBornage, String observationsAutres, String bornesPlacees, String bornesExistantes,
        String impossibiliteSommet, String impossibiliteCause, String reperageSommet, String dresseLieu,
        LocalDate dresseDate, String proprietaireSignataire, Integer echelleCroquis, String observations,
        List<SommetDto> sommets, boolean aCroquisImage, String croquisImageNom, DocumentInfo document,
        LocalDateTime creeLe, String creePar, LocalDateTime modifieLe, String modifiePar) {
}
