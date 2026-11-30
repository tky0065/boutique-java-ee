package com.enokdev.boutique.model;

/**
 * Statut d'un {@link Devis} (issue #16 — F10).
 *
 * <ul>
 *   <li>{@link #EN_COURS} : devis émis, encore valide, non transformé.</li>
 *   <li>{@link #TRANSFORME} : devis converti en facture (une {@link Vente}
 *       numérotée a été créée, le stock a été décrémenté). État définitif.</li>
 *   <li>{@link #EXPIRE} : devis dont la date de validité est dépassée sans
 *       transformation. Statut <em>dérivé</em> de la date d'expiration (il
 *       n'est pas stocké) : un devis {@link #EN_COURS} devient {@code EXPIRE}
 *       une fois sa date de validité passée — voir
 *       {@link com.enokdev.boutique.service.DevisCalculator#statutEffectif}.</li>
 * </ul>
 */
public enum StatutDevis {
    EN_COURS("En cours"),
    TRANSFORME("Transformé"),
    EXPIRE("Expiré");

    private final String libelle;

    StatutDevis(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
