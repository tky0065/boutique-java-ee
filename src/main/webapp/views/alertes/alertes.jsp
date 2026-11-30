<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>


<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Gestion Boutique - Ventes</title>

    <!-- Bootstrap CSS -->
    <link href="<c:url value='/resources/css/bootstrap.min.css'/>" rel="stylesheet">
    <!-- Bootstrap Icons -->
    <link href="<c:url value='/resources/css/bootstrap-icons.css'/>" rel="stylesheet">
    <!-- Système de design (tokens + composants) -->
    <link href="<c:url value='/resources/css/theme.css'/>" rel="stylesheet">
    <!-- Shell de l'application -->
    <link href="<c:url value='/resources/css/dashboard.css'/>" rel="stylesheet">
</head>
<body>
<div class="dashboard-container mt-4 mb-5">
    <!-- Sidebar -->
    <c:import url="../layout/sidebar.jsp"/>

    <div class="main-content">
        <!-- Header -->
        <c:import url="../layout/header.jsp"/>

<div class="container-fluid">
    <!-- Messages flash -->
    <c:import url="../fragments/messages.jsp"/>
    <!-- En-tête -->
    <div class="page-header">
        <h1 class="page-title">Alertes Stock</h1>
        <div class="btn-group">
            <button type="button" class="btn btn-outline-secondary" onclick="markAllAsRead()">
                <i class="bi bi-check-all"></i> Marquer tout comme lu
            </button>
        </div>
    </div>

    <!-- Liste des alertes -->
    <div class="table-card">
        <div class="table-responsive">
            <table class="table table-hover">
                    <thead>
                    <tr>
                        <th>Produit</th>
                        <th>Stock Actuel</th>
                        <th>Seuil d'Alerte</th>
                        <th>Statut</th>
                        <th>Actions</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="alerte" items="${alertes}">
                        <tr>
                            <td>${alerte.nom}</td>
                            <td class="text-center">
                                    <span class="status-badge ${alerte.quantiteStock == 0 ? 'is-danger' : 'is-warning'}">
                                            ${alerte.quantiteStock}
                                    </span>
                            </td>
                            <td class="text-center">${alerte.seuilAlerte}</td>
                            <td>
                                <c:choose>
                                    <c:when test="${alerte.quantiteStock == 0}">
                                        <span class="status-badge is-danger">Rupture de stock</span>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="status-badge is-warning">Stock faible</span>
                                    </c:otherwise>
                                </c:choose>
                            </td>
                            <td>
                                <a href="<c:url value='/produits/editer/${alerte.produitId}'/>"
                                   class="btn btn-sm btn-outline-primary">
                                    <i class="bi bi-plus-circle"></i> Commander
                                </a>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </div>
</div>
<!-- Footer -->
<c:import url="../layout/footer.jsp"/>
</div>
</div>

<!-- Scripts -->
<!-- Scripts -->
<script src="<c:url value='/resources/js/popper.min.js'/>"></script>
<script src="<c:url value='/resources/js/bootstrap.bundle.min.js'/>"></script>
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
</body>