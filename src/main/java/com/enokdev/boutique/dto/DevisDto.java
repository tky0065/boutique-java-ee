package com.enokdev.boutique.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.List;

/**
 * Données de saisie d'un devis (issue #16 — F10). Lié au formulaire de création.
 *
 * <p>Pas de bloc « règlement » ici, contrairement à {@link VenteDto} : un devis
 * n'encaisse rien. Le règlement (comptant / partiel / crédit) est saisi au
 * moment de la transformation en facture.</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DevisDto {
    private Long id;
    private String nomClient;
    /** Client enregistré rattaché (optionnel) — annuaire issue #7. */
    private Long clientId;
    /**
     * Date de validité du devis (facultative). Liée à un {@code <input
     * type="date">} qui envoie {@code yyyy-MM-dd} : le format ISO est imposé
     * explicitement, sinon le binding échouerait dans la locale fr (même raison
     * que {@code HistoriqueController}).
     */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateExpiration;
    private Long utilisateurId;
    private List<LigneDevisDto> lignesDevis;
}
