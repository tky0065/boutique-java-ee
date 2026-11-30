<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Gestion Boutique - ${param.title}</title>

    <!-- Bootstrap CSS -->
    <link href="<c:url value='/resources/css/bootstrap.min.css'/>" rel="stylesheet">
    <!-- Bootstrap Icons -->
    <link href="<c:url value='/resources/css/bootstrap-icons.css'/>" rel="stylesheet">
    <!-- Système de design (tokens + composants) -->
    <link href="<c:url value='/resources/css/theme.css'/>" rel="stylesheet">
    <!-- Shell de l'application -->
    <link href="<c:url value='/resources/css/dashboard.css'/>" rel="stylesheet">
    <script src="<c:url value='/resources/js/chart.js'/>"></script>

</head>
<body>
<div class="dashboard-container">
    <!-- Sidebar -->
    <jsp:include page="sidebar.jsp"/>

    <!-- Voile d'arrière-plan (barre latérale en mobile) -->
    <div class="sidebar-backdrop" hidden></div>

    <div class="main-content">
        <!-- Header -->
        <jsp:include page="header.jsp"/>

        <!-- Main Content Area -->
        <div class="content-wrapper">
            <jsp:include page="views/${content}.jsp"/>
        </div>

        <!-- Footer -->
        <jsp:include page="footer.jsp"/>
    </div>
</div>

<!-- Bouton retour en haut -->
<button id="scrollToTop" class="btn btn-primary rounded-circle position-fixed"
        style="bottom: 20px; right: 20px; display: none;"
        title="Retour en haut">
    <i class="bi bi-arrow-up"></i>
</button>

<!-- Conteneur pour les notifications -->
<div class="notifications-container position-fixed"
     style="top: 20px; right: 20px; z-index: 1050;"></div>
<!-- Scripts -->
<script src="<c:url value='/resources/js/popper.min.js'/>"></script>
<script src="<c:url value='/resources/js/bootstrap.bundle.min.js'/>"></script>
<script>
    // Bascule de la barre latérale sur petits écrans
    (function () {
        var sidebar = document.getElementById('appSidebar');
        var toggle = document.querySelector('.sidebar-toggle');
        var backdrop = document.querySelector('.sidebar-backdrop');
        if (!sidebar || !toggle) return;

        function open() {
            sidebar.classList.add('active');
            if (backdrop) backdrop.hidden = false;
            toggle.setAttribute('aria-expanded', 'true');
        }
        function close() {
            sidebar.classList.remove('active');
            if (backdrop) backdrop.hidden = true;
            toggle.setAttribute('aria-expanded', 'false');
        }
        toggle.addEventListener('click', function () {
            sidebar.classList.contains('active') ? close() : open();
        });
        if (backdrop) backdrop.addEventListener('click', close);
        document.addEventListener('keydown', function (e) {
            if (e.key === 'Escape') close();
        });
    })();
</script>
</body>
</html>