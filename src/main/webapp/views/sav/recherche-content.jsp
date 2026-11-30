<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>

<div class="container-fluid mt-4 mb-4">
    <!-- Messages flash -->
    <c:import url="../fragments/messages.jsp"/>

    <!-- En-tête -->
    <div class="page-header">
        <h1 class="page-title"><i class="bi bi-tools"></i> Service après-vente</h1>
        <p class="text-muted mb-0">
            Retrouvez une vente à partir d'un numéro de série et vérifiez l'état de la garantie.
        </p>
    </div>

    <!-- Formulaire de recherche -->
    <div class="card shadow mb-4">
        <div class="card-body">
            <form action="<c:url value='/sav'/>" method="get" class="row g-2 align-items-end">
                <div class="col-md-9">
                    <label for="numeroSerie" class="form-label">Numéro de série</label>
                    <div class="input-group">
                        <span class="input-group-text"><i class="bi bi-upc-scan"></i></span>
                        <input type="text" class="form-control" id="numeroSerie" name="numeroSerie"
                               value="${fn:escapeXml(numeroSerie)}" autofocus
                               placeholder="Saisir ou scanner le numéro de série...">
                    </div>
                </div>
                <div class="col-md-3 d-grid">
                    <button type="submit" class="btn btn-primary">
                        <i class="bi bi-search"></i> Rechercher
                    </button>
                </div>
            </form>
        </div>
    </div>

    <!-- Résultats -->
    <c:if test="${rechercheEffectuee}">
        <c:choose>
            <c:when test="${empty resultats}">
                <div class="alert alert-warning">
                    <i class="bi bi-exclamation-triangle"></i>
                    Aucune vente trouvée pour le numéro de série
                    « <strong><c:out value="${numeroSerie}"/></strong> ».
                </div>
            </c:when>
            <c:otherwise>
                <c:forEach items="${resultats}" var="r">
                    <div class="card shadow mb-3">
                        <div class="card-header d-flex justify-content-between align-items-center">
                            <h5 class="mb-0">
                                <i class="bi bi-upc"></i> N° série :
                                <span class="fw-bold"><c:out value="${r.numeroSerie}"/></span>
                            </h5>
                            <c:choose>
                                <c:when test="${!r.aGarantie}">
                                    <span class="badge bg-secondary">
                                        <i class="bi bi-dash-circle"></i> Pas de garantie
                                    </span>
                                </c:when>
                                <c:when test="${r.sousGarantie}">
                                    <span class="badge bg-success">
                                        <i class="bi bi-shield-check"></i> Sous garantie
                                    </span>
                                </c:when>
                                <c:otherwise>
                                    <span class="badge bg-danger">
                                        <i class="bi bi-shield-x"></i> Garantie expirée
                                    </span>
                                </c:otherwise>
                            </c:choose>
                        </div>
                        <div class="card-body">
                            <div class="row">
                                <div class="col-md-6">
                                    <table class="table table-sm mb-0">
                                        <tr>
                                            <th>Produit :</th>
                                            <td><c:out value="${r.produitNom}"/></td>
                                        </tr>
                                        <tr>
                                            <th>N° Facture :</th>
                                            <td>
                                                <c:choose>
                                                    <c:when test="${not empty r.numeroFacture}">
                                                        <span class="fw-bold"><c:out value="${r.numeroFacture}"/></span>
                                                    </c:when>
                                                    <c:otherwise><span class="text-muted">—</span></c:otherwise>
                                                </c:choose>
                                            </td>
                                        </tr>
                                        <tr>
                                            <th>Date de vente :</th>
                                            <td><c:out value="${r.dateVenteFormatted}"/></td>
                                        </tr>
                                    </table>
                                </div>
                                <div class="col-md-6">
                                    <table class="table table-sm mb-0">
                                        <tr>
                                            <th>Client :</th>
                                            <td><c:out value="${r.nomClient}"/></td>
                                        </tr>
                                        <tr>
                                            <th>Téléphone :</th>
                                            <td><c:out value="${r.clientTelephone}" default="—"/></td>
                                        </tr>
                                        <tr>
                                            <th>Garantie :</th>
                                            <td>
                                                <c:choose>
                                                    <c:when test="${r.aGarantie}">
                                                        <c:out value="${r.dureeGarantieMois}"/> mois
                                                        — expire le <strong><c:out value="${r.dateExpirationFormatted}"/></strong>
                                                    </c:when>
                                                    <c:otherwise><span class="text-muted">—</span></c:otherwise>
                                                </c:choose>
                                            </td>
                                        </tr>
                                    </table>
                                </div>
                            </div>
                            <div class="text-end mt-3">
                                <a href="<c:url value='/ventes/${r.venteId}'/>" class="btn btn-outline-primary btn-sm">
                                    <i class="bi bi-receipt"></i> Voir la vente
                                </a>
                            </div>
                        </div>
                    </div>
                </c:forEach>
            </c:otherwise>
        </c:choose>
    </c:if>
</div>

<script>
    // Auto-dismiss alerts after 5 seconds
    document.addEventListener('DOMContentLoaded', function () {
        setTimeout(function () {
            document.querySelectorAll('.alert').forEach(function (alert) {
                if (alert.classList.contains('alert-dismissible') || alert.querySelector('.btn-close')) {
                    new bootstrap.Alert(alert).close();
                }
            });
        }, 5000);
    });
</script>
