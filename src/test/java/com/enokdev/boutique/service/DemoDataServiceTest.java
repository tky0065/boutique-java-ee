package com.enokdev.boutique.service;

import com.enokdev.boutique.config.DemoDataRunner;
import com.enokdev.boutique.config.DemoDataToggle;
import com.enokdev.boutique.config.PersistenceConfig;
import com.enokdev.boutique.model.DemoDataMarker;
import com.enokdev.boutique.model.LigneVente;
import com.enokdev.boutique.model.Produit;
import com.enokdev.boutique.model.Utilisateur;
import com.enokdev.boutique.model.Vente;
import com.enokdev.boutique.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Chargement / idempotence / effacement du jeu de démonstration (issue #19 — F14),
 * contre une base H2 temporaire (jamais les vraies données).
 *
 * <p>La base est redirigée vers un répertoire temporaire via la surcharge
 * {@code BOUTIQUE_DB_URL} (même mécanisme que la variable d'environnement),
 * comme {@code PersistenceConfigH2Test}.</p>
 */
class DemoDataServiceTest {

    private AnnotationConfigApplicationContext context;
    private DemoDataService service;
    private EntityManagerFactory emf;

    @BeforeEach
    void setUp(@TempDir Path tempDir) {
        String dbPath = tempDir.resolve("boutique-demo-test").toAbsolutePath().toString();
        System.setProperty("BOUTIQUE_DB_URL", "jdbc:h2:file:" + dbPath);

        context = new AnnotationConfigApplicationContext();
        context.register(PersistenceConfig.class);
        context.register(
                UtilisateurRepository.class,
                ProduitRepository.class,
                ClientRepository.class,
                LivraisonRepository.class,
                VenteRepository.class,
                DevisRepository.class,
                DemoDataMarkerRepository.class,
                DemoDataService.class);
        context.refresh();

        service = context.getBean(DemoDataService.class);
        emf = context.getBean(EntityManagerFactory.class);
    }

    @AfterEach
    void tearDown() {
        if (context != null) {
            context.close();
        }
        System.clearProperty("BOUTIQUE_DB_URL");
        System.clearProperty(DemoDataToggle.CLE);
    }

    @Test
    void chargement_cree_les_lignes_et_le_registre() {
        int semees = service.chargerDonneesDemo();

        // 1 utilisateur + 8 produits + 4 clients + 2 livraisons + 6 ventes = 21.
        assertEquals(21, semees, "Nombre total de lignes semées");
        assertTrue(service.estChargee());

        assertEquals(1, count("SELECT COUNT(u) FROM Utilisateur u"));
        assertEquals(8, count("SELECT COUNT(p) FROM Produit p"));
        assertEquals(4, count("SELECT COUNT(c) FROM Client c"));
        assertEquals(2, count("SELECT COUNT(l) FROM Livraison l"));
        assertEquals(6, count("SELECT COUNT(v) FROM Vente v"));
        assertEquals(21, count("SELECT COUNT(m) FROM DemoDataMarker m"));

        // Les lignes (filles) ont bien été persistées en cascade.
        assertTrue(count("SELECT COUNT(lv) FROM LigneVente lv") > 0);
        assertTrue(count("SELECT COUNT(ll) FROM LigneLivraison ll") > 0);
    }

    @Test
    void chargement_est_idempotent() {
        service.chargerDonneesDemo();
        long marqueursApres1 = count("SELECT COUNT(m) FROM DemoDataMarker m");

        int semeesAu2e = service.chargerDonneesDemo();

        assertEquals(0, semeesAu2e, "Second chargement : aucune nouvelle ligne");
        assertEquals(21, marqueursApres1);
        assertEquals(marqueursApres1, count("SELECT COUNT(m) FROM DemoDataMarker m"),
                "Pas de doublon au second chargement");
        assertEquals(8, count("SELECT COUNT(p) FROM Produit p"));
    }

    @Test
    void effacement_nettoie_integralement_la_base() {
        service.chargerDonneesDemo();

        int supprimees = service.effacerDonneesDemo();

        assertEquals(21, supprimees, "Nombre de lignes de démo supprimées");
        assertFalse(service.estChargee());

        assertEquals(0, count("SELECT COUNT(u) FROM Utilisateur u"));
        assertEquals(0, count("SELECT COUNT(p) FROM Produit p"));
        assertEquals(0, count("SELECT COUNT(c) FROM Client c"));
        assertEquals(0, count("SELECT COUNT(l) FROM Livraison l"));
        assertEquals(0, count("SELECT COUNT(v) FROM Vente v"));
        assertEquals(0, count("SELECT COUNT(m) FROM DemoDataMarker m"));
        // Les lignes filles sont parties en cascade : base propre.
        assertEquals(0, count("SELECT COUNT(lv) FROM LigneVente lv"));
        assertEquals(0, count("SELECT COUNT(ll) FROM LigneLivraison ll"));
    }

    @Test
    void effacement_preserve_les_donnees_hors_demo() {
        // Une vraie donnée saisie par l'utilisateur, hors démo (aucun marqueur).
        persisterProduitHorsDemo("Produit réel du gérant");

        service.chargerDonneesDemo();
        assertEquals(9, count("SELECT COUNT(p) FROM Produit p"),
                "8 produits de démo + 1 produit réel");

        service.effacerDonneesDemo();

        assertEquals(1, count("SELECT COUNT(p) FROM Produit p"),
                "Le produit réel doit survivre à l'effacement de la démo");
        assertEquals(1, count(
                "SELECT COUNT(p) FROM Produit p WHERE p.nom = 'Produit réel du gérant'"));
        assertEquals(0, count("SELECT COUNT(m) FROM DemoDataMarker m"));
    }

    @Test
    void effacement_sans_demo_est_un_noop() {
        assertFalse(service.estChargee());
        assertEquals(0, service.effacerDonneesDemo());
    }

    @Test
    void effacement_conserve_un_produit_demo_vendu_par_une_vraie_vente() {
        service.chargerDonneesDemo();

        // Un vrai utilisateur + une vraie vente (hors démo) sur un produit de démo.
        Long produitDemoId = premierIdDemo(DemoDataMarker.TypeEntite.PRODUIT);
        Utilisateur vendeurReel = persisterUtilisateurReel("vendeur", "REEL-001");
        creerVenteReelleSurProduit(vendeurReel, produitDemoId);

        int supprimees = service.effacerDonneesDemo();

        // Le produit de démo encore vendu par une vraie vente est CONSERVÉ…
        assertEquals(1, count("SELECT COUNT(p) FROM Produit p WHERE p.id = " + produitDemoId),
                "Le produit de démo encore référencé par une vraie vente est conservé");
        // …ainsi que la vraie vente et son vendeur.
        assertTrue(count("SELECT COUNT(v) FROM Vente v") >= 1, "La vraie vente survit");
        assertEquals(1, count(
                "SELECT COUNT(u) FROM Utilisateur u WHERE u.identifiant = 'vendeur'"));
        // Le registre garde le marqueur du produit conservé → démo encore « présente ».
        assertTrue(service.estChargee());
        assertTrue(supprimees < 21, "Toutes les lignes de démo ne sont pas supprimées");
    }

    @Test
    void effacement_conserve_le_compte_demo_sil_a_servi_a_de_vraies_operations() {
        service.chargerDonneesDemo();

        // Une vraie vente saisie SOUS le compte de démonstration.
        Long utilisateurDemoId = premierIdDemo(DemoDataMarker.TypeEntite.UTILISATEUR);
        Long produitReelId = persisterProduitReelEtRetournerId("Produit réel");
        creerVenteReelleSurProduit(trouverUtilisateur(utilisateurDemoId), produitReelId);

        service.effacerDonneesDemo();

        // Le compte de démo est conservé (encore utilisé par une vraie vente).
        assertEquals(1, count(
                "SELECT COUNT(u) FROM Utilisateur u WHERE u.id = " + utilisateurDemoId),
                "Le compte de démo encore utilisé par une vraie vente est conservé");
        assertTrue(service.estChargee());
    }

    @Test
    void chargement_ignore_si_un_compte_demo_existe_deja() {
        // Un vrai compte occupe déjà l'identifiant « demo ».
        persisterUtilisateurReel(DemoDataService.IDENTIFIANT_DEMO, "AUTRE-001");

        int semees = service.chargerDonneesDemo();

        assertEquals(0, semees, "Collision d'identifiant : aucun chargement");
        assertFalse(service.estChargee());
        assertEquals(1, count("SELECT COUNT(u) FROM Utilisateur u"), "Seul le compte préexistant");
        assertEquals(0, count("SELECT COUNT(p) FROM Produit p"), "Aucun produit de démo semé");
    }

    @Test
    void runner_charge_si_toggle_actif_puis_efface_si_inactif() {
        DemoDataRunner runner = new DemoDataRunner(service);

        System.setProperty(DemoDataToggle.CLE, "true");
        runner.onStartup();
        assertTrue(service.estChargee(), "Toggle actif → démo chargée");
        assertEquals(8, count("SELECT COUNT(p) FROM Produit p"));

        System.setProperty(DemoDataToggle.CLE, "false");
        runner.onStartup();
        assertFalse(service.estChargee(), "Toggle inactif → démo effacée");
        assertEquals(0, count("SELECT COUNT(p) FROM Produit p"));
    }

    // ------------------------------------------------------------- Outils

    private Long premierIdDemo(DemoDataMarker.TypeEntite type) {
        try (EntityManager em = emf.createEntityManager()) {
            return em.createQuery(
                            "SELECT m.referenceId FROM DemoDataMarker m " +
                                    "WHERE m.typeEntite = :type ORDER BY m.id", Long.class)
                    .setParameter("type", type)
                    .setMaxResults(1)
                    .getSingleResult();
        }
    }

    private Utilisateur trouverUtilisateur(Long id) {
        try (EntityManager em = emf.createEntityManager()) {
            return em.find(Utilisateur.class, id);
        }
    }

    private Utilisateur persisterUtilisateurReel(String identifiant, String matricule) {
        try (EntityManager em = emf.createEntityManager()) {
            em.getTransaction().begin();
            Utilisateur u = Utilisateur.builder()
                    .numeroMatricule(matricule)
                    .nom("Réel")
                    .prenom("Vendeur")
                    .sexe(Utilisateur.Sexe.FEMME)
                    .dateNaissance(LocalDate.of(1995, 5, 5))
                    .identifiant(identifiant)
                    .motDePasse("hash")
                    .role(Utilisateur.Role.VENDEUR)
                    .build();
            em.persist(u);
            em.getTransaction().commit();
            return u;
        }
    }

    private Long persisterProduitReelEtRetournerId(String nom) {
        try (EntityManager em = emf.createEntityManager()) {
            em.getTransaction().begin();
            Produit p = Produit.builder()
                    .nom(nom)
                    .description("Hors démo")
                    .prixUnitaire(BigDecimal.valueOf(1000))
                    .prixAchat(BigDecimal.valueOf(800))
                    .quantiteStock(10)
                    .seuilAlerte(5)
                    .build();
            em.persist(p);
            em.getTransaction().commit();
            return p.getId();
        }
    }

    /** Crée une vraie vente (sans marqueur de démo) sur un produit donné. */
    private void creerVenteReelleSurProduit(Utilisateur vendeur, Long produitId) {
        try (EntityManager em = emf.createEntityManager()) {
            em.getTransaction().begin();
            Utilisateur u = em.find(Utilisateur.class, vendeur.getId());
            Produit p = em.find(Produit.class, produitId);

            Vente vente = new Vente();
            vente.setDateVente(LocalDateTime.now().minusMinutes(5));
            vente.setUtilisateur(u);
            vente.setNomClient("Client réel");
            vente.setMontantTotal(p.getPrixUnitaire());

            LigneVente ligne = LigneVente.builder()
                    .vente(vente)
                    .produit(p)
                    .quantite(1)
                    .prixUnitaire(p.getPrixUnitaire())
                    .montantTotal(p.getPrixUnitaire())
                    .build();
            vente.getLignesVente().add(ligne);

            em.persist(vente);
            em.getTransaction().commit();
        }
    }

    private long count(String jpql) {
        try (EntityManager em = emf.createEntityManager()) {
            return em.createQuery(jpql, Long.class).getSingleResult();
        }
    }

    private void persisterProduitHorsDemo(String nom) {
        try (EntityManager em = emf.createEntityManager()) {
            em.getTransaction().begin();
            em.persist(Produit.builder()
                    .nom(nom)
                    .description("Saisi par l'utilisateur, hors jeu de démonstration")
                    .prixUnitaire(BigDecimal.valueOf(1000))
                    .prixAchat(BigDecimal.valueOf(800))
                    .quantiteStock(10)
                    .seuilAlerte(5)
                    .build());
            em.getTransaction().commit();
        }
    }
}