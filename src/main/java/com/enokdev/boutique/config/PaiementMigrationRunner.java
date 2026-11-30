package com.enokdev.boutique.config;

import com.enokdev.boutique.service.PaiementService;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Initialise une fois au démarrage le règlement des ventes antérieures à F8
 * (issue #15) : celles sans statut sont considérées entièrement payées, afin de
 * ne pas apparaître à tort en créance.
 *
 * <p>Idempotent (ne touche que les ventes au statut non renseigné) et encadré
 * par un try/catch : un échec ne doit jamais empêcher le démarrage.</p>
 */
@Component
@RequiredArgsConstructor
public class PaiementMigrationRunner {

    private static final Logger log = LogManager.getLogger(PaiementMigrationRunner.class);

    private final PaiementService paiementService;

    @EventListener(ContextRefreshedEvent.class)
    public void onStartup() {
        try {
            int majs = paiementService.initialiserVentesHeritees();
            if (majs > 0) {
                log.info("Backfill paiements au démarrage : {} vente(s) héritée(s) marquée(s) Payée.", majs);
            }
        } catch (Exception e) {
            // Non bloquant : on journalise et on laisse l'application démarrer.
            log.error("Échec du backfill des ventes héritées au démarrage (ignoré).", e);
        }
    }
}
