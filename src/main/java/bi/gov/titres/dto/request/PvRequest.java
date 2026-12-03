package bi.gov.titres.dto.request;

import bi.gov.titres.dto.commun.SommetDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record PvRequest(
        @NotBlank(message = "Le n° du PV est obligatoire") @Size(max = 30) String numeroPv,
        @NotNull(message = "La commune est obligatoire") Long communeId,
        @NotNull(message = "La division / le code / le centre est obligatoire") Long secteurId,
        Long zoneId,
        Long localiteId,
        LocalDate dateBornage,
        @Size(max = 150) String geometreNom,
        @Size(max = 60) String geometreCadastre,
        @Size(max = 255) String demandeur,
        @Size(max = 255) String situationParcelle,
        String contiguites,
        @Size(max = 40) String numeroCadastral,
        @Size(max = 30) String volume,
        @Size(max = 20) String folio,
        @Size(max = 40) String morcellementNumero,
        @Size(max = 30) String morcellementVolume,
        @Size(max = 20) String morcellementFolio,
        String constructions,
        @Size(max = 255) String instruments,
        @Size(max = 30) String certificatVolume,
        @Size(max = 20) String certificatFolio,
        @Size(max = 150) String chefServiceNom,
        LocalDate chefServiceDate,
        @Size(max = 40) String cadastreNumero,
        LocalDate cadastreDate,
        @Size(max = 150) String directeurNom,
        String angleUnite,
        @Size(max = 255) String descriptionCotes,
        @Size(max = 255) String tenantsAboutissants,
        Integer superficieHa,
        Integer superficieA,
        Integer superficieCa,
        @Size(max = 10) String superficiePct,
        @Size(max = 255) String superficieLettres,
        String observationsBornage,
        String observationsAutres,
        @Size(max = 100) String bornesPlacees,
        @Size(max = 100) String bornesExistantes,
        @Size(max = 100) String impossibiliteSommet,
        @Size(max = 255) String impossibiliteCause,
        @Size(max = 100) String reperageSommet,
        @Size(max = 150) String dresseLieu,
        LocalDate dresseDate,
        @Size(max = 150) String proprietaireSignataire,
        Integer echelleCroquis,
        String observations,
        List<@Valid SommetDto> sommets) {
}
