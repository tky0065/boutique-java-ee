package com.enokdev.boutique.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Devis (issue #16 — F10) : proposition de prix remise au client avant la
 * vente, <strong>sans effet sur le stock ni sur la comptabilité</strong> tant
 * qu'elle n'est pas transformée en facture (cf. GLOSSARY : « Devis »).
 *
 * <p>Un devis est volontairement <em>distinct</em> d'une {@link Vente} : sa
 * création ne décrémente pas le stock et ne consomme aucun numéro de facture.
 * La transformation (un clic) rejoue le vrai parcours de vente
 * ({@code VenteService.save}) qui, lui, décrémente le stock et attribue le
 * numéro FAC (issue #6). Le devis conserve alors un lien vers la facture
 * produite ({@link #numeroFacture} / {@link #venteId}) et passe à
 * {@link StatutDevis#TRANSFORME}.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Builder
@Table(name = "devis")
public class Devis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "date_devis", nullable = false)
    private LocalDateTime dateDevis;

    /**
     * Date de validité du devis. Au-delà, un devis non transformé est considéré
     * {@link StatutDevis#EXPIRE} (statut dérivé, non stocké). Nullable : un
     * devis sans échéance reste indéfiniment « en cours ».
     */
    @Column(name = "date_expiration")
    private LocalDate dateExpiration;

    /**
     * Nom du client au moment du devis (instantané dénormalisé), à l'image de
     * {@link Vente#getNomClient()} : sert à l'impression et aux clients de
     * passage sans fiche.
     */
    @Column(name = "nom_client", nullable = false)
    private String nomClient;

    /** Client enregistré rattaché (optionnel) — annuaire issue #7. */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "client_id")
    private Client client;

    @Column(name = "montant_total", nullable = false)
    private BigDecimal montantTotal;

    /**
     * Statut stocké : {@link StatutDevis#EN_COURS} à la création,
     * {@link StatutDevis#TRANSFORME} après transformation. L'état
     * {@link StatutDevis#EXPIRE} n'est jamais stocké : il est dérivé de
     * {@link #dateExpiration} par {@link com.enokdev.boutique.service.DevisCalculator}.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false)
    private StatutDevis statut;

    /**
     * Numéro de la facture issue de la transformation (format FAC-AAAA-NNNNN),
     * {@code null} tant que le devis n'est pas transformé.
     */
    @Column(name = "numero_facture", length = 20)
    private String numeroFacture;

    /**
     * Identifiant technique de la {@link Vente} créée lors de la transformation,
     * {@code null} tant que le devis n'est pas transformé. Permet de rebondir
     * vers la facture depuis le devis.
     */
    @Column(name = "vente_id")
    private Long venteId;

    @ManyToOne
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Utilisateur utilisateur;

    @OneToMany(mappedBy = "devis", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<LigneDevis> lignesDevis = new ArrayList<>();

    public void addLigneDevis(LigneDevis ligne) {
        lignesDevis.add(ligne);
        ligne.setDevis(this);
    }

    public void removeLigneDevis(LigneDevis ligne) {
        lignesDevis.remove(ligne);
        ligne.setDevis(null);
    }
}
