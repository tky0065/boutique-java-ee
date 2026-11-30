<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<%-- Accessibilité (issue #12) : chargé en tête du shell pour appliquer la
     préférence « grands caractères / contraste » AVANT le rendu (sans flash). --%>
<script src="<c:url value='/resources/js/a11y.js'/>"></script>

<div class="sidebar" id="appSidebar">
    <div class="sidebar-header">
        <a href="<c:url value='/dashboard'/>" class="sidebar-brand">
            <i class="bi bi-shop"></i> Gestion Boutique
        </a>
    </div>

    <nav class="sidebar-nav">
        <ul class="nav flex-column">
            <%-- Menu accessible à tous --%>
            <li class="nav-item">
                <a href="<c:url value='/dashboard'/>"
                   class="nav-link ${pageContext.request.requestURI.contains('/dashboard') ? 'active' : ''}">
                    <i class="bi bi-speedometer2"></i> Tableau de bord
                </a>
            </li>
            <%-- Menu Ventes (VENDEUR, ADMIN) --%>
            <c:if test="${sessionScope.userRole == 'VENDEUR' || sessionScope.userRole == 'ADMIN'}">
                <li class="nav-item">
                    <a href="<c:url value='/ventes'/>"
                       class="nav-link ${pageContext.request.requestURI.contains('/ventes') ? 'active' : ''}">
                        <i class="bi bi-cart"></i> Ventes
                    </a>
                </li>
            </c:if>
            <%-- Menu Devis (VENDEUR, ADMIN) — issue #16 F10 --%>
            <c:if test="${sessionScope.userRole == 'VENDEUR' || sessionScope.userRole == 'ADMIN'}">
                <li class="nav-item">
                    <a href="<c:url value='/devis'/>"
                       class="nav-link ${pageContext.request.requestURI.contains('/devis') ? 'active' : ''}">
                        <i class="bi bi-file-earmark-text"></i> Devis
                    </a>
                </li>
            </c:if>
            <%-- Menu Clients / annuaire (VENDEUR, ADMIN) --%>
            <c:if test="${sessionScope.userRole == 'VENDEUR' || sessionScope.userRole == 'ADMIN'}">
                <li class="nav-item">
                    <a href="<c:url value='/clients'/>"
                       class="nav-link ${pageContext.request.requestURI.contains('/clients') ? 'active' : ''}">
                        <i class="bi bi-people"></i> Clients
                    </a>
                </li>
            </c:if>
            <%-- Menu Créances (VENDEUR, ADMIN) — issue #15 F8 --%>
            <c:if test="${sessionScope.userRole == 'VENDEUR' || sessionScope.userRole == 'ADMIN'}">
                <li class="nav-item">
                    <a href="<c:url value='/creances'/>"
                       class="nav-link ${pageContext.request.requestURI.contains('/creances') ? 'active' : ''}">
                        <i class="bi bi-cash-stack"></i> Créances
                    </a>
                </li>
            </c:if>
            <%-- Menu SAV / garantie (VENDEUR, ADMIN) — issue #17 F2 --%>
            <c:if test="${sessionScope.userRole == 'VENDEUR' || sessionScope.userRole == 'ADMIN'}">
                <li class="nav-item">
                    <a href="<c:url value='/sav'/>"
                       class="nav-link ${pageContext.request.requestURI.contains('/sav') ? 'active' : ''}">
                        <i class="bi bi-tools"></i> SAV / Garantie
                    </a>
                </li>
            </c:if>
            <%-- Menu Produits (GESTIONNAIRE_STOCK, ADMIN) --%>
            <c:if test="${sessionScope.userRole == 'GESTIONNAIRE_STOCK' || sessionScope.userRole == 'ADMIN'}">
                <li class="nav-item">
                    <a href="<c:url value='/produits/liste'/>"
                       class="nav-link ${pageContext.request.requestURI.contains('/produits') ? 'active' : ''}">
                        <i class="bi bi-box"></i> Produits
                    </a>
                </li>
            </c:if>
            <%-- Menu Étiquettes code-barres (GESTIONNAIRE_STOCK, ADMIN) --%>
            <c:if test="${sessionScope.userRole == 'GESTIONNAIRE_STOCK' || sessionScope.userRole == 'ADMIN'}">
                <li class="nav-item">
                    <a href="<c:url value='/etiquettes'/>"
                       class="nav-link py-2 px-2 ${pageContext.request.requestURI.contains('/etiquettes') ? 'active' : ''}">
                        <i class="bi bi-upc-scan"></i> Étiquettes
                    </a>
                </li>
            </c:if>
            <%-- Menu Livraisons (GESTIONNAIRE_STOCK, ADMIN) --%>
            <c:if test="${sessionScope.userRole == 'GESTIONNAIRE_STOCK' || sessionScope.userRole == 'ADMIN'}">
                <li class="nav-item">
                    <a href="<c:url value='/livraisons'/>"
                       class="nav-link ${pageContext.request.requestURI.contains('/livraisons') ? 'active' : ''}">
                        <i class="bi bi-truck"></i> Livraisons
                    </a>
                </li>
            </c:if>
            <%-- Menu Historique (tous) --%>
            <li class="nav-item">
                <a href="<c:url value='/historique'/>"
                   class="nav-link ${pageContext.request.requestURI.contains('/historique') ? 'active' : ''}">
                    <i class="bi bi-clock-history"></i> Historique
                </a>
            </li>
            <%-- Menu Rapports (ADMIN) --%>
            <c:if test="${sessionScope.userRole == 'ADMIN'}">
                <li class="nav-item">
                    <a href="<c:url value='/rapports'/>"
                       class="nav-link ${pageContext.request.requestURI.contains('/rapports') ? 'active' : ''}">
                        <i class="bi bi-file-earmark-text"></i> Rapports
                    </a>
                </li>
            </c:if>
            <%-- Menu Clôture de caisse / rapport Z (ADMIN) — issue #21 F12 --%>
            <c:if test="${sessionScope.userRole == 'ADMIN'}">
                <li class="nav-item">
                    <a href="<c:url value='/cloture'/>"
                       class="nav-link ${pageContext.request.requestURI.contains('/cloture') ? 'active' : ''}">
                        <i class="bi bi-cash-coin"></i> Clôture de caisse
                    </a>
                </li>
            </c:if>
            <%-- Menu Alertes (GESTIONNAIRE_STOCK, ADMIN) --%>
            <c:if test="${sessionScope.userRole == 'GESTIONNAIRE_STOCK' || sessionScope.userRole == 'ADMIN'}">
                <li class="nav-item">
                    <a href="<c:url value='/alertes'/>"
                       class="nav-link ${pageContext.request.requestURI.contains('/alertes') ? 'active' : ''}">
                        <i class="bi bi-exclamation-triangle"></i> Alertes
                    </a>
                </li>
            </c:if>
            <%-- Administration (ADMIN) --%>
            <c:if test="${sessionScope.userRole == 'ADMIN'}">
                <li class="nav-item">
                    <a href="<c:url value='/utilisateurs'/>"
                       class="nav-link ${pageContext.request.requestURI.contains('/utilisateurs') ? 'active' : ''}">
                        <i class="bi bi-people"></i> Utilisateurs
                    </a>
                </li>
                <li class="nav-item">
                    <a href="<c:url value='/sauvegardes'/>"
                       class="nav-link ${pageContext.request.requestURI.contains('/sauvegardes') ? 'active' : ''}">
                        <i class="bi bi-shield-check"></i> Sauvegardes
                    </a>
                </li>
                <li class="sidebar-separator"></li>
                <li class="nav-item">
                    <a href="<c:url value='/profile'/>"
                       class="nav-link ${pageContext.request.requestURI.contains('/profile') ? 'active' : ''}">
                        <i class="bi bi-person-circle"></i> Mon profil
                    </a>
                </li>
                <li class="nav-item">
                    <a href="<c:url value='/auth/logout'/>" class="nav-link logout-link">
                        <i class="bi bi-box-arrow-right"></i> Déconnexion
                    </a>
                </li>
            </c:if>
        </ul>
    </nav>
</div>
