package com.enokdev.boutique.service;

import com.enokdev.boutique.dto.SavResultatDto;
import com.enokdev.boutique.model.Client;
import com.enokdev.boutique.model.LigneVente;
import com.enokdev.boutique.model.Produit;
import com.enokdev.boutique.model.Vente;
import com.enokdev.boutique.repository.LigneVenteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service après-vente (issue #17 — F2) : retrouve une vente à partir d'un
 * numéro de série et indique si la garantie court encore.
 *
 * <p>La logique de garantie elle-même est pure et testée séparément
 * ({@link GarantieCalculator}) ; ce service fait la jointure entre le dépôt et
 * cette logique, en datant la garantie au moment de la recherche.</p>
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class SavService {

    private static final DateTimeFormatter FORMAT_DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FORMAT_JOUR =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final LigneVenteRepository ligneVenteRepository;

    /**
     * Recherche SAV par numéro de série. L'état de la garantie est calculé par
     * rapport à {@code maintenant} (injecté pour la testabilité).
     *
     * @return la liste des résultats (vide si aucun numéro ne correspond).
     */
    public List<SavResultatDto> rechercher(String numeroSerie, LocalDateTime maintenant) {
        return ligneVenteRepository.findByNumeroSerie(numeroSerie).stream()
                .map(ligne -> construire(ligne, numeroSerie, maintenant))
                .collect(Collectors.toList());
    }

    /** Recherche SAV datée à l'instant courant. */
    public List<SavResultatDto> rechercher(String numeroSerie) {
        return rechercher(numeroSerie, LocalDateTime.now());
    }

    private SavResultatDto construire(LigneVente ligne, String numeroSerieRecherche,
                                      LocalDateTime maintenant) {
        Vente vente = ligne.getVente();
        Produit produit = ligne.getProduit();
        Integer dureeGarantieMois = produit != null ? produit.getDureeGarantieMois() : null;
        LocalDateTime dateVente = vente != null ? vente.getDateVente() : null;
        LocalDateTime expiration = GarantieCalculator.dateExpiration(dateVente, dureeGarantieMois);

        Client client = vente != null ? vente.getClient() : null;

        return SavResultatDto.builder()
                .numeroSerie(numeroSerieCorrespondant(ligne, numeroSerieRecherche))
                .venteId(vente != null ? vente.getId() : null)
                .numeroFacture(vente != null ? vente.getNumeroFacture() : null)
                .dateVenteFormatted(dateVente != null ? dateVente.format(FORMAT_DATE) : "")
                .nomClient(vente != null ? vente.getNomClient() : null)
                .clientTelephone(client != null ? client.getTelephone() : null)
                .produitNom(produit != null ? produit.getNom() : null)
                .prixUnitaire(ligne.getPrixUnitaire())
                .dureeGarantieMois(dureeGarantieMois)
                .aGarantie(GarantieCalculator.aUneGarantie(dureeGarantieMois))
                .dateExpirationFormatted(expiration != null ? expiration.format(FORMAT_JOUR) : "")
                .sousGarantie(GarantieCalculator.estSousGarantie(dateVente, dureeGarantieMois, maintenant))
                .build();
    }

    /**
     * Renvoie le numéro de série de la ligne qui correspond (insensible à la
     * casse) au terme recherché, afin d'afficher la casse réellement enregistrée ;
     * repli sur le terme recherché si introuvable.
     */
    private String numeroSerieCorrespondant(LigneVente ligne, String recherche) {
        String cible = recherche != null ? recherche.trim() : "";
        if (ligne.getNumerosSerie() != null) {
            for (String ns : ligne.getNumerosSerie()) {
                if (ns != null && ns.trim().equalsIgnoreCase(cible)) {
                    return ns;
                }
            }
        }
        return cible;
    }
}
