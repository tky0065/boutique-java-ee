<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>

<div class="container-fluid mt-4 mb-4">
    <!-- Messages flash -->
    <c:import url="../fragments/messages.jsp"/>

    <div class="card shadow">
        <div class="card-header">
            <h3 class="card-title mb-0">${isEdition ? 'Modifier' : 'Nouvelle'} Vente</h3>
        </div>
        <div class="card-body">
            <form id="venteForm" action="<c:url value='${isEdition ? "/ventes/editer/".concat(vente.id) : "/ventes/nouvelle"}'/>" method="post">
                <!-- Champs cachés -->
                <input type="hidden" name="utilisateurId" value="${sessionScope.userId}">
                <input type="hidden" name="montantTotal" id="montantTotalInput">
                <c:if test="${isEdition}">
                    <input type="hidden" name="id" value="${vente.id}">
                </c:if>

                <!-- Information client (annuaire + création rapide) — issue #7 -->
                <input type="hidden" name="clientId" id="clientId" value="${vente.clientId}">
                <div class="mb-4 position-relative">
                    <label for="clientSearch" class="form-label">Client</label>
                    <div class="input-group">
                        <span class="input-group-text"><i class="bi bi-person"></i></span>
                        <input type="text" class="form-control" id="clientSearch" name="nomClient"
                               value="${fn:escapeXml(vente.nomClient)}" autocomplete="off"
                               placeholder="Rechercher un client ou saisir un nom...">
                        <button type="button" class="btn btn-outline-secondary" id="btnNouveauClient"
                                title="Créer un nouveau client">
                            <i class="bi bi-person-plus"></i> Nouveau
                        </button>
                    </div>
                    <small class="text-muted" id="clientStatut"></small>
                    <!-- Liste de résultats de recherche -->
                    <div id="clientResultats" class="list-group position-absolute w-100 shadow"
                         style="z-index: 1056; display: none; max-height: 240px; overflow-y: auto;"></div>
                </div>

                <!-- Panneau de création rapide d'un client -->
                <div class="card mb-4 border-primary" id="panneauNouveauClient" style="display: none;">
                    <div class="card-body">
                        <h6 class="card-title"><i class="bi bi-person-plus"></i> Nouveau client</h6>
                        <div class="row g-2">
                            <div class="col-md-6">
                                <label for="ncNom" class="form-label">Nom <span class="text-danger">*</span></label>
                                <input type="text" class="form-control" id="ncNom" maxlength="100">
                            </div>
                            <div class="col-md-6">
                                <label for="ncTelephone" class="form-label">Téléphone</label>
                                <input type="text" class="form-control" id="ncTelephone" maxlength="30">
                            </div>
                        </div>
                        <div class="text-end mt-3">
                            <button type="button" class="btn btn-secondary btn-sm" id="ncAnnuler">Annuler</button>
                            <button type="button" class="btn btn-primary btn-sm" id="ncEnregistrer">
                                <i class="bi bi-check-lg"></i> Créer et rattacher
                            </button>
                        </div>
                        <div class="text-danger small mt-2" id="ncErreur"></div>
                    </div>
                </div>

                <!-- Tableau des produits -->
                <div class="card mb-4">
                    <div class="card-header d-flex justify-content-between align-items-center">
                        <h5 class="mb-0">Produits</h5>
                        <button type="button" class="btn btn-primary btn-sm" id="ajouterProduit">
                            <i class="bi bi-plus-lg"></i> Ajouter un produit
                        </button>
                    </div>
                    <div class="card-body">
                        <div class="table-responsive">
                            <table class="table" id="produitsTable">
                                <thead>
                                <tr>
                                    <th>Produit</th>
                                    <th>Prix unitaire</th>
                                    <th>Quantité</th>
                                    <th>Total</th>
                                    <th></th>
                                </tr>
                                </thead>
                                <tbody></tbody>
                                <tfoot>
                                <tr>
                                    <td colspan="3" class="text-end"><strong>Total</strong></td>
                                    <td><span id="totalGeneral">0 FCFA</span></td>
                                    <td></td>
                                </tr>
                                </tfoot>
                            </table>
                        </div>
                    </div>
                </div>

                <%-- Règlement : capturé à la création uniquement (issue #15 — F8).
                     En édition des lignes, les versements déjà encaissés sont préservés. --%>
                <c:if test="${!isEdition}">
                <div class="card mb-4" id="reglementCard">
                    <div class="card-header"><h5 class="mb-0">Règlement</h5></div>
                    <div class="card-body">
                        <div class="btn-group mb-3" role="group" aria-label="Mode de règlement">
                            <input type="radio" class="btn-check" name="modeReglement" id="modeComptant" value="comptant" checked>
                            <label class="btn btn-outline-success" for="modeComptant">
                                <i class="bi bi-cash-coin"></i> Payé intégralement
                            </label>
                            <input type="radio" class="btn-check" name="modeReglement" id="modePartiel" value="partiel">
                            <label class="btn btn-outline-warning" for="modePartiel">
                                <i class="bi bi-hourglass-split"></i> Paiement partiel
                            </label>
                            <input type="radio" class="btn-check" name="modeReglement" id="modeCredit" value="credit">
                            <label class="btn btn-outline-danger" for="modeCredit">
                                <i class="bi bi-wallet2"></i> Crédit (0 FCFA)
                            </label>
                        </div>
                        <div class="row g-3">
                            <div class="col-md-4">
                                <label for="montantPaye" class="form-label">Montant payé (FCFA)</label>
                                <input type="number" class="form-control" id="montantPaye" name="montantPaye"
                                       min="0" step="1" value="0" required>
                            </div>
                            <div class="col-md-4">
                                <label for="moyenPaiement" class="form-label">Moyen de paiement</label>
                                <select class="form-select" id="moyenPaiement" name="moyenPaiement">
                                    <option value="ESPECES">Espèces</option>
                                    <option value="ORANGE_MONEY">Orange Money</option>
                                    <option value="MOOV_MONEY">Moov Money</option>
                                    <option value="WAVE">Wave</option>
                                    <option value="SANK">Sank Money</option>
                                </select>
                            </div>
                            <div class="col-md-4">
                                <label for="reference" class="form-label">Référence (mobile money)</label>
                                <input type="text" class="form-control" id="reference" name="reference"
                                       maxlength="100" placeholder="Facultatif">
                            </div>
                        </div>
                        <small class="text-muted d-block mt-2" id="reglementInfo"></small>
                    </div>
                </div>
                </c:if>

                <div class="text-end">
                    <a href="<c:url value='/ventes'/>" class="btn btn-secondary">
                        <i class="bi bi-x-circle"></i> Annuler
                    </a>
                    <button type="submit" class="btn btn-primary">
                        <i class="bi bi-check-lg"></i> ${isEdition ? 'Modifier' : 'Enregistrer'}
                    </button>
                </div>
            </form>
        </div>
    </div>
</div>

<!-- Template pour les lignes de produits -->
<template id="ligneProduitTemplate">
    <tr>
        <td>
            <select class="form-select produit-select" name="lignesVente[{index}].produitId" required>
                <option value="">Sélectionner un produit</option>
                <c:forEach items="${produits}" var="produit">
                    <option value="${produit.id}"
                            data-prix="${produit.prixUnitaire}"
                            data-stock="${produit.quantiteStock}">
                            ${produit.nom} (Stock: ${produit.quantiteStock})
                    </option>
                </c:forEach>
            </select>
            <%-- Numéros de série (optionnels, issue #17 — F2 SAV). Dans la cellule
                 produit pour limiter l'impact sur la structure du tableau. --%>
            <textarea class="form-control form-control-sm mt-1 numeros-serie"
                      name="lignesVente[{index}].numerosSerieSaisie" rows="1"
                      placeholder="N° série (optionnel, un par ligne)"></textarea>
        </td>
        <td>
            <input type="hidden" name="lignesVente[{index}].prixUnitaire" class="prix-unitaire-input">
            <input type="text" class="form-control-plaintext prix-unitaire" readonly>
        </td>
        <td>
            <input type="number" class="form-control quantite"
                   name="lignesVente[{index}].quantite"
                   min="1" required>
        </td>
        <td>
            <input type="hidden" name="lignesVente[{index}].montantTotal" class="montant-total-input">
            <span class="total">0 FCFA</span>
        </td>
        <td>
            <button type="button" class="btn btn-danger btn-sm supprimer">
                <i class="bi bi-trash"></i>
            </button>
        </td>
    </tr>
</template>

<%-- Numéros de série existants (issue #17 — F2 SAV), rendus côté serveur et
     échappés par c:out ; lus via textContent au chargement du formulaire. --%>
<div id="existingSerialsData" style="display:none" aria-hidden="true">
    <c:forEach items="${vente.lignesVente}" var="ligne" varStatus="status">
        <span data-index="${status.index}"><c:forEach items="${ligne.numerosSerie}" var="ns" varStatus="s"><c:out value="${ns}"/><c:if test="${!s.last}">, </c:if></c:forEach></span>
    </c:forEach>
</div>


<script>
    let indexProduit = ${isEdition ? vente.lignesVente.size() : 0};

    // Numéros de série existants par index de ligne (issue #17 — F2 SAV).
    // Lus depuis un bloc rendu côté serveur via textContent : échappement HTML
    // par c:out (anti-XSS) et valeur décodée correcte quel que soit le caractère
    // (pas d'injection dans une chaîne JS).
    function serialsForIndex(index) {
        const el = document.querySelector('#existingSerialsData [data-index="' + index + '"]');
        return el ? el.textContent.trim() : '';
    }

    function initExistingLines() {
        console.log("Initializing existing lines");
        const tbody = document.querySelector('#produitsTable tbody');
        tbody.innerHTML = ''; // Vider le tbody

        <c:if test="${not empty vente.lignesVente}">
        <c:forEach items="${vente.lignesVente}" var="ligne" varStatus="status">
        (function () {
            const row = addNewLine({
                produitId: '${ligne.produitId}',
                prixUnitaire: '${ligne.prixUnitaire}',
                quantite: '${ligne.quantite}',
                index: ${status.index}
            });
            const serials = serialsForIndex(${status.index});
            const champ = row.querySelector('.numeros-serie');
            if (champ && serials) champ.value = serials;
        })();
        </c:forEach>
        </c:if>
    }

    function addNewLine(data = null) {
        const template = document.getElementById('ligneProduitTemplate');
        const tbody = document.querySelector('#produitsTable tbody');
        const clone = template.content.cloneNode(true);
        const row = clone.querySelector('tr');

        row.innerHTML = row.innerHTML.replaceAll('{index}', data ? data.index : indexProduit);
        tbody.appendChild(clone);
        const newRow = tbody.lastElementChild;

        if (data) {
            const select = newRow.querySelector('.produit-select');
            select.value = data.produitId;

            const prixInput = newRow.querySelector('.prix-unitaire');
            const prixHiddenInput = newRow.querySelector('.prix-unitaire-input');
            prixInput.value = data.prixUnitaire;
            prixHiddenInput.value = data.prixUnitaire;

            const quantiteInput = newRow.querySelector('.quantite');
            quantiteInput.value = data.quantite;
        }

        attachEventHandlers(newRow);
        updateLigneTotal(newRow);

        if (!data) indexProduit++;
        return newRow;
    }

    // Ajouter une ligne de produit
    document.getElementById('ajouterProduit').addEventListener('click', function() {
        const template = document.getElementById('ligneProduitTemplate');
        const tbody = document.querySelector('#produitsTable tbody');
        const clone = template.content.cloneNode(true);

        // Mettre à jour les indices
        clone.querySelector('tr').innerHTML = clone.querySelector('tr').innerHTML
            .replace(/{index}/g, indexProduit++);

        tbody.appendChild(clone);
        attachEventHandlers(tbody.lastElementChild);
        updateTotal();
    });

    // Attacher les événements aux éléments d'une ligne
    function attachEventHandlers(row) {
        const select = row.querySelector('.produit-select');
        const quantiteInput = row.querySelector('.quantite');
        const supprimerBtn = row.querySelector('.supprimer');

        select.addEventListener('change', function() {
            const option = this.selectedOptions[0];
            if (option) {
                const prix = option.dataset.prix;
                row.querySelector('.prix-unitaire').value = prix;
                updateLigneTotal(row);

                // Vérifier le stock disponible
                const stock = parseInt(option.dataset.stock);
                quantiteInput.max = stock;
            }
        });

        quantiteInput.addEventListener('input', () => updateLigneTotal(row));
        supprimerBtn.addEventListener('click', () => {
            row.remove();
            updateTotal();
        });
    }

    // Mettre à jour le total d'une ligne
    function updateLigneTotal(row) {
        const prix = parseFloat(row.querySelector('.prix-unitaire').value) || 0;
        const quantite = parseInt(row.querySelector('.quantite').value) || 0;
        const total = prix * quantite;
        // Mettre à jour les champs cachés
        row.querySelector('.prix-unitaire-input').value = prix;
        row.querySelector('.montant-total-input').value = total;


        row.querySelector('.total').textContent = formatMoney(total);
        updateTotal();
    }

    // Mettre à jour le total général
    function updateTotal() {
        let total = 0;
        document.querySelectorAll('.total').forEach(el => {
            total += parseMoney(el.textContent);
        });
        document.getElementById('totalGeneral').textContent = formatMoney(total);
        document.getElementById('montantTotalInput').value = total;
    }

    // Formater un montant en FCFA
    function formatMoney(amount) {
        return new Intl.NumberFormat('fr-FR').format(amount) + ' FCFA';
    }

    // Parser un montant en FCFA
    function parseMoney(amount) {
        return parseFloat(amount.replace(/[^\d,-]/g, '').replace(',', '.')) || 0;
    }


    // Validation du formulaire
    document.getElementById('venteForm').addEventListener('submit', function(e) {
        e.preventDefault(); // Empêcher la soumission par défaut
        console.log('Soumission du formulaire...');
        const formData = new FormData(this);
        console.log('Données du formulaire:', Object.fromEntries(formData));

        const lignes = document.querySelectorAll('#produitsTable tbody tr');
        if (lignes.length === 0) {
            alert('Veuillez ajouter au moins un produit à la vente');
            return;
        }

        // Vérifier que tous les champs requis sont remplis
        let isValid = true;
        lignes.forEach((ligne, index) => {
            const produitId = ligne.querySelector('select').value;
            const quantite = ligne.querySelector('.quantite').value;

            if (!produitId || !quantite) {
                isValid = false;
                alert(`Veuillez remplir tous les champs pour la ligne ${index + 1}`);
            }
        });

        if (isValid) {
            console.log('Formulaire valide, soumission...');
            this.submit();
        }
    });
    // Règlement (issue #15 — F8) : synchronise le montant payé selon le mode choisi.
    function montantTotalCourant() {
        return parseFloat(document.getElementById('montantTotalInput').value) || 0;
    }
    function syncReglement() {
        const card = document.getElementById('reglementCard');
        if (!card) return; // absent en mode édition
        const mode = (document.querySelector('input[name="modeReglement"]:checked') || {}).value || 'comptant';
        const champMontant = document.getElementById('montantPaye');
        const info = document.getElementById('reglementInfo');
        const total = montantTotalCourant();
        if (mode === 'comptant') {
            champMontant.value = total;
            champMontant.readOnly = true;
            info.textContent = 'La vente sera marquée « Payée ».';
        } else if (mode === 'credit') {
            champMontant.value = 0;
            champMontant.readOnly = true;
            info.textContent = 'La vente sera marquée « Crédit » (aucun versement).';
        } else { // partiel
            champMontant.readOnly = false;
            if (parseFloat(champMontant.value) >= total) champMontant.value = '';
            info.textContent = 'Saisissez le montant versé ; le reste sera dû.';
        }
    }
    document.querySelectorAll('input[name="modeReglement"]').forEach(function (r) {
        r.addEventListener('change', syncReglement);
    });
    // Resynchronise le mode "comptant" quand le total change (ajout/suppression de ligne).
    const _updateTotalOrig = updateTotal;
    updateTotal = function () { _updateTotalOrig(); syncReglement(); };

    // Auto-dismiss alerts after 5 seconds
    document.addEventListener('DOMContentLoaded', function() {
        if (${isEdition == true}) {
            initExistingLines();
        }
        updateTotal();
        syncReglement();
        setTimeout(function () {
            var alerts = document.querySelectorAll('.alert');
            alerts.forEach(function (alert) {
                var bsAlert = new bootstrap.Alert(alert);
                bsAlert.close();
            });
        }, 5000);
    });
</script>

<!-- Recherche / création rapide de client à la caisse (issue #7 — F7) -->
<script>
(function () {
    const ctx = '${pageContext.request.contextPath}';
    const input = document.getElementById('clientSearch');
    const hiddenId = document.getElementById('clientId');
    const resultats = document.getElementById('clientResultats');
    const statut = document.getElementById('clientStatut');
    const btnNouveau = document.getElementById('btnNouveauClient');
    const panneau = document.getElementById('panneauNouveauClient');
    const ncNom = document.getElementById('ncNom');
    const ncTelephone = document.getElementById('ncTelephone');
    const ncErreur = document.getElementById('ncErreur');
    if (!input) return;

    let debounce = null;
    let reqSeq = 0; // Évite qu'une réponse tardive ne rouvre la liste après un choix.

    function majStatut() {
        if (hiddenId.value) {
            statut.innerHTML = '<i class="bi bi-check-circle text-success"></i> Client enregistré rattaché.';
        } else if (input.value.trim()) {
            statut.innerHTML = '<i class="bi bi-info-circle"></i> Client de passage (non enregistré).';
        } else {
            statut.textContent = '';
        }
    }

    function cacherResultats() {
        resultats.style.display = 'none';
        resultats.innerHTML = '';
    }

    function choisirClient(client) {
        reqSeq++; // invalide toute recherche en vol
        hiddenId.value = client.id;
        input.value = client.nom;
        cacherResultats();
        majStatut();
    }

    function rechercher(terme) {
        const seq = ++reqSeq;
        fetch(ctx + '/clients/api/recherche?q=' + encodeURIComponent(terme), {
            headers: { 'Accept': 'application/json' }
        })
            .then(function (r) { return r.ok ? r.json() : []; })
            .then(function (clients) {
                if (seq !== reqSeq) return; // réponse obsolète : on l'ignore
                resultats.innerHTML = '';
                if (!clients || clients.length === 0) { cacherResultats(); return; }
                clients.forEach(function (client) {
                    const item = document.createElement('button');
                    item.type = 'button';
                    item.className = 'list-group-item list-group-item-action';
                    const tel = client.telephone ? ' · ' + client.telephone : '';
                    item.textContent = client.nom + tel;
                    item.addEventListener('click', function () { choisirClient(client); });
                    resultats.appendChild(item);
                });
                resultats.style.display = 'block';
            })
            .catch(cacherResultats);
    }

    // Saisie manuelle : on repasse en "client de passage" (clientId effacé) et on cherche.
    input.addEventListener('input', function () {
        hiddenId.value = '';
        majStatut();
        const terme = input.value.trim();
        clearTimeout(debounce);
        if (terme.length < 2) { cacherResultats(); return; }
        debounce = setTimeout(function () { rechercher(terme); }, 250);
    });

    document.addEventListener('click', function (e) {
        if (!resultats.contains(e.target) && e.target !== input) cacherResultats();
    });

    // Création rapide
    btnNouveau.addEventListener('click', function () {
        ncErreur.textContent = '';
        ncNom.value = input.value.trim();
        ncTelephone.value = '';
        panneau.style.display = (panneau.style.display === 'none') ? 'block' : 'none';
        if (panneau.style.display === 'block') ncNom.focus();
    });
    document.getElementById('ncAnnuler').addEventListener('click', function () {
        panneau.style.display = 'none';
    });
    document.getElementById('ncEnregistrer').addEventListener('click', function () {
        ncErreur.textContent = '';
        const nom = ncNom.value.trim();
        if (nom.length < 2) { ncErreur.textContent = 'Le nom est obligatoire (2 caractères min.).'; return; }
        const body = new URLSearchParams();
        body.append('nom', nom);
        if (ncTelephone.value.trim()) body.append('telephone', ncTelephone.value.trim());
        fetch(ctx + '/clients/api/creer', {
            method: 'POST',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded', 'Accept': 'application/json' },
            body: body.toString()
        })
            .then(function (r) {
                if (!r.ok) throw new Error('Création impossible');
                return r.json();
            })
            .then(function (client) {
                choisirClient(client);
                panneau.style.display = 'none';
            })
            .catch(function () { ncErreur.textContent = 'Erreur lors de la création du client.'; });
    });

    majStatut();
})();
</script>
