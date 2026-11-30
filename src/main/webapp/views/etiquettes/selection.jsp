<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ page import="com.enokdev.boutique.utils.StringUtils" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Gestion Boutique - Étiquettes</title>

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
<div class="dashboard-container">
    <!-- Sidebar -->
    <c:import url="../layout/sidebar.jsp"/>

    <div class="main-content">
        <!-- Header -->
        <c:import url="../layout/header.jsp"/>

        <!-- Main Content Area -->
        <div class="content-wrapper">
            <div class="container-fluid mb-5 mt-5">

                <div class="d-flex justify-content-between align-items-center mb-4">
                    <h1 class="h3 mb-0">Étiquettes code-barres / prix</h1>
                    <a href="<c:url value='/produits/liste'/>" class="btn btn-outline-secondary">
                        <i class="bi bi-arrow-left"></i> Retour aux produits
                    </a>
                </div>

                <c:if test="${param.erreur == 'aucun'}">
                    <div class="alert alert-warning" role="alert">
                        <i class="bi bi-exclamation-triangle"></i>
                        Sélectionnez au moins un produit pour générer les étiquettes.
                    </div>
                </c:if>

                <div class="alert alert-info" role="alert">
                    <i class="bi bi-info-circle"></i>
                    Cochez les produits à étiqueter, indiquez le nombre d'exemplaires, puis
                    générez le PDF. Le code-barres (Code 128) encode l'identifiant du produit
                    et peut être scanné dans le champ de recherche.
                </div>

                <form method="post" action="<c:url value='/etiquettes/pdf'/>">
                    <div class="card shadow-sm">
                        <div class="card-body">
                            <div class="table-responsive">
                                <table class="table table-hover align-middle">
                                    <thead class="table-light">
                                    <tr>
                                        <th style="width: 3rem;" class="text-center">
                                            <input type="checkbox" class="form-check-input"
                                                   id="toutCocher" title="Tout cocher">
                                        </th>
                                        <th>Produit</th>
                                        <th class="text-end">Prix</th>
                                        <th class="text-center" style="width: 8rem;">Quantité</th>
                                    </tr>
                                    </thead>
                                    <tbody>
                                    <c:forEach items="${produits}" var="produit">
                                        <tr>
                                            <td class="text-center">
                                                <input type="checkbox" class="form-check-input case-produit"
                                                       name="ids" value="${produit.id}">
                                            </td>
                                            <td><c:out value="${StringUtils.truncate(produit.nom, 40)}"/></td>
                                            <td class="text-end">
                                                <fmt:formatNumber value="${produit.prixUnitaire}" pattern="#,##0"/> FCFA
                                            </td>
                                            <td class="text-center">
                                                <input type="number" class="form-control form-control-sm text-center"
                                                       name="qte_${produit.id}" value="1" min="1" max="100">
                                            </td>
                                        </tr>
                                    </c:forEach>
                                    <c:if test="${empty produits}">
                                        <tr>
                                            <td colspan="4" class="text-center text-muted py-4">
                                                Aucun produit disponible.
                                            </td>
                                        </tr>
                                    </c:if>
                                    </tbody>
                                </table>
                            </div>
                        </div>
                        <div class="card-footer d-flex justify-content-end">
                            <button type="submit" class="btn btn-primary" ${empty produits ? 'disabled' : ''}>
                                <i class="bi bi-printer"></i> Générer le PDF d'étiquettes
                            </button>
                        </div>
                    </div>
                </form>

            </div>
        </div>

        <!-- Footer -->
        <div class=" "><c:import url="../layout/footer.jsp"/></div>
    </div>
</div>
<!-- Scripts -->
<script src="<c:url value='/resources/js/popper.min.js'/>"></script>
<script src="<c:url value='/resources/js/bootstrap.bundle.min.js'/>"></script>
<script>
    document.getElementById('toutCocher').addEventListener('change', function () {
        document.querySelectorAll('.case-produit').forEach(function (c) {
            c.checked = document.getElementById('toutCocher').checked;
        });
    });
</script>
</body>
</html>
