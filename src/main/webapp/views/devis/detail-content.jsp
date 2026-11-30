<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>

<div class="container-fluid mt-4 mb-4">
    <c:import url="../fragments/messages.jsp"/>

    <div class="page-header">
        <h1 class="page-title">Devis ${devis.reference}</h1>
        <div class="btn-group">
            <a href="<c:url value='/devis/${devis.id}/pdf'/>" target="_blank" class="btn btn-primary">
                <i class="bi bi-printer"></i> Imprimer / PDF
            </a>
            <a href="<c:url value='/devis'/>" class="btn btn-secondary">
                <i class="bi bi-arrow-left"></i> Retour
            </a>
        </div>
    </div>

    <div class="row">
        <!-- Informations générales -->
        <div class="col-md-4 mb-4">
            <div class="card shadow h-100">
                <div class="card-header"><h5 class="mb-0">Informations générales</h5></div>
                <div class="card-body">
                    <table class="table table-sm">
                        <tr>
                            <th>Référence :</th>
                            <td><span class="fw-bold">${devis.reference}</span></td>
                        </tr>
                        <tr>
                            <th>Date :</th>
                            <td>${devis.dateDevisFormatted}</td>
                        </tr>
                        <tr>
                            <th>Validité :</th>
                            <td>
                                <c:choose>
                                    <c:when test="${not empty devis.dateExpirationFormatted}">${devis.dateExpirationFormatted}</c:when>
                                    <c:otherwise><span class="text-muted">—</span></c:otherwise>
                                </c:choose>
                            </td>
                        </tr>
                        <tr>
                            <th>Client :</th>
                            <td><c:out value="${devis.nomClient}"/></td>
                        </tr>
                        <tr>
                            <th>Vendeur :</th>
                            <td>${devis.utilisateurNomComplet}</td>
                        </tr>
                        <tr>
                            <th>Statut :</th>
                            <td>
                                <c:set var="statutClasse"
                                       value="${devis.statut == 'TRANSFORME' ? 'bg-success' : (devis.statut == 'EXPIRE' ? 'bg-secondary' : 'bg-info text-dark')}"/>
                                <span class="badge ${statutClasse}">${devis.statutLibelle}</span>
                            </td>
                        </tr>
                        <tr>
                            <th>Total :</th>
                            <td class="fw-bold fs-5"><fmt:formatNumber value="${devis.montantTotal}" pattern="#,##0"/> FCFA</td>
                        </tr>
                        <c:if test="${not empty devis.numeroFacture}">
                            <tr>
                                <th>Facture :</th>
                                <td><a href="<c:url value='/ventes/${devis.venteId}'/>">${devis.numeroFacture}</a></td>
                            </tr>
                        </c:if>
                    </table>
                </div>
            </div>
        </div>

        <!-- Produits -->
        <div class="col-md-8 mb-4">
            <div class="card shadow h-100">
                <div class="card-header"><h5 class="mb-0">Produits proposés</h5></div>
                <div class="card-body">
                    <div class="table-responsive">
                        <table class="table">
                            <thead>
                            <tr>
                                <th>Produit</th>
                                <th class="text-center">Quantité</th>
                                <th class="text-end">Prix unitaire</th>
                                <th class="text-end">Total</th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:forEach items="${devis.lignesDevis}" var="ligne">
                                <tr>
                                    <td>${ligne.produit.nom}</td>
                                    <td class="text-center">${ligne.quantite}</td>
                                    <td class="text-end"><fmt:formatNumber value="${ligne.prixUnitaire}" pattern="#,##0"/> FCFA</td>
                                    <td class="text-end"><fmt:formatNumber value="${ligne.montantTotal}" pattern="#,##0"/> FCFA</td>
                                </tr>
                            </c:forEach>
                            </tbody>
                            <tfoot>
                            <tr>
                                <td colspan="3" class="text-end fw-bold">Total :</td>
                                <td class="text-end fw-bold"><fmt:formatNumber value="${devis.montantTotal}" pattern="#,##0"/> FCFA</td>
                            </tr>
                            </tfoot>
                        </table>
                    </div>
                    <p class="text-muted small mb-0">
                        <i class="bi bi-info-circle"></i>
                        Ce devis n'a aucun effet sur le stock ni la comptabilité tant qu'il n'est pas transformé en facture.
                    </p>
                </div>
            </div>
        </div>
    </div>

    <!-- Transformation en facture -->
    <div class="row">
        <div class="col-md-6 mb-4">
            <div class="card shadow h-100">
                <div class="card-header"><h5 class="mb-0">Transformer en facture</h5></div>
                <div class="card-body">
                    <c:choose>
                        <c:when test="${devis.statut == 'TRANSFORME'}">
                            <p class="text-success mb-0">
                                <i class="bi bi-check-circle"></i>
                                Ce devis a été transformé en facture
                                <a href="<c:url value='/ventes/${devis.venteId}'/>">${devis.numeroFacture}</a>.
                            </p>
                        </c:when>
                        <c:otherwise>
                            <c:if test="${devis.statut == 'EXPIRE'}">
                                <div class="alert alert-warning py-2">
                                    <i class="bi bi-exclamation-triangle"></i>
                                    Ce devis est expiré. Vous pouvez tout de même le transformer pour honorer l'offre.
                                </div>
                            </c:if>
                            <p class="mb-3">
                                La transformation crée une facture : elle décrémente le stock et attribue un
                                numéro de facture. Le total facturé sera recalculé au prix de vente courant des produits.
                            </p>
                            <form action="<c:url value='/devis/${devis.id}/transformer'/>" method="post">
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
                                               min="0" step="1" value="${devis.montantTotal}">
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
                                <div class="text-end mt-3">
                                    <button type="submit" class="btn btn-primary">
                                        <i class="bi bi-receipt"></i> Transformer en facture
                                    </button>
                                </div>
                            </form>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>
        </div>
    </div>
