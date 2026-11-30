package com.enokdev.boutique.service;

import com.enokdev.boutique.config.PersistenceConfig;
import com.enokdev.boutique.dto.DevisDto;
import com.enokdev.boutique.dto.DevisResponse;
import com.enokdev.boutique.dto.LigneDevisDto;
import com.enokdev.boutique.dto.VenteDto;
import com.enokdev.boutique.mapper.ProduitMapper;
import com.enokdev.boutique.model.Produit;
import com.enokdev.boutique.model.StatutDevis;
import com.enokdev.boutique.model.Utilisateur;
import com.enokdev.boutique.repository.ClientRepository;
import com.enokdev.boutique.repository.CompteurFactureRepository;
import com.enokdev.boutique.repository.DevisRepository;
import com.enokdev.boutique.repository.PaiementRepository;
import com.enokdev.boutique.repository.ProduitRepository;
import com.enokdev.boutique.repository.UtilisateurRepository;
import com.enokdev.boutique.repository.VenteRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Vérifie, sur une vraie base H2, le critère d'acceptation de l'issue #16 :
 * <ul>
 *   <li>créer un devis <strong>ne touche pas au stock</strong> et n'attribue
 *       aucun numéro de facture ;</li>
 *   <li>sa transformation crée une <strong>facture valide</strong> : stock
 *       décrémenté et numéro FAC attribué, via le vrai parcours de vente
 *       ({@code VenteService.save}) ;</li>
 *   <li>un devis déjà transformé ne peut pas l'être une seconde fois (pas de
 *       double décrément du stock).</li>
 * </ul>
 * Exerce le graphe réel dépôts + services (pas de simulacre).
 */
class DevisTransformationH2Test {

    @Configuration
    @Import(PersistenceConfig.class)
    static class TestConfig {
        @Bean ProduitRepository produitRepository() { return new ProduitRepository(); }
        @Bean VenteRepository venteRepository() { return new VenteRepository(); }
        @Bean ClientRepository clientRepository() { return new ClientRepository(); }
        @Bean UtilisateurRepository utilisateurRepository() { return new UtilisateurRepository(); }
        @Bean PaiementRepository paiementRepository() { return new PaiementRepository(); }
        @Bean CompteurFactureRepository compteurFactureRepository() { return new CompteurFactureRepository(); }
        @Bean DevisRepository devisRepository() { return new DevisRepository(); }
        @Bean ProduitMapper produitMapper() { return new ProduitMapper(); }

        @Bean ProduitService produitService(ProduitRepository r, ProduitMapper m) {
            return new ProduitService(r, m);
        }
        @Bean NumeroFactureService numeroFactureService(CompteurFactureRepository r) {
            return new NumeroFactureService(r);
        }
        @Bean VenteService venteService(VenteRepository v, ProduitService ps, UtilisateurRepository u,
                                        ClientRepository c, NumeroFactureService n, PaiementRepository p,
                                        ProduitMapper m) {
            return new VenteService(v, ps, u, c, n, p, m);
        }
        @Bean DevisService devisService(DevisRepository d, ProduitService ps, ClientRepository c,
                                        UtilisateurRepository u, VenteService v) {
            return new DevisService(d, ps, c, u, v);
        }
    }

    private AnnotationConfigApplicationContext context;

    @AfterEach
    void tearDown() {
        if (context != null) {
            context.close();
        }
        System.clearProperty("BOUTIQUE_DB_URL");
    }

    private void demarrer(Path tempDir) {
        String dbPath = tempDir.resolve("boutique-devis-test").toAbsolutePath().toString();
        System.setProperty("BOUTIQUE_DB_URL", "jdbc:h2:file:" + dbPath + ";DB_CLOSE_DELAY=-1");
        context = new AnnotationConfigApplicationContext(TestConfig.class);
    }

    private <T> T enTransaction(java.util.function.Supplier<T> action) {
        TransactionTemplate tx = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
        return tx.execute(status -> action.get());
    }

    private int stock(Long produitId) {
        return enTransaction(() -> context.getBean(ProduitRepository.class)
                .findById(produitId).orElseThrow().getQuantiteStock());
    }

