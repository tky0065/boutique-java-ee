<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>

<div class="container-fluid mt-4 mb-4">
    <!-- Messages flash -->
    <c:import url="../fragments/messages.jsp"/>
    <!-- En-tête -->
    <div class="page-header">
        <h1 class="page-title">Détails de la Vente
            <c:choose>
                <c:when test="${not empty vente.numeroFacture}">${vente.numeroFacture}</c:when>
                <c:otherwise>#${vente.id}</c:otherwise>
            </c:choose>
        </h1>
        <div class="btn-group">
            <a href="<c:url value='/tickets/${vente.id}'/>" class="btn btn-primary">
                <i class="bi bi-receipt"></i> Imprimer Ticket
            </a>
            <%-- Facture PDF partageable (issue #14 — F6) --%>
            <a href="<c:url value='/factures/${vente.id}/pdf'/>" class="btn btn-outline-primary"
               title="Télécharger la facture au format A5">
                <i class="bi bi-file-earmark-pdf"></i> Facture PDF
            </a>
            <a href="<c:url value='/factures/${vente.id}/pdf?format=A4'/>" class="btn btn-outline-primary"
               title="Télécharger la facture au format A4">
                <i class="bi bi-file-earmark-pdf"></i> PDF A4
            </a>
            <a href="<c:out value='${whatsappUrl}'/>" target="_blank" rel="noopener noreferrer"
               class="btn btn-success" title="Partager le récapitulatif via WhatsApp (joindre le PDF téléchargé)">
                <i class="bi bi-whatsapp"></i> Partager WhatsApp
            </a>
            <a href="<c:url value='/ventes'/>" class="btn btn-secondary">
                <i class="bi bi-arrow-left"></i> Retour
            </a>
        </div>
    </div>

    <div class="row">
        <!-- Informations générales -->
        <div class="col-md-4 mb-4">
            <div class="card shadow h-100">
                <div class="card-header">
                    <h5 class="mb-0">Informations générales</h5>
                </div>
                <div class="card-body">
                    <table class="table table-sm">
                        <tr>
                            <th>N° Facture :</th>
                            <td>
                                <c:choose>
                                    <c:when test="${not empty vente.numeroFacture}">
                                        <span class="fw-bold">${vente.numeroFacture}</span>
                                    </c:when>
                                    <c:otherwise><span class="text-muted">—</span></c:otherwise>
                                </c:choose>
                            </td>
                        </tr>
                        <tr>
                            <th>Date :</th>
                            <td>
                               ${vente.dateVenteFormatted}
                            </td>
                        </tr>
                        <tr>
                            <th>Client :</th>
                            <td><c:out value="${vente.nomClient}"/></td>
                        </tr>
                        <tr>
                            <th>Vendeur :</th>
                            <td>${vente.utilisateurNomComplet} </td>
                        </tr>
                        <tr>
                            <th>Total :</th>
                            <td class="fw-bold fs-5">
                                <fmt:formatNumber value="${vente.montantTotal}" pattern="#,##0"/> FCFA
                            </td>
                        </tr>
                        <%-- Règlement (issue #15 — F8) --%>
                        <c:set var="statutClasse"
                               value="${vente.statut == 'PAYEE' ? 'bg-success' : (vente.statut == 'PARTIELLE' ? 'bg-warning text-dark' : 'bg-danger')}"/>
                        <tr>
                            <th>Statut :</th>
                            <td><span class="badge ${statutClasse}">${vente.statutLibelle}</span></td>
                        </tr>
                        <tr>
                            <th>Payé :</th>
                            <td><fmt:formatNumber value="${vente.montantPaye}" pattern="#,##0"/> FCFA</td>
                        </tr>
                        <tr>
                            <th>Reste dû :</th>
                            <td class="fw-bold ${vente.resteDu > 0 ? 'text-danger' : 'text-success'}">
                                <fmt:formatNumber value="${vente.resteDu}" pattern="#,##0"/> FCFA
                            </td>
                        </tr>
                    </table>
                </div>
            </div>
        </div>

        <!-- Liste des produits -->
        <div class="col-md-8 mb-4">
            <div class="card shadow h-100">
                <div class="card-header">
                    <h5 class="mb-0">Produits vendus</h5>
                </div>
                <div class="card-body">
                    <div class="table-responsive">
                        <table class="table">
                            <thead>
                            <tr>
                                <th>Produit</th>
                                <th class="text-center">Quantité</th>
                                <th class="text-end">Prix unitaire</th>
                                <th class="text-end">Total</th>
                                <%-- Marge : réservée au Gérant (ADMIN) --%>
                                <c:if test="${sessionScope.userRole == 'ADMIN'}">
                                    <th class="text-end">Marge</th>
                                </c:if>
                            </tr>
                            </thead>
                            <tbody>
                            <c:set var="margeTotale" value="${0}"/>
                            <c:forEach items="${vente.lignesVente}" var="ligne">
                                <c:set var="margeLigne"
                                       value="${(ligne.prixUnitaire - (empty ligne.produit.prixAchat ? 0 : ligne.produit.prixAchat)) * ligne.quantite}"/>
                                <c:set var="margeTotale" value="${margeTotale + margeLigne}"/>
                                <tr>
                                    <td>
                                        ${ligne.produit.nom}
                                        <%-- Numéros de série de la ligne (issue #17 — F2 SAV) --%>
                                        <c:if test="${not empty ligne.numerosSerie}">
                                            <div class="small text-muted mt-1">
                                                <i class="bi bi-upc"></i>
                                                N° série :
                                                <c:forEach items="${ligne.numerosSerie}" var="ns" varStatus="s">
                                                    <span class="badge bg-light text-dark border"><c:out value="${ns}"/></span>
                                                </c:forEach>
                                            </div>
                                        </c:if>
                                    </td>
                                    <td class="text-center">${ligne.quantite}</td>
                                    <td class="text-end">
                                        <fmt:formatNumber value="${ligne.prixUnitaire}" pattern="#,##0"/> FCFA
                                    </td>
                                    <td class="text-end">
                                        <fmt:formatNumber value="${ligne.montantTotal}" pattern="#,##0"/> FCFA
                                    </td>
                                    <c:if test="${sessionScope.userRole == 'ADMIN'}">
                                        <td class="text-end ${margeLigne >= 0 ? 'text-success' : 'text-danger'}">
                                            <fmt:formatNumber value="${margeLigne}" pattern="#,##0"/> FCFA
                                        </td>
                                    </c:if>
                                </tr>
                            </c:forEach>
                            </tbody>
                            <tfoot>
                            <tr>
                                <td colspan="3" class="text-end fw-bold">Total :</td>
                                <td class="text-end fw-bold">
                                    <fmt:formatNumber value="${vente.montantTotal}" pattern="#,##0"/> FCFA
                                </td>
                                <c:if test="${sessionScope.userRole == 'ADMIN'}">
                                    <td class="text-end fw-bold ${margeTotale >= 0 ? 'text-success' : 'text-danger'}">
                                        <fmt:formatNumber value="${margeTotale}" pattern="#,##0"/> FCFA
                                    </td>
                                </c:if>
                            </tr>
                            </tfoot>
                        </table>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <!-- Règlement : historique des versements + encaissement (issue #15 — F8) -->
    <div class="row">
        <div class="col-md-7 mb-4">
            <div class="card shadow h-100">
                <div class="card-header"><h5 class="mb-0">Historique des paiements</h5></div>
                <div class="card-body">
                    <c:choose>
                        <c:when test="${empty vente.paiements}">
                            <p class="text-muted mb-0"><i class="bi bi-info-circle"></i> Aucun versement enregistré.</p>
                        </c:when>
                        <c:otherwise>
                            <div class="table-responsive">
                                <table class="table table-sm">
                                    <thead>
                                    <tr>
                                        <th>Date</th>
                                        <th>Moyen</th>
                                        <th>Référence</th>
                                        <th class="text-end">Montant</th>
                                    </tr>
                                    </thead>
                                    <tbody>
                                    <c:forEach items="${vente.paiements}" var="p">
                                        <tr>
                                            <td>${p.datePaiementFormatted}</td>
                                            <td>${p.moyenPaiementLibelle}</td>
                                            <td><c:out value="${p.reference}" default="—"/></td>
                                            <td class="text-end">
                                                <fmt:formatNumber value="${p.montant}" pattern="#,##0"/> FCFA
                                            </td>
                                        </tr>
                                    </c:forEach>
                                    </tbody>
                                    <tfoot>
                                    <tr>
                                        <td colspan="3" class="text-end fw-bold">Total payé :</td>
                                        <td class="text-end fw-bold">
                                            <fmt:formatNumber value="${vente.montantPaye}" pattern="#,##0"/> FCFA
                                        </td>
                                    </tr>
                                    </tfoot>
                                </table>
                            </div>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>
        </div>

        <div class="col-md-5 mb-4">
            <div class="card shadow h-100">
                <div class="card-header"><h5 class="mb-0">Encaisser un versement</h5></div>
                <div class="card-body">
                    <c:set var="peutEncaisser"
                           value="${sessionScope.userRole == 'VENDEUR' || sessionScope.userRole == 'ADMIN'}"/>
                    <c:choose>
                        <c:when test="${vente.resteDu > 0 && peutEncaisser}">
                            <p class="mb-3">
                                Reste dû :
                                <span class="fw-bold text-danger">
                                    <fmt:formatNumber value="${vente.resteDu}" pattern="#,##0"/> FCFA
                                </span>
                            </p>
                            <form action="<c:url value='/ventes/${vente.id}/paiements'/>" method="post">
                                <div class="mb-3">
                                    <label for="montantVersement" class="form-label">Montant (FCFA)</label>
                                    <input type="number" class="form-control" id="montantVersement"
                                           name="montant" min="1" step="1"
                                           max="${vente.resteDu}" required>
                                </div>
                                <div class="mb-3">
                                    <label for="moyenVersement" class="form-label">Moyen de paiement</label>
                                    <select class="form-select" id="moyenVersement" name="moyenPaiement">
                                        <option value="ESPECES">Espèces</option>
                                        <option value="ORANGE_MONEY">Orange Money</option>
                                        <option value="MOOV_MONEY">Moov Money</option>
                                        <option value="WAVE">Wave</option>
                                        <option value="SANK">Sank Money</option>
                                    </select>
                                </div>
                                <div class="mb-3">
                                    <label for="referenceVersement" class="form-label">Référence (mobile money)</label>
                                    <input type="text" class="form-control" id="referenceVersement"
                                           name="reference" maxlength="100" placeholder="Facultatif">
                                </div>
                                <button type="submit" class="btn btn-primary w-100">
                                    <i class="bi bi-cash-coin"></i> Enregistrer le versement
                                </button>
                            </form>
                        </c:when>
                        <c:when test="${vente.resteDu > 0}">
                            <p class="mb-0">
                                Reste dû :
                                <span class="fw-bold text-danger">
                                    <fmt:formatNumber value="${vente.resteDu}" pattern="#,##0"/> FCFA
                                </span>
                                <br><span class="text-muted small">Encaissement réservé au vendeur / gérant.</span>
                            </p>
                        </c:when>
                        <c:otherwise>
                            <p class="text-success mb-0">
                                <i class="bi bi-check-circle"></i> Cette vente est entièrement réglée.
                            </p>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>
        </div>
    </div>

    <!-- Aperçu du ticket -->
    <div class="row w-100 my-4">
        <div class="col-md-8 col-lg-6 mx-auto">
            <div class="card shadow-lg border-0">
                <!-- En-tête du ticket -->
                <div class="card-header bg-primary text-white">
                    <h5 class="mb-0 text-center">Aperçu du Ticket</h5>
                </div>
                <!-- Contenu du ticket -->
                <div class="card-body p-4">
                    <iframe
                            src="<c:url value='/tickets/${vente.id}/preview'/>"
                            style="width: 100%; height: 400px; border: 1px solid #ddd; border-radius: 8px;"
                            class="shadow-sm">
                    </iframe>
                </div>
                <!-- Bouton d'impression -->
                <div class="card-footer bg-light text-center">
                    <button
                            type="button"
                            class="btn btn-primary px-4 py-2 shadow-sm"
                            onclick="window.frames[0].print()">
                        <i class="bi bi-printer me-2"></i> Imprimer
                    </button>
                </div>
            </div>
        </div>
    </div>

</div>
<script>
    // Auto-dismiss alerts after 5 seconds
    document.addEventListener('DOMContentLoaded', function() {
        setTimeout(function() {
            var alerts = document.querySelectorAll('.alert');
            alerts.forEach(function(alert) {
                var bsAlert = new bootstrap.Alert(alert);
                bsAlert.close();
            });
        }, 5000);
    });
</script>