package bi.gov.titres.dto.pv;

import bi.gov.titres.entity.enums.MilieuCadastral;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Objets échangés par l'API du module « Archives cadastrales » (PV d'arpentage et de bornage). */
public final class PvDto {

    private PvDto() {
    }

    // =====================================================================
    //  Consultation : province › commune › milieu › division / code / centre
    // =====================================================================
    public record MilieuInfo(MilieuCadastral code, String libelle, String libelleClassement, String description) {
    }

    public record ProvinceResume(Long id, String code, String nom, long communes, long nombrePv) {
    }

    public record CommuneResume(Long id, String code, String nom, String numeroCadastral, String libelleCadastral,
                                boolean actif, Long provinceId, String provinceNom, long nombrePv,
                                Map<MilieuCadastral, Long> parMilieu) {
    }

    public record Statistiques(long totalPv, List<ProvinceResume> provinces, List<MilieuInfo> milieux) {
    }

    public record NumeroCadastralRequest(@Size(max = 10) String numeroCadastral) {
    }

    // =====================================================================
    //  Paramétrage : divisions / codes / centres, localités
    // =====================================================================
    public record SecteurRequest(@NotNull Long communeId, @NotNull MilieuCadastral milieu,
                                 @NotBlank @Size(max = 30) String code, @Size(max = 150) String libelle,
                                 @Size(max = 500) String description, Integer ordre, Boolean actif) {
    }

    public record SecteurResponse(Long id, Long communeId, String communeNom, MilieuCadastral milieu, String milieuLibelle,
                                  String code, String libelle, String description, int ordre, boolean actif, long nombrePv) {
    }

    /** Crée d'un coup les divisions A, B, C… (milieu urbain) ou une série de codes. */
    public record SerieSecteursRequest(@NotNull Long communeId, @NotNull MilieuCadastral milieu,
                                       @NotNull List<@NotBlank @Size(max = 30) String> codes) {
    }

    public record LocaliteRequest(@NotNull Long communeId, Long zoneId, @NotBlank @Size(max = 150) String nom, Boolean actif) {
    }

    public record LocaliteResponse(Long id, Long communeId, String communeNom, Long zoneId, String zoneNom, String nom,
                                   boolean actif, long nombrePv) {
    }

    // =====================================================================
    //  PV d'arpentage et de bornage
    // =====================================================================
    public record SommetDto(Long id, @NotBlank @Size(max = 10) String numero, @Size(max = 100) String description,
                            BigDecimal longueur, BigDecimal angle, BigDecimal x, BigDecimal y,
                            @Size(max = 150) String voisin) {
    }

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

    public record PvListItem(Long id, String numeroPv, String numeroCadastral, String demandeur, String situationParcelle,
                             Long provinceId, String provinceNom, Long communeId, String communeNom, String libelleCommune,
                             MilieuCadastral milieu, String milieuLibelle, Long secteurId, String secteurCode,
                             String secteurLibelle, String localiteNom, String zoneNom, LocalDate dateBornage,
                             String superficie, String geometreNom, boolean aDocument, boolean aCroquis,
                             LocalDateTime creeLe) {
    }

    public record DocumentInfo(String nom, String contentType, Long taille, String lien, String checksumSha256,
                               int pages, LocalDateTime ajouteLe, String ajoutePar) {
    }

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
}
