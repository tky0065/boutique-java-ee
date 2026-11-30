/* ============================================================================
   Accessibilité — Mode « grands caractères » & contraste renforcé (issue #12)
   -----------------------------------------------------------------------------
   Pilote deux attributs sur <html> consommés par theme.css :
     - data-a11y="large"     -> agrandit la taille de base (rem) de toute l'UI
     - data-contrast="high"  -> renforce les tokens de couleur (encre, bordures)
   La préférence est mémorisée par poste via localStorage. Le script est chargé
   tôt (haut du shell) pour appliquer la préférence AVANT le rendu (sans flash).
   ========================================================================== */
(function () {
    "use strict";

    var LARGE_KEY = "boutique.a11y.large";
    var CONTRAST_KEY = "boutique.a11y.contrast";
    var root = document.documentElement;

    function read(key) {
        try {
            return localStorage.getItem(key) === "1";
        } catch (e) {
            return false; // mode privé / stockage bloqué : on retombe sur le défaut
        }
    }

    function write(key, on) {
        try {
            if (on) {
                localStorage.setItem(key, "1");
            } else {
                localStorage.removeItem(key);
            }
        } catch (e) {
            /* silencieux : l'UI reste pilotée pour la session en cours */
        }
    }

    function applyLarge(on) {
        if (on) {
            root.setAttribute("data-a11y", "large");
        } else {
            root.removeAttribute("data-a11y");
        }
    }

    function applyContrast(on) {
        if (on) {
            root.setAttribute("data-contrast", "high");
        } else {
            root.removeAttribute("data-contrast");
        }
    }

    // 1) Appliquer immédiatement la préférence mémorisée (évite tout clignotement).
    applyLarge(read(LARGE_KEY));
    applyContrast(read(CONTRAST_KEY));

    // 2) Brancher les interrupteurs de l'en-tête une fois le DOM disponible.
    function wire() {
        var largeToggle = document.getElementById("a11yLargeToggle");
        var contrastToggle = document.getElementById("a11yContrastToggle");

        if (largeToggle) {
            largeToggle.checked = read(LARGE_KEY);
            largeToggle.addEventListener("change", function () {
                applyLarge(this.checked);
                write(LARGE_KEY, this.checked);
            });
        }
        if (contrastToggle) {
            contrastToggle.checked = read(CONTRAST_KEY);
            contrastToggle.addEventListener("change", function () {
                applyContrast(this.checked);
                write(CONTRAST_KEY, this.checked);
            });
        }
    }

    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", wire);
    } else {
        wire();
    }
})();
