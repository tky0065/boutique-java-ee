<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Gestion Boutique — Création de compte</title>
    <link href="<c:url value='/resources/css/bootstrap.min.css'/>" rel="stylesheet">
    <link href="<c:url value='/resources/css/bootstrap-icons.css'/>" rel="stylesheet">
    <link href="<c:url value='/resources/css/theme.css'/>" rel="stylesheet">
    <link href="<c:url value='/resources/css/auth.css'/>" rel="stylesheet">
</head>
<body class="auth-body">

<main class="auth-form-side" style="min-height: 100vh;">
    <div class="auth-card auth-card-wide">
        <div class="auth-card-head text-center">
            <div class="auth-brand-mark justify-content-center text-dark mb-3" style="color: var(--brand-700);">
                <i class="bi bi-shop" style="background: var(--brand-50); border-color: var(--brand-100); color: var(--brand-700);"></i>
                <span style="color: var(--ink-900);">Gestion Boutique</span>
            </div>
            <h2>Création de compte</h2>
            <p>Renseignez vos informations pour ouvrir un accès.</p>
        </div>

        <c:import url="../fragments/messages.jsp"/>

        <div class="card">
            <div class="card-body">
                <form action="<c:url value='/auth/register'/>" method="post">
                    <div class="row">
                        <div class="col-md-6 mb-3">
                            <label for="nom" class="form-label">Nom</label>
                            <input type="text" class="form-control" id="nom" name="nom" required>
                        </div>
                        <div class="col-md-6 mb-3">
                            <label for="prenom" class="form-label">Prénom</label>
                            <input type="text" class="form-control" id="prenom" name="prenom" required>
                        </div>
                    </div>

                    <div class="mb-3">
                        <label for="numeroMatricule" class="form-label">Numéro matricule</label>
                        <input type="text" class="form-control" id="numeroMatricule" name="numeroMatricule" required>
                    </div>

                    <div class="row">
                        <div class="col-md-6 mb-3">
                            <label for="sexe" class="form-label">Sexe</label>
                            <select class="form-select" id="sexe" name="sexe" required>
                                <option value="">Sélectionner...</option>
                                <option value="HOMME">Homme</option>
                                <option value="FEMME">Femme</option>
                            </select>
                        </div>
                        <div class="col-md-6 mb-3">
                            <label for="dateNaissance" class="form-label">Date de naissance</label>
                            <input type="date" class="form-control" id="dateNaissance" name="dateNaissance" required>
                        </div>
                    </div>

                    <div class="mb-3">
                        <label for="identifiant" class="form-label">Identifiant</label>
                        <input type="text" class="form-control" id="identifiant" name="identifiant"
                               autocomplete="username" required>
                    </div>

                    <div class="mb-4">
                        <label for="motDePasse" class="form-label">Mot de passe</label>
                        <input type="password" class="form-control" id="motDePasse" name="motDePasse"
                               autocomplete="new-password" required>
                    </div>

                    <div class="d-grid gap-2">
                        <button type="submit" class="btn btn-primary btn-lg">S'inscrire</button>
                        <a href="<c:url value='/auth/login'/>" class="btn btn-secondary">Retour à la connexion</a>
                    </div>
                </form>
            </div>
        </div>
    </div>
</main>

<script src="<c:url value='/resources/js/popper.min.js'/>"></script>
<script src="<c:url value='/resources/js/bootstrap.bundle.min.js'/>"></script>
<script>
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
