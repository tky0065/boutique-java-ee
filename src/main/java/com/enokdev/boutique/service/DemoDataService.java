package com.enokdev.boutique.service;

import com.enokdev.boutique.model.*;
import com.enokdev.boutique.model.DemoDataMarker.TypeEntite;
import com.enokdev.boutique.repository.*;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Jeu de données de démonstration (issue #19 — F14) : chargement idempotent et
 * effacement chirurgical, pilotés par la bascule {@code BOUTIQUE_DEMO_DATA}.
 *
 * <p>Chaque ligne semée est tracée dans {@link DemoDataMarker} ; l'effacement ne
 * supprime que ces lignes (jamais les vraies données saisies par l'utilisateur)
 * et laisse la base propre pour la mise en production.</p>
 */
@Service
@Transactional
@RequiredArgsConstructor
public class DemoDataService {

    private static final Logger log = LogManager.getLogger(DemoDataService.class);

    /** Identifiant de connexion du compte de démonstration. */
    public static final String IDENTIFIANT_DEMO = "demo";

    /** Matricule (unique) du compte de démonstration. */
    public static final String MATRICULE_DEMO = "DEMO-001";

    /** Nom de la bascule, rappelé dans les journaux (cf. {@code DemoDataToggle}). */
    private static final String DEMO_ENV_RAPPEL = "BOUTIQUE_DEMO_DATA";

    private final UtilisateurRepository utilisateurRepository;
    private final ProduitRepository produitRepository;
    private final ClientRepository clientRepository;
    private final LivraisonRepository livraisonRepository;
    private final VenteRepository venteRepository;
    private final DevisRepository devisRepository;
    private final DemoDataMarkerRepository markerRepository;

    /** Vrai si des données de démonstration sont actuellement présentes. */
    @Transactional(readOnly = true)
    public boolean estChargee() {
        return markerRepository.count() > 0;
    }

    // --------------------------------------------------------- Chargement

    /**
     * Charge le jeu de démonstration s'il n'est pas déjà présent (idempotent).
     *
     * @return le nombre de lignes semées (0 si déjà chargé).
     */
    public int chargerDonneesDemo() {
        if (estChargee()) {
            log.info("Données de démo déjà présentes : chargement ignoré (idempotent).");
            return 0;
        }
        // Garde-fou de collision : identifiant et matricule du compte de démo
        // sont uniques. Si un vrai compte les utilise déjà, on n'insère rien
        // (évite une violation de contrainte et un rollback silencieux).
        if (utilisateurRepository.findByIdentifiant(IDENTIFIANT_DEMO).isPresent()
                || utilisateurRepository.countByNumeroMatricule(MATRICULE_DEMO) > 0) {
            log.warn("Un compte « {} » (ou le matricule {}) existe déjà : "
                    + "chargement des données de démo ignoré.", IDENTIFIANT_DEMO, MATRICULE_DEMO);
            return 0;
        }
        log.info("Chargement des données de démonstration…");
        int lignes = 0;

        Utilisateur demo = semerUtilisateurDemo();
        lignes++;

        List<Produit> produits = semerProduits();
        lignes += produits.size();

        List<Client> clients = semerClients();
        lignes += clients.size();

        lignes += semerLivraisons(demo, produits);

        lignes += semerVentes(demo, produits, clients);

        log.info("Données de démonstration chargées : {} ligne(s) semée(s).", lignes);
        log.warn("Compte de démonstration actif : identifiant « {} », rôle ADMIN, "
                + "mot de passe « demo ». À SUPPRIMER avant toute mise en production "
                + "(mettre {}=false puis redémarrer).", IDENTIFIANT_DEMO, DEMO_ENV_RAPPEL);
        return lignes;
    }

    private Utilisateur semerUtilisateurDemo() {
        Utilisateur demo = Utilisateur.builder()
                .numeroMatricule(MATRICULE_DEMO)
                .nom("Démonstration")
                .prenom("Gérant")
                .sexe(Utilisateur.Sexe.HOMME)
                .dateNaissance(LocalDate.of(1990, 1, 1))
                .identifiant(IDENTIFIANT_DEMO)
                .motDePasse(BCrypt.hashpw("demo", BCrypt.gensalt()))
                .role(Utilisateur.Role.ADMIN)
                .build();
        demo = utilisateurRepository.save(demo);
        marquer(TypeEntite.UTILISATEUR, demo.getId());
        return demo;
    }

    private List<Produit> semerProduits() {
        List<Produit> produits = new ArrayList<>();
        produits.add(produit("Riz parfumé 25 kg", "Sac de riz parfumé importé, 25 kg", 13000, 11500, 40, 10));
        produits.add(produit("Huile végétale 1 L", "Bouteille d'huile de table 1 litre", 1200, 1000, 60, 15));
        produits.add(produit("Sucre en poudre 1 kg", "Paquet de sucre blanc 1 kg", 700, 600, 80, 20));
        produits.add(produit("Lait en poudre 400 g", "Boîte de lait en poudre instantané 400 g", 2500, 2100, 35, 10));
        produits.add(produit("Savon de Marseille 300 g", "Savon de ménage 300 g", 500, 350, 100, 25));
        produits.add(produit("Café Touba 250 g", "Café Touba moulu, sachet 250 g", 1500, 1150, 25, 10));
        // Stock volontairement sous le seuil pour illustrer les alertes de stock.
        produits.add(produit("Thé vert 100 g", "Paquet de thé vert 100 g", 900, 700, 8, 10));
        produits.add(produit("Cahier 100 pages", "Cahier scolaire 100 pages, grand format", 400, 250, 50, 15));
        return produits;
    }

    private Produit produit(String nom, String description, long prixVente, long prixAchat,
                            int stock, int seuil) {
        Produit p = Produit.builder()
                .nom(nom)
                .description(description)
                .prixUnitaire(fcfa(prixVente))
                .prixAchat(fcfa(prixAchat))
                .quantiteStock(stock)
                .seuilAlerte(seuil)
                .build();
        p = produitRepository.save(p);
        marquer(TypeEntite.PRODUIT, p.getId());
        return p;
    }

    private List<Client> semerClients() {
        List<Client> clients = new ArrayList<>();
        clients.add(client("Awa Diop", "77 123 45 67", "Médina", "Dakar"));
        clients.add(client("Moussa Fall", "78 234 56 78", "Guédiawaye", "Dakar"));
        clients.add(client("Fatou Ndiaye", "76 345 67 89", "Sor", "Saint-Louis"));
        clients.add(client("Cheikh Sarr", "70 456 78 90", "Grand Yoff", "Dakar"));
        return clients;
    }

    private Client client(String nom, String telephone, String quartier, String ville) {
        Client c = Client.builder()
                .nom(nom)
                .telephone(telephone)
                .quartier(quartier)
                .ville(ville)
                .build();
        c = clientRepository.save(c);
        marquer(TypeEntite.CLIENT, c.getId());
        return c;
    }

    private int semerLivraisons(Utilisateur demo, List<Produit> produits) {
        int count = 0;
        // Livraison 1 : réassort riz + huile + sucre.
        Livraison l1 = Livraison.builder()
                .dateLivraison(LocalDateTime.now().minusDays(6).withHour(9).withMinute(30))
                .nomFournisseur("Grossiste Sandaga")
                .montantTotal(BigDecimal.ZERO)
                .utilisateur(demo)
                .lignesLivraison(new ArrayList<>())
                .build();
        ajouterLigneLivraison(l1, produits.get(0), 20, 11500);
        ajouterLigneLivraison(l1, produits.get(1), 24, 1000);
        ajouterLigneLivraison(l1, produits.get(2), 30, 600);
        count += persisterLivraison(l1);

        // Livraison 2 : réassort lait + café + savon.
        Livraison l2 = Livraison.builder()
                .dateLivraison(LocalDateTime.now().minusDays(3).withHour(11).withMinute(0))
                .nomFournisseur("Comptoir Touba Distribution")
                .montantTotal(BigDecimal.ZERO)
                .utilisateur(demo)
                .lignesLivraison(new ArrayList<>())
                .build();
        ajouterLigneLivraison(l2, produits.get(3), 12, 2100);
        ajouterLigneLivraison(l2, produits.get(5), 10, 1150);
        ajouterLigneLivraison(l2, produits.get(4), 50, 350);
        count += persisterLivraison(l2);

        return count;
    }

    private void ajouterLigneLivraison(Livraison livraison, Produit produit, int quantite, long prixAchat) {
        LigneLivraison ligne = LigneLivraison.builder()
                .livraison(livraison)
                .produit(produit)
                .quantite(quantite)
                .prixUnitaire(fcfa(prixAchat))
                .montantTotal(fcfa(prixAchat).multiply(BigDecimal.valueOf(quantite)))
                .build();
        livraison.getLignesLivraison().add(ligne);
        livraison.setMontantTotal(livraison.getMontantTotal().add(ligne.getMontantTotal()));
    }

    private int persisterLivraison(Livraison livraison) {
        Livraison enregistree = livraisonRepository.save(livraison);
        marquer(TypeEntite.LIVRAISON, enregistree.getId());
        return 1;
    }

    private int semerVentes(Utilisateur demo, List<Produit> produits, List<Client> clients) {
        int count = 0;
        // Ventes réparties sur la semaine ; certaines rattachées à un client.
        count += vente(demo, clients.get(0), LocalDateTime.now().minusDays(5).withHour(10).withMinute(15),
                ligne(produits.get(0), 1), ligne(produits.get(1), 2));
        count += vente(demo, null, LocalDateTime.now().minusDays(4).withHour(16).withMinute(40),
                ligne(produits.get(2), 3), ligne(produits.get(4), 2));
        count += vente(demo, clients.get(1), LocalDateTime.now().minusDays(3).withHour(12).withMinute(5),
                ligne(produits.get(3), 1), ligne(produits.get(5), 2));
        count += vente(demo, clients.get(2), LocalDateTime.now().minusDays(2).withHour(9).withMinute(50),
                ligne(produits.get(7), 4), ligne(produits.get(2), 1));
        count += vente(demo, null, LocalDateTime.now().minusDays(1).withHour(18).withMinute(20),
                ligne(produits.get(1), 1), ligne(produits.get(6), 1));
        // Vente « du jour » : décalée dans le passé proche pour ne jamais être
        // datée dans le futur, quelle que soit l'heure de chargement.
        count += vente(demo, clients.get(3), LocalDateTime.now().minusHours(2),
                ligne(produits.get(0), 1), ligne(produits.get(3), 1), ligne(produits.get(5), 1));
        return count;
    }

    /** Spécification légère d'une ligne de vente (produit + quantité). */
    private record LigneSpec(Produit produit, int quantite) {
    }

    private LigneSpec ligne(Produit produit, int quantite) {
        return new LigneSpec(produit, quantite);
    }

    private int vente(Utilisateur demo, Client client, LocalDateTime date, LigneSpec... lignes) {
        Vente vente = new Vente();
        vente.setDateVente(date);
        vente.setUtilisateur(demo);
        if (client != null) {
            vente.setClient(client);
            vente.setNomClient(client.getNom());
        } else {
            vente.setNomClient(VenteService.CLIENT_DE_PASSAGE);
        }

        BigDecimal total = BigDecimal.ZERO;
        for (LigneSpec spec : lignes) {
            BigDecimal prix = spec.produit().getPrixUnitaire();
            LigneVente ligne = LigneVente.builder()
                    .produit(spec.produit())
                    .quantite(spec.quantite())
                    .prixUnitaire(prix)
                    .montantTotal(prix.multiply(BigDecimal.valueOf(spec.quantite())))
                    .build();
            vente.addLigneVente(ligne);
            total = total.add(ligne.getMontantTotal());
        }
        vente.setMontantTotal(total);

        Vente enregistree = venteRepository.save(vente);
        marquer(TypeEntite.VENTE, enregistree.getId());
        return 1;
    }

    // --------------------------------------------------------- Effacement

    /**
     * Efface <strong>uniquement</strong> les lignes de démonstration tracées dans
     * le registre, dans un ordre respectant les clés étrangères. Les vraies
     * données saisies par l'utilisateur ne sont <strong>jamais</strong> touchées.
     *
     * <p>Effacement <strong>résilient</strong> : si une ligne de démo est encore
     * référencée par de vraies données (p. ex. un produit de démo vendu par une
     * vraie vente, ou le compte de démo ayant servi à saisir de vraies
     * opérations), elle est <strong>conservée</strong> et un avertissement est
     * journalisé — plutôt que de faire échouer (et annuler) tout l'effacement.
     * Son marqueur reste alors en place : {@link #estChargee()} demeure vrai et
     * un effacement ultérieur (après nettoyage des vraies données) la retentera.
     * Les marqueurs des lignes réellement supprimées sont retirés un à un.</p>
     *
     * @return le nombre de lignes de démo supprimées (0 si rien n'était chargé).
     */
    public int effacerDonneesDemo() {
        if (!estChargee()) {
            return 0;
        }
        log.info("Effacement des données de démonstration…");
        int supprimees = 0;

        // 1. Ventes de démo (les lignes de vente partent en cascade).
        for (Long id : markerRepository.findReferenceIdsByType(TypeEntite.VENTE)) {
            if (venteRepository.findById(id).map(v -> {
                venteRepository.delete(v);
                return true;
            }).orElse(false)) {
                supprimees++;
            }
            markerRepository.deleteByReference(TypeEntite.VENTE, id);
        }

        // 2. Livraisons de démo (les lignes de livraison partent en cascade).
        for (Long id : markerRepository.findReferenceIdsByType(TypeEntite.LIVRAISON)) {
            if (livraisonRepository.findById(id).map(l -> {
                livraisonRepository.delete(l);
                return true;
            }).orElse(false)) {
                supprimees++;
            }
            markerRepository.deleteByReference(TypeEntite.LIVRAISON, id);
        }

        // 3. Clients de démo : on détache d'abord toute vente (y compris réelle)
        //    qui les référencerait — l'instantané nomClient de la vente est
        //    conservé — puis on supprime la fiche.
        for (Long id : markerRepository.findReferenceIdsByType(TypeEntite.CLIENT)) {
            venteRepository.detacherClient(id);
            if (clientRepository.findById(id).isPresent()) {
                clientRepository.deleteById(id);
                supprimees++;
            }
            markerRepository.deleteByReference(TypeEntite.CLIENT, id);
        }

        // 4. Produits de démo : conservés s'ils sont encore vendus/livrés par de
        //    vraies opérations (les lignes de démo ont déjà disparu plus haut).
        for (Long id : markerRepository.findReferenceIdsByType(TypeEntite.PRODUIT)) {
            if (produitRepository.findById(id).isEmpty()) {
                markerRepository.deleteByReference(TypeEntite.PRODUIT, id);
                continue;
            }
            long references = venteRepository.countLignesByProduitId(id)
                    + livraisonRepository.countLignesByProduitId(id)
                    + devisRepository.countLignesByProduitId(id);
            if (references > 0) {
                log.warn("Produit de démo (id={}) encore référencé par {} ligne(s) de "
                        + "vraies opérations : conservé (marqueur gardé).", id, references);
                continue;
            }
            produitRepository.deleteById(id);
            markerRepository.deleteByReference(TypeEntite.PRODUIT, id);
            supprimees++;
        }

        // 5. Compte de démonstration : conservé s'il a servi à de vraies
        //    opérations (ventes/livraisons non liées à la démo).
        for (Long id : markerRepository.findReferenceIdsByType(TypeEntite.UTILISATEUR)) {
            if (utilisateurRepository.findById(id).isEmpty()) {
                markerRepository.deleteByReference(TypeEntite.UTILISATEUR, id);
                continue;
            }
            long references = venteRepository.countByUtilisateurId(id)
                    + livraisonRepository.countByUtilisateurId(id);
            if (references > 0) {
                log.warn("Compte de démo (id={}) encore utilisé par {} opération(s) "
                        + "réelle(s) : conservé (marqueur gardé). Supprimez ces "
                        + "opérations pour pouvoir le retirer.", id, references);
                continue;
            }
            utilisateurRepository.delete(utilisateurRepository.findById(id).get());
            markerRepository.deleteByReference(TypeEntite.UTILISATEUR, id);
            supprimees++;
        }

        log.info("Données de démonstration effacées : {} ligne(s) supprimée(s).", supprimees);
        return supprimees;
    }

    // ------------------------------------------------------------- Outils

    private void marquer(TypeEntite type, Long referenceId) {
        markerRepository.save(DemoDataMarker.builder()
                .typeEntite(type)
                .referenceId(referenceId)
                .build());
    }

    /** Montant entier en francs CFA (XOF, sans décimales). */
    private static BigDecimal fcfa(long montant) {
        return BigDecimal.valueOf(montant);
    }
}