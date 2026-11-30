package com.enokdev.boutique.config;

import com.enokdev.boutique.service.ClientService;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Déclenche une fois au démarrage la migration du texte libre
 * {@code Vente.nomClient} vers des entités {@code Client} (issue #7 — F7).
 *
 * <p>La migration est idempotente (ne retouche pas les ventes déjà rattachées)
 * et encadrée par un try/catch : un échec de migration ne doit jamais empêcher
 * le démarrage de l'application.</p>
 */
@Component
@RequiredArgsConstructor
public class ClientMigrationRunner {

    private static final Logger log = LogManager.getLogger(ClientMigrationRunner.class);

    private final ClientService clientService;

    @EventListener(ContextRefreshedEvent.class)
    public void onStartup() {
        try {
            int rattachees = clientService.migrerNomClientsVersClients();
            if (rattachees > 0) {
                log.info("Migration clients au démarrage : {} vente(s) rattachée(s) à une fiche client.", rattachees);
            }
        } catch (Exception e) {
            // Non bloquant : on journalise et on laisse l'application démarrer.
            log.error("Échec de la migration nomClient -> Client au démarrage (ignoré).", e);
        }
    }
}