</div>

<script>
    (function () {
        const total = ${empty devis.montantTotal ? 0 : devis.montantTotal};
        const champMontant = document.getElementById('montantPaye');
        const info = document.getElementById('reglementInfo');
        if (!champMontant) return;

        function sync() {
            const mode = (document.querySelector('input[name="modeReglement"]:checked') || {}).value || 'comptant';
            if (mode === 'comptant') {
                // Champ désactivé : non soumis. Le serveur applique alors le
                // total réel recalculé (prix de vente courant), ce qui évite
                // qu'un ancien total du devis soit pris pour un paiement partiel.
                champMontant.value = total;
                champMontant.readOnly = true;
                champMontant.disabled = true;
                info.textContent = 'La facture sera marquée « Payée » (payée au total facturé).';
            } else if (mode === 'credit') {
                champMontant.disabled = false;
                champMontant.value = 0;
                champMontant.readOnly = true;
                info.textContent = 'La facture sera marquée « Crédit » (un client enregistré est requis).';
            } else {
                champMontant.disabled = false;
                champMontant.readOnly = false;
                if (parseFloat(champMontant.value) >= total) champMontant.value = '';
                info.textContent = 'Saisissez le montant versé ; le reste sera dû (client enregistré requis).';
            }
        }

        document.querySelectorAll('input[name="modeReglement"]').forEach(function (r) {
            r.addEventListener('change', sync);
        });
        sync();

        // Empêche une double transformation par double-clic (complément du
        // verrou pessimiste côté serveur).
        const formTransfo = champMontant.closest('form');
        if (formTransfo) {
            formTransfo.addEventListener('submit', function () {
                const btn = formTransfo.querySelector('button[type="submit"]');
                if (btn) {
                    btn.disabled = true;
                    btn.innerHTML = '<i class="bi bi-hourglass-split"></i> Transformation...';
                }
            });
        }
    })();

    document.addEventListener('DOMContentLoaded', function () {
        setTimeout(function () {
            document.querySelectorAll('.alert').forEach(function (alert) {
                new bootstrap.Alert(alert).close();
            });
        }, 5000);
    });
</script>
