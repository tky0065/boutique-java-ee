<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>

<div class="container-fluid mt-4 mb-4">
    <!-- Messages flash -->
    <c:import url="../fragments/messages.jsp"/>

    <%-- Changement rapide de vendeur par code PIN (issue #8 — F13).
         Formulaire DISTINCT du formulaire de vente (pas de <form> imbriqué).
         Un vendeur reprend la caisse avec son seul PIN ; les ventes suivantes
         lui sont alors attribuées. Masqué en édition d'une vente existante
         (la bascule redirige vers une nouvelle vente). --%>
    <c:if test="${!isEdition}">
    <div class="card shadow-sm mb-3 border-info">
        <div class="card-body py-2 d-flex flex-wrap align-items-center justify-content-between gap-2">
            <div class="d-flex align-items-center gap-2">
                <i class="bi bi-person-badge fs-5 text-info"></i>
                <span>Vendeur actif :
                    <strong>${fn:escapeXml(sessionScope.utilisateur.prenom)} ${fn:escapeXml(sessionScope.utilisateur.nom)}</strong>
                </span>
            </div>
            <button type="button" class="btn btn-outline-info btn-sm" data-bs-toggle="collapse"
                    data-bs-target="#switchVendeurPanel" aria-expanded="false" aria-controls="switchVendeurPanel">
                <i class="bi bi-arrow-left-right"></i> Changer de vendeur (PIN)
            </button>
        </div>
        <div class="collapse border-top" id="switchVendeurPanel">
            <div class="card-body py-3">
                <form action="<c:url value='/ventes/switch-vendeur'/>" method="post" class="row g-2 align-items-end">
                    <div class="col-auto">
                        <label for="switchPin" class="form-label mb-1">Code PIN du vendeur</label>
                        <input type="password" class="form-control" id="switchPin" name="pin"
                               inputmode="numeric" autocomplete="off" pattern="\d{4,6}"
                               minlength="4" maxlength="6" placeholder="••••" required
                               title="4 à 6 chiffres">
                    </div>
                    <div class="col-auto">
                        <button type="submit" class="btn btn-info">
                            <i class="bi bi-box-arrow-in-right"></i> Reprendre la caisse
                        </button>
                    </div>
                    <div class="col-12">
                        <small class="text-muted">
                            <i class="bi bi-info-circle"></i>
                            Le vendeur définit son PIN depuis son profil. Les ventes enregistrées
                            ensuite seront attribuées à ce vendeur.
                        </small>
                    </div>
                </form>
            </div>
        </div>
    </div>
    </c:if>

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
                        <!-- Caisse rapide : scan code-barres + recherche clavier (issue #13 — F5) -->
                        <div class="mb-3 position-relative">
                            <label for="caisseScan" class="form-label fw-bold">
                                <i class="bi bi-upc-scan"></i> Scan / recherche produit
                            </label>
                            <div class="input-group input-group-lg">
                                <span class="input-group-text"><i class="bi bi-upc-scan"></i></span>
                                <input type="text" class="form-control" id="caisseScan" autocomplete="off"
                                       inputmode="text"
                                       placeholder="Scanner un code-barres ou taper un nom, puis Entrée">
                            </div>
                            <small class="text-muted d-block mt-1" id="caisseStatut"></small>
                            <!-- Résultats de recherche produit -->
                            <div id="caisseResultats" class="list-group position-absolute w-100 shadow"
                                 style="z-index: 1056; display: none; max-height: 240px; overflow-y: auto;"></div>
                        </div>
                        <div class="alert alert-light border small py-2 mb-3" id="caisseAide">
                            <i class="bi bi-keyboard"></i>
                            <strong>Au clavier :</strong>
                            scannez ou tapez un produit puis <kbd>Entrée</kbd> ;
                            <kbd>↑</kbd>/<kbd>↓</kbd> pour choisir dans la liste ;
                            <kbd>F2</kbd> champ scan · <kbd>F3</kbd> client ·
                            <kbd>Ctrl</kbd>+<kbd>Entrée</kbd> valider la vente.
                            Rescanner un produit augmente sa quantité ; le prix unitaire est modifiable (remise).
                        </div>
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
                            data-stock="${produit.quantiteStock}"
                            data-nom="${fn:escapeXml(produit.nom)}">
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
            <%-- Prix unitaire modifiable au clavier : sert aussi de remise (issue #13 — F5).
                 La valeur saisie est le prix de vente réellement enregistré. --%>
            <input type="hidden" name="lignesVente[{index}].prixUnitaire" class="prix-unitaire-input">
            <input type="number" class="form-control prix-unitaire" min="0" step="1"
                   style="max-width: 120px;" title="Prix unitaire (modifiable pour une remise)">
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
        // Prix unitaire modifiable (remise au clavier) — issue #13 F5.
        const prixInput = row.querySelector('.prix-unitaire');
        if (prixInput) prixInput.addEventListener('input', () => updateLigneTotal(row));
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
    let surbrillance = -1; // index de l'élément surligné (navigation clavier)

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
        surbrillance = -1;
    }

    function majSurbrillance(delta) {
        const items = resultats.querySelectorAll('.list-group-item');
        if (items.length === 0) return;
        items.forEach(function (it) { it.classList.remove('active'); });
        surbrillance = (surbrillance + delta + items.length) % items.length;
        items[surbrillance].classList.add('active');
        items[surbrillance].scrollIntoView({ block: 'nearest' });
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
                resultats._clients = clients;
                surbrillance = -1;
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

    // Navigation clavier dans la liste des clients (choix 100 % clavier — F7/F5).
    input.addEventListener('keydown', function (e) {
        if (e.key === 'ArrowDown') { e.preventDefault(); majSurbrillance(1); return; }
        if (e.key === 'ArrowUp') { e.preventDefault(); majSurbrillance(-1); return; }
        if (e.key === 'Escape') { cacherResultats(); return; }
        if (e.key === 'Enter') {
            // Entrée ne soumet jamais la vente depuis ce champ : elle choisit un
            // client dans la liste si possible (sinon le texte reste "client de passage").
            e.preventDefault();
            if (resultats.style.display === 'block' && resultats._clients && resultats._clients.length > 0) {
                const idx = surbrillance >= 0 ? surbrillance : 0;
                choisirClient(resultats._clients[idx]);
            }
        }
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
    // Entrée dans les champs du nouveau client déclenche la création (tout au clavier).
    [ncNom, ncTelephone].forEach(function (champ) {
        champ.addEventListener('keydown', function (e) {
            if (e.key === 'Enter') {
                e.preventDefault();
                document.getElementById('ncEnregistrer').click();
            }
        });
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

<!-- Caisse rapide : scan code-barres + recherche produit au clavier (issue #13 — F5) -->
<script>
(function () {
    const ctx = '${pageContext.request.contextPath}';
    const scan = document.getElementById('caisseScan');
    const resultats = document.getElementById('caisseResultats');
    const statut = document.getElementById('caisseStatut');
    if (!scan) return;

    let debounce = null;
    let reqSeq = 0;          // ignore les réponses obsolètes
    let surbrillance = -1;   // index de l'élément surligné dans la liste

    function statutMsg(html, cssClass) {
        statut.className = 'd-block mt-1 ' + (cssClass || 'text-muted');
        statut.innerHTML = html;
    }

    function cacherResultats() {
        resultats.style.display = 'none';
        resultats.innerHTML = '';
        surbrillance = -1;
    }

    // Trouve la ligne déjà présente pour ce produit (pour cumuler la quantité).
    function ligneExistante(produitId) {
        const lignes = document.querySelectorAll('#produitsTable tbody tr');
        for (const ligne of lignes) {
            const select = ligne.querySelector('.produit-select');
            if (select && String(select.value) === String(produitId)) return ligne;
        }
        return null;
    }

    // Garantit que le produit scanné existe comme option du <select> des lignes
    // (cas rare : produit créé après le chargement de la page).
    function assurerOption(produit) {
        document.querySelectorAll('#produitsTable .produit-select').forEach(function (select) {
            if (!select.querySelector('option[value="' + produit.id + '"]')) {
                const opt = document.createElement('option');
                opt.value = produit.id;
                opt.dataset.prix = produit.prixUnitaire;
                opt.dataset.stock = produit.quantiteStock;
                opt.dataset.nom = produit.nom;
                opt.textContent = produit.nom + ' (Stock: ' + produit.quantiteStock + ')';
                select.appendChild(opt);
            }
        });
    }

    // Ajoute une ligne pour le produit, ou incrémente la quantité si déjà présent.
    // Ne vide pas le champ de scan : le vidage est fait par l'appelant au moment de
    // l'action (Entrée/clic), pour ne pas effacer un 2e code déjà en cours de frappe.
    function ajouterOuIncrementer(produit) {
        const nom = escapeHtml(produit.nom);
        const stock = produit.quantiteStock;
        let ligne = ligneExistante(produit.id);
        if (ligne) {
            const q = ligne.querySelector('.quantite');
            const courant = parseInt(q.value) || 0;
            if (stock != null && courant + 1 > stock) {
                statutMsg('<i class="bi bi-exclamation-triangle text-danger"></i> '
                    + nom + ' — stock insuffisant (max ' + stock + ')', 'text-danger');
                scan.focus();
                return;
            }
            q.value = courant + 1;
            updateLigneTotal(ligne);
            statutMsg('<i class="bi bi-check-circle text-success"></i> '
                + nom + ' — quantité ' + q.value, 'text-success');
        } else {
            if (stock != null && stock < 1) {
                statutMsg('<i class="bi bi-exclamation-triangle text-danger"></i> '
                    + nom + ' — en rupture de stock', 'text-danger');
                scan.focus();
                return;
            }
            assurerOption(produit);
            ligne = addNewLine({
                produitId: String(produit.id),
                prixUnitaire: produit.prixUnitaire,
                quantite: 1,
                index: indexProduit
            });
            indexProduit++;
            const q = ligne.querySelector('.quantite');
            if (stock != null) q.max = stock;
            statutMsg('<i class="bi bi-check-circle text-success"></i> Ajouté : ' + nom, 'text-success');
        }
        updateTotal();
        scan.focus();
    }

    function choisirResultat(produit) { ajouterOuIncrementer(produit); }

    function afficherResultats(produits) {
        resultats.innerHTML = '';
        surbrillance = -1;
        if (!produits || produits.length === 0) { cacherResultats(); return; }
        produits.forEach(function (p, i) {
            const item = document.createElement('button');
            item.type = 'button';
            item.className = 'list-group-item list-group-item-action d-flex justify-content-between';
            item.dataset.idx = i;
            item.innerHTML = '<span>' + escapeHtml(p.nom) + '</span>'
                + '<span class="text-muted">' + formatMoney(p.prixUnitaire)
                + ' · Stock ' + p.quantiteStock + '</span>';
            item.addEventListener('click', function () {
                scan.value = '';
                cacherResultats();
                choisirResultat(p);
            });
            resultats.appendChild(item);
        });
        resultats._produits = produits;
        resultats.style.display = 'block';
    }

    function escapeHtml(s) {
        const d = document.createElement('div');
        d.textContent = s == null ? '' : s;
        return d.innerHTML;
    }

    function majSurbrillance(delta) {
        const items = resultats.querySelectorAll('.list-group-item');
        if (items.length === 0) return;
        items.forEach(function (it) { it.classList.remove('active'); });
        surbrillance = (surbrillance + delta + items.length) % items.length;
        items[surbrillance].classList.add('active');
        items[surbrillance].scrollIntoView({ block: 'nearest' });
    }

    function rechercher(terme) {
        const seq = ++reqSeq;
        fetch(ctx + '/produits/api/recherche?q=' + encodeURIComponent(terme), {
            headers: { 'Accept': 'application/json' }
        })
            .then(function (r) { return r.ok ? r.json() : []; })
            .then(function (produits) {
                if (seq !== reqSeq) return;
                afficherResultats(produits);
            })
            .catch(cacherResultats);
    }

    // Scan : l'id (code-barres) est résolu côté serveur puis ajouté. Chaque scan
    // est indépendant : on n'applique PAS la logique d'obsolescence (reqSeq) ici,
    // sinon des scans rapides en rafale seraient silencieusement perdus.
    function resoudreParId(id) {
        fetch(ctx + '/produits/api/produit/' + encodeURIComponent(id), {
            headers: { 'Accept': 'application/json' }
        })
            .then(function (r) {
                if (r.status === 404) return null;
                return r.ok ? r.json() : null;
            })
            .then(function (produit) {
                if (produit) {
                    ajouterOuIncrementer(produit);
                } else {
                    statutMsg('<i class="bi bi-exclamation-triangle text-danger"></i> '
                        + 'Produit introuvable pour le code « ' + escapeHtml(id) + ' »', 'text-danger');
                    scan.focus();
                }
            })
            .catch(function () {
                statutMsg('<i class="bi bi-exclamation-triangle text-danger"></i> '
                    + 'Erreur de lecture du produit', 'text-danger');
                scan.focus();
            });
    }

    scan.addEventListener('input', function () {
        const terme = scan.value.trim();
        clearTimeout(debounce);
        // Un code-barres pur (chiffres) n'ouvre pas la liste : il sera résolu à Entrée.
        if (terme.length < 2 || /^\d+$/.test(terme)) { cacherResultats(); return; }
        debounce = setTimeout(function () { rechercher(terme); }, 200);
    });

    scan.addEventListener('keydown', function (e) {
        const items = resultats.querySelectorAll('.list-group-item');
        if (e.key === 'ArrowDown') { e.preventDefault(); majSurbrillance(1); return; }
        if (e.key === 'ArrowUp') { e.preventDefault(); majSurbrillance(-1); return; }
        if (e.key === 'Escape') { cacherResultats(); return; }
        if (e.key === 'Enter') {
            e.preventDefault(); // ne jamais soumettre le formulaire depuis ce champ
            clearTimeout(debounce); // annule une recherche en attente (liste obsolète)
            const terme = scan.value.trim();
            if (!terme) return;
            // 1) Un résultat de la liste est surligné -> on le choisit.
            if (resultats.style.display === 'block' && surbrillance >= 0
                && resultats._produits && resultats._produits[surbrillance]) {
                const p = resultats._produits[surbrillance];
                scan.value = ''; cacherResultats();
                choisirResultat(p);
                return;
            }
            // 2) Code-barres (chiffres uniquement) -> résolution par id. On vide le
            //    champ TOUT DE SUITE pour qu'un scan suivant reparte d'un champ propre.
            if (/^\d+$/.test(terme)) {
                scan.value = ''; cacherResultats();
                resoudreParId(terme);
                return;
            }
            // 3) Texte : on choisit le premier résultat disponible, sinon on cherche.
            if (resultats._produits && resultats._produits.length > 0) {
                const p = resultats._produits[0];
                scan.value = ''; cacherResultats();
                choisirResultat(p);
            } else {
                rechercher(terme);
            }
        }
    });

    document.addEventListener('click', function (e) {
        if (!resultats.contains(e.target) && e.target !== scan) cacherResultats();
    });

    // Empêche Entrée (dans les champs quantité/prix des lignes) de soumettre la
    // vente par accident ; renvoie plutôt le focus au champ de scan.
    document.getElementById('produitsTable').addEventListener('keydown', function (e) {
        if (e.key === 'Enter') {
            e.preventDefault();
            scan.focus();
            scan.select();
        }
    });

    // Garde-fou : aucune touche Entrée sur un champ texte ne soumet la vente par
    // accident (ex. champ client, montant payé). Seul Ctrl/Cmd+Entrée valide.
    const venteForm = document.getElementById('venteForm');
    if (venteForm) {
        venteForm.addEventListener('keydown', function (e) {
            if (e.key === 'Enter' && !e.ctrlKey && !e.metaKey
                && e.target && e.target.tagName === 'INPUT') {
                e.preventDefault();
            }
        });
    }

    // Raccourcis globaux : F2 scan, F3 client, Ctrl+Entrée valider.
    document.addEventListener('keydown', function (e) {
        if (e.key === 'F2') { e.preventDefault(); scan.focus(); scan.select(); return; }
        if (e.key === 'F3') {
            e.preventDefault();
            const c = document.getElementById('clientSearch');
            if (c) { c.focus(); c.select(); }
            return;
        }
        if (e.key === 'Enter' && (e.ctrlKey || e.metaKey)) {
            e.preventDefault();
            document.getElementById('venteForm').requestSubmit();
        }
    });

    // Focus initial sur le champ de scan pour une saisie 100 % clavier.
    window.addEventListener('DOMContentLoaded', function () { scan.focus(); });
})();
</script>
