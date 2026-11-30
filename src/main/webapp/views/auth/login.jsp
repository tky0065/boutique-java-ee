<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Gestion Boutique — Connexion</title>
    <link href="<c:url value='/resources/css/bootstrap.min.css'/>" rel="stylesheet">
    <link href="<c:url value='/resources/css/bootstrap-icons.css'/>" rel="stylesheet">
    <link href="<c:url value='/resources/css/theme.css'/>" rel="stylesheet">
    <link href="<c:url value='/resources/css/auth.css'/>" rel="stylesheet">
</head>
<body class="auth-body">

<div class="auth-shell">
    <!-- Panneau de marque -->
    <aside class="auth-brand">
        <div class="auth-brand-mark">
            <i class="bi bi-shop"></i>
            <span>Gestion Boutique</span>
        </div>

        <div class="auth-brand-lead">
            <h1>Votre boutique, tenue au cordeau.</h1>
            <p>Ventes, stock, livraisons et rapports réunis dans un seul outil clair, pensé pour le comptoir.</p>
        </div>

        <ul class="auth-brand-points">
            <li><i class="bi bi-cart-check"></i> Enregistrez vos ventes en quelques secondes</li>
            <li><i class="bi bi-box-seam"></i> Gardez l'œil sur le stock et les alertes</li>
            <li><i class="bi bi-graph-up-arrow"></i> Suivez l'activité avec des rapports lisibles</li>
        </ul>
    </aside>

    <!-- Zone formulaire -->
    <main class="auth-form-side">
        <div class="auth-card">
            <div class="auth-card-head">
                <h2>Connexion</h2>
                <p>Saisissez vos identifiants pour accéder à votre espace.</p>
            </div>

            <c:import url="../fragments/messages.jsp"/>

            <form action="<c:url value='/auth/login'/>" method="post">
                <div class="mb-3">
                    <label for="identifiant" class="form-label">Identifiant</label>
                    <div class="input-group">
                        <span class="input-group-text"><i class="bi bi-person"></i></span>
                        <input type="text" class="form-control" id="identifiant" name="identifiant"
                               autocomplete="username" autofocus required>
                    </div>
                </div>
                <div class="mb-4">
                    <label for="motDePasse" class="form-label">Mot de passe</label>
                    <div class="input-group">
                        <span class="input-group-text"><i class="bi bi-lock"></i></span>
                        <input type="password" class="form-control" id="motDePasse" name="motDePasse"
                               autocomplete="current-password" required>
                    </div>
                </div>
                <div class="d-grid gap-2">
                    <button type="submit" class="btn btn-primary btn-lg">Se connecter</button>
                </div>
            </form>

            <p class="auth-meta">
                Pas encore de compte ?
                <a href="${pageContext.request.contextPath}/auth/register">Créer un compte</a>
            </p>
        </div>
    </main>
</div>

<script src="<c:url value='/resources/js/popper.min.js'/>"></script>
<script src="<c:url value='/resources/js/bootstrap.bundle.min.js'/>"></script>
<script>
    // Fermeture automatique des alertes après 6 secondes
    document.addEventListener('DOMContentLoaded', function () {
        setTimeout(function () {
            document.querySelectorAll('.alert').forEach(function (alert) {
                if (window.bootstrap) { bootstrap.Alert.getOrCreateInstance(alert).close(); }
            });
        }, 6000);
    });
</script>
</body>
</html>
