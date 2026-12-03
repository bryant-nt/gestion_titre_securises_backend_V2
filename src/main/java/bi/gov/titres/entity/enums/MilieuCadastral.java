package bi.gov.titres.entity.enums;

/** Type de milieu utilisé pour classer les PV d'arpentage et de bornage dans une commune. */
public enum MilieuCadastral {
    URBAIN("Milieu urbain / loti", "Division", "Classement par divisions A, B, C, D…"),
    RURAL("Milieu rural", "Code", "Classement par codes configurables"),
    CENTRE_RURAL("Centre rural", "Centre", "Selon le classement défini"),
    CENTRE_NEGOCE("Centre de négoce", "Centre", "Selon le classement défini");

    private final String libelle;
    private final String libelleClassement;
    private final String description;

    MilieuCadastral(String libelle, String libelleClassement, String description) {
        this.libelle = libelle;
        this.libelleClassement = libelleClassement;
        this.description = description;
    }

    public String getLibelle() { return libelle; }

    public String getLibelleClassement() { return libelleClassement; }

    public String getDescription() { return description; }
}