    @Test
    void transformation_cree_une_facture_numerotee_et_decremente_le_stock(@TempDir Path tempDir) {
        demarrer(tempDir);

        // Données : un vendeur et un produit en stock (10 u. à 1000 FCFA).
        Long[] ids = enTransaction(() -> {
            UtilisateurRepository users = context.getBean(UtilisateurRepository.class);
            ProduitRepository produits = context.getBean(ProduitRepository.class);
            Utilisateur u = users.save(Utilisateur.builder()
                    .numeroMatricule("M001").nom("Vendeur").prenom("Test")
                    .sexe(Utilisateur.Sexe.HOMME).identifiant("vendeur1").motDePasse("x")
                    .role(Utilisateur.Role.VENDEUR).build());
            Produit p = produits.save(Produit.builder()
                    .nom("Panneau solaire").description("150W")
                    .prixUnitaire(new BigDecimal("1000")).prixAchat(new BigDecimal("600"))
                    .quantiteStock(10).seuilAlerte(2).build());
            return new Long[]{u.getId(), p.getId()};
        });
        Long userId = ids[0];
        Long produitId = ids[1];

        DevisService devisService = context.getBean(DevisService.class);

        // Création d'un devis de 3 unités : le stock ne doit PAS bouger.
        DevisDto dto = DevisDto.builder()
                .utilisateurId(userId)
                .nomClient("Client Devis")
                .lignesDevis(List.of(LigneDevisDto.builder()
                        .produitId(produitId).quantite(3).prixUnitaire(new BigDecimal("1000")).build()))
                .build();
        DevisResponse devis = devisService.save(dto);

        assertEquals(StatutDevis.EN_COURS.name(), devis.getStatut(), "Un nouveau devis est « en cours »");
        assertNull(devis.getNumeroFacture(), "Un devis ne porte aucun numéro de facture");
        assertEquals(0, new BigDecimal("3000").compareTo(devis.getMontantTotal()));
        assertEquals(10, stock(produitId), "La création du devis ne doit pas toucher au stock");

        // Un second devis jamais transformé ne doit pas non plus bouger le stock.
        devisService.save(DevisDto.builder()
                .utilisateurId(userId).nomClient("Autre")
                .lignesDevis(List.of(LigneDevisDto.builder()
                        .produitId(produitId).quantite(4).prixUnitaire(new BigDecimal("1000")).build()))
                .build());
        assertEquals(10, stock(produitId), "Un devis non transformé laisse le stock intact");

        // Transformation en facture (payée comptant) : stock décrémenté + numéro FAC.
        VenteDto facture = devisService.transformerEnFacture(
                devis.getId(), null, "ESPECES", null, userId);

        assertNotNull(facture.getNumeroFacture(), "La facture issue de la transformation doit être numérotée");
        assertTrue(facture.getNumeroFacture().startsWith("FAC-"),
                "Le numéro doit suivre le format FAC-AAAA-NNNNN : " + facture.getNumeroFacture());
        assertNotNull(facture.getId(), "La vente créée doit avoir un identifiant");
        assertEquals(7, stock(produitId), "Le stock passe de 10 à 7 après transformation de 3 unités");

        // Le devis est désormais transformé et lié à la facture.
        DevisResponse apres = devisService.getDevisById(devis.getId());
        assertEquals(StatutDevis.TRANSFORME.name(), apres.getStatut());
        assertEquals(facture.getNumeroFacture(), apres.getNumeroFacture());
        assertEquals(facture.getId(), apres.getVenteId());
    }

    @Test
    void un_devis_deja_transforme_ne_peut_pas_l_etre_deux_fois(@TempDir Path tempDir) {
        demarrer(tempDir);

        Long[] ids = enTransaction(() -> {
            UtilisateurRepository users = context.getBean(UtilisateurRepository.class);
            ProduitRepository produits = context.getBean(ProduitRepository.class);
            Utilisateur u = users.save(Utilisateur.builder()
                    .numeroMatricule("M002").nom("Vendeur").prenom("Deux")
                    .sexe(Utilisateur.Sexe.HOMME).identifiant("vendeur2").motDePasse("x")
                    .role(Utilisateur.Role.VENDEUR).build());
            Produit p = produits.save(Produit.builder()
                    .nom("Batterie").description("100Ah")
                    .prixUnitaire(new BigDecimal("500")).prixAchat(new BigDecimal("300"))
                    .quantiteStock(5).seuilAlerte(1).build());
            return new Long[]{u.getId(), p.getId()};
        });
        Long userId = ids[0];
        Long produitId = ids[1];

        DevisService devisService = context.getBean(DevisService.class);
        DevisResponse devis = devisService.save(DevisDto.builder()
                .utilisateurId(userId).nomClient("Client")
                .lignesDevis(List.of(LigneDevisDto.builder()
                        .produitId(produitId).quantite(2).prixUnitaire(new BigDecimal("500")).build()))
                .build());

        devisService.transformerEnFacture(devis.getId(), null, "ESPECES", null, userId);
        assertEquals(3, stock(produitId), "Première transformation : 5 - 2 = 3");

        // Deuxième tentative : refusée, sans nouveau décrément de stock.
        assertThrows(IllegalStateException.class,
                () -> devisService.transformerEnFacture(devis.getId(), null, "ESPECES", null, userId));
        assertEquals(3, stock(produitId), "Une double transformation ne doit pas re-décrémenter le stock");
    }

