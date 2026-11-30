package com.enokdev.boutique.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Builder
@Table(name = "ventes")
public class Vente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "date_vente", nullable = false)
    private LocalDateTime dateVente;

    /**
     * Numéro de facture au format {@code FAC-AAAA-NNNNN} (issue #6 — F4).
     * Attribué atomiquement à la validation de la vente, indépendant de
     * l'identifiant technique. Unique ; nullable pour les ventes antérieures
     * à l'introduction de la numérotation.
     */
    @Column(name = "numero_facture", unique = true, length = 20)
    private String numeroFacture;

    /**
     * Nom du client au moment de la vente (instantané dénormalisé).
     * Conservé même après l'introduction de l'entité {@link Client} (issue #7) :
     * sert aux tickets, aux ventes anciennes et aux clients de passage sans fiche.
     */
    @Column(name = "nom_client", nullable = false)
    private String nomClient;

    /**
     * Client enregistré rattaché à la vente (issue #7 — F7).
     * Nullable : une vente de passage reste valide sans fiche client.
     */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "client_id")
    private Client client;

    @Column(name = "montant_total", nullable = false)
    private BigDecimal montantTotal;

    /**
     * Montant déjà encaissé pour cette vente (somme des {@link Paiement}) —
     * issue #15 (F8). Maintenu de façon incrémentale par le service. Nullable
     * en base pour l'auto-DDL sur les ventes antérieures à F8 (backfill au
     * démarrage), mais toujours renseigné pour une vente créée depuis F8.
     */
    @Column(name = "montant_paye")
    private BigDecimal montantPaye;

    /**
     * Statut de règlement (Payée / Partielle / Crédit) — issue #15 (F8).
     * Déduit du total et du montant payé via {@code PaiementCalculator}.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "statut")
    private StatutVente statut;

    @ManyToOne
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Utilisateur utilisateur;

    @OneToMany(mappedBy = "vente", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LigneVente> lignesVente = new ArrayList<>();

    public void addLigneVente(LigneVente ligne) {
        lignesVente.add(ligne);
        ligne.setVente(this);
    }

    public void removeLigneVente(LigneVente ligne) {
        lignesVente.remove(ligne);
        ligne.setVente(null);
    }
}
