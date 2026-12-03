package bi.gov.titres.dto.request;

import bi.gov.titres.dto.commun.BorneDto;
import bi.gov.titres.dto.commun.ConstructionDto;
import bi.gov.titres.dto.commun.ProprietaireDto;
import bi.gov.titres.entity.enums.EtatTitreRemplace;
import bi.gov.titres.entity.enums.NatureTitre;
import bi.gov.titres.entity.enums.TypeTitre;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record TitreRequest(
        TypeTitre typeTitre,
        // Nature du dossier
        @NotNull(message = "Indiquez si le requérant a déjà un titre ou s'il s'agit d'une première délivrance") NatureTitre nature,
        @Size(max = 40) String remplaceNumero,
        @Size(max = 30) String remplaceVolume,
        @Size(max = 20) String remplaceFolio,
        LocalDate remplaceDate,
        EtatTitreRemplace remplaceEtat,
        // Livre foncier
        @NotNull(message = "La commune est obligatoire") Long communeId,
        @Size(max = 100) String zone,
        @NotBlank(message = "La localité (lieu-dit) est obligatoire") @Size(max = 150) String localite,
        @NotBlank(message = "Le volume est obligatoire") @Size(max = 30) String volume,
        @NotBlank(message = "Le folio est obligatoire") @Size(max = 20) String folio,
        @NotBlank(message = "Le n° cadastral est obligatoire") @Size(max = 40) String numeroCadastral,
        // Acte d'origine
        @NotBlank(message = "Le type d'acte est obligatoire") String typeActe,
        LocalDate acteDate,
        @Size(max = 400) String acteAutorite,
        @Size(max = 30) String ancienTitreVolume,
        @Size(max = 20) String ancienTitreFolio,
        @Size(max = 100) String notaireLieu,
        LocalDate dateReception,
        @Size(max = 40) String ordreGeneral,
        @Size(max = 40) String ordreSpecial,
        String texteActeLibre,
        // Immeuble
        @NotBlank(message = "L'usage de la parcelle est obligatoire") @Size(max = 100) String usageParcelle,
        @Size(max = 200) String contiguNord,
        @Size(max = 200) String contiguEst,
        @Size(max = 200) String contiguSud,
        @Size(max = 200) String contiguOuest,
        @Size(max = 1000) String texteContiguite,
        @Size(max = 1000) String descriptionConstructions,
        // PV
        @NotBlank(message = "Le numéro du PV est obligatoire") @Size(max = 40) String numeroPv,
        @NotNull(message = "La date du PV est obligatoire") LocalDate datePv,
        @Size(max = 150) String geometre,
        BigDecimal superficieOfficielleM2,
        Integer echelleCroquis,
        Boolean afficherLongueurs,
        Boolean afficherNumerosBornes,
        // Délivrance
        @NotBlank(message = "Le lieu de délivrance est obligatoire") @Size(max = 100) String lieuDelivrance,
        @NotNull(message = "La date de délivrance est obligatoire") LocalDate dateDelivrance,
        @Size(max = 150) String conservateurNom,
        // Verso
        Boolean inclureAnnotation,
        @Size(max = 60) String quittanceNumero,
        LocalDate quittanceDate,
        String annotationsSupplementaires,
        String observations,
        // Collections
        @NotEmpty(message = "Au moins un propriétaire est obligatoire") @Valid List<ProprietaireDto> proprietaires,
        @NotNull @Size(min = 3, message = "Au moins 3 bornes sont nécessaires pour le croquis") @Valid List<BorneDto> bornes,
        @Valid List<ConstructionDto> constructions,
        /** Version pour le contrôle des modifications concurrentes (modification uniquement) */
        Long version) {
}