    @Test
    void une_transformation_qui_echoue_ne_consomme_ni_stock_ni_numero(@TempDir Path tempDir) {
        demarrer(tempDir);

        // Produit presque en rupture (1 u.) et un second bien approvisionné.
        Long[] ids = enTransaction(() -> {
            UtilisateurRepository users = context.getBean(UtilisateurRepository.class);
            ProduitRepository produits = context.getBean(ProduitRepository.class);
            Utilisateur u = users.save(Utilisateur.builder()
                    .numeroMatricule("M003").nom("Vendeur").prenom("Trois")
                    .sexe(Utilisateur.Sexe.HOMME).identifiant("vendeur3").motDePasse("x")
                    .role(Utilisateur.Role.VENDEUR).build());
            Produit rare = produits.save(Produit.builder()
                    .nom("Onduleur").description("3kVA")
                    .prixUnitaire(new BigDecimal("2000")).prixAchat(new BigDecimal("1500"))
                    .quantiteStock(1).seuilAlerte(1).build());
            Produit dispo = produits.save(Produit.builder()
                    .nom("Câble").description("10m")
                    .prixUnitaire(new BigDecimal("300")).prixAchat(new BigDecimal("150"))
                    .quantiteStock(10).seuilAlerte(2).build());
            return new Long[]{u.getId(), rare.getId(), dispo.getId()};
        });
        Long userId = ids[0];
        Long produitRare = ids[1];
        Long produitDispo = ids[2];

        DevisService devisService = context.getBean(DevisService.class);

        // Devis de 5 unités d'un produit qui n'en a qu'une : la transformation
        // échoue (stock insuffisant côté VenteService). Elle doit TOUT annuler.
        DevisResponse devisImpossible = devisService.save(DevisDto.builder()
                .utilisateurId(userId).nomClient("Client")
                .lignesDevis(List.of(LigneDevisDto.builder()
                        .produitId(produitRare).quantite(5).prixUnitaire(new BigDecimal("2000")).build()))
                .build());

        assertThrows(RuntimeException.class, () ->
                devisService.transformerEnFacture(devisImpossible.getId(), null, "ESPECES", null, userId));

        assertEquals(1, stock(produitRare), "Un échec de transformation ne doit pas décrémenter le stock");
        DevisResponse apresEchec = devisService.getDevisById(devisImpossible.getId());
        assertEquals(StatutDevis.EN_COURS.name(), apresEchec.getStatut(),
                "Après un échec, le devis reste « en cours »");
        assertNull(apresEchec.getNumeroFacture(), "Aucun numéro ne doit être conservé sur le devis");

        // Preuve que ni les créations de devis ni l'échec n'ont consommé de
        // numéro : la première facture réellement émise porte le n° 00001.
        DevisResponse devisOk = devisService.save(DevisDto.builder()
                .utilisateurId(userId).nomClient("Client")
                .lignesDevis(List.of(LigneDevisDto.builder()
                        .produitId(produitDispo).quantite(2).prixUnitaire(new BigDecimal("300")).build()))
                .build());
        VenteDto facture = devisService.transformerEnFacture(devisOk.getId(), null, "ESPECES", null, userId);
        assertTrue(facture.getNumeroFacture().endsWith("-00001"),
                "La 1re facture émise doit être le n° 00001 (rien consommé avant) : "
                        + facture.getNumeroFacture());
        assertEquals(8, stock(produitDispo), "10 - 2 = 8 après la transformation réussie");
    }

    @Test
    void une_quantite_invalide_est_refusee_a_la_creation(@TempDir Path tempDir) {
        demarrer(tempDir);

        Long[] ids = enTransaction(() -> {
            UtilisateurRepository users = context.getBean(UtilisateurRepository.class);
            ProduitRepository produits = context.getBean(ProduitRepository.class);
            Utilisateur u = users.save(Utilisateur.builder()
                    .numeroMatricule("M004").nom("Vendeur").prenom("Quatre")
                    .sexe(Utilisateur.Sexe.HOMME).identifiant("vendeur4").motDePasse("x")
                    .role(Utilisateur.Role.VENDEUR).build());
            Produit p = produits.save(Produit.builder()
                    .nom("Régulateur").description("MPPT")
                    .prixUnitaire(new BigDecimal("800")).prixAchat(new BigDecimal("500"))
                    .quantiteStock(10).seuilAlerte(2).build());
            return new Long[]{u.getId(), p.getId()};
        });
        Long userId = ids[0];
        Long produitId = ids[1];

        DevisService devisService = context.getBean(DevisService.class);

        assertThrows(IllegalArgumentException.class, () -> devisService.save(DevisDto.builder()
                .utilisateurId(userId).nomClient("Client")
                .lignesDevis(List.of(LigneDevisDto.builder()
                        .produitId(produitId).quantite(0).prixUnitaire(new BigDecimal("800")).build()))
                .build()));

        // Le stock n'a pas bougé et aucun devis n'a été créé.
        assertEquals(10, stock(produitId));
        assertTrue(devisService.getAllDevis().isEmpty());
    }
}
