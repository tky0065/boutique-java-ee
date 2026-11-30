<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html>
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Gestion Boutique - Produits</title>

  <!-- Bootstrap CSS -->
  <link href="<c:url value='/resources/css/bootstrap.min.css'/>" rel="stylesheet">
  <!-- Bootstrap Icons -->
  <link href="<c:url value='/resources/css/bootstrap-icons.css'/>" rel="stylesheet">
  <!-- Système de design (tokens + composants) -->
  <link href="<c:url value='/resources/css/theme.css'/>" rel="stylesheet">
  <!-- Shell de l'application -->
  <link href="<c:url value='/resources/css/dashboard.css'/>" rel="stylesheet">
  <%--     Chart js--%>
  <script src="<c:url value='/resources/js/chart.js'/>"></script>

</head>
<body>
<div class="dashboard-container ">
  <!-- Sidebar -->
  <c:import url="../layout/sidebar.jsp"/>

  <div class="main-content">
    <!-- Header -->
    <c:import url="../layout/header.jsp"/>

<div class="container-fluid mt-4 mb-5">
    <!-- Messages flash -->
    <c:import url="../fragments/messages.jsp"/>
  <div class="page-header">
    <div>
      <h1 class="page-title">Mon profil</h1>
      <p class="page-subtitle">Gérez vos informations personnelles et votre mot de passe</p>
    </div>
  </div>
  <div class="row">
    <!-- Informations du profil -->
    <div class="col-md-6">
      <div class="card shadow">
        <div class="card-header">
          <h5 class="mb-0">Mon Profil</h5>
        </div>
        <div class="card-body">
          <form action="<c:url value='/profile/update'/>" method="post" class="needs-validation" novalidate>
            <div class="mb-3">
              <label class="form-label">Nom</label>
              <input type="text" class="form-control" name="nom" value="${utilisateur.nom}" required>
            </div>

            <div class="mb-3">
              <label class="form-label">Prénom</label>
              <input type="text" class="form-control" name="prenom" value="${utilisateur.prenom}" required>
            </div>

            <div class="mb-3">
              <label class="form-label">Numéro Matricule</label>
              <input type="text" class="form-control" value="${utilisateur.numeroMatricule}" readonly>
            </div>

            <div class="mb-3">
              <label class="form-label">Date de naissance</label>
              <input type="date" class="form-control" name="dateNaissance"
                     value="${utilisateur.dateNaissance}" required>
            </div>

            <div class="mb-3">
              <label class="form-label">Rôle</label>
              <input type="text" class="form-control" value="${utilisateur.role.libelle}" readonly>
            </div>

            <div class="text-end">
              <button type="submit" class="btn btn-primary">
                <i class="bi bi-save"></i> Enregistrer les modifications
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>

    <!-- Changement de mot de passe -->
    <div class="col-md-6">
      <div class="card shadow">
        <div class="card-header">
          <h5 class="mb-0">Changer le mot de passe</h5>
        </div>
        <div class="card-body">
          <form action="<c:url value='/profile/password'/>" method="post" class="needs-validation" novalidate>
            <div class="mb-3">
              <label class="form-label">Ancien mot de passe</label>
              <input type="password" class="form-control" name="oldPassword" required>
            </div>

            <div class="mb-3">
              <label class="form-label">Nouveau mot de passe</label>
              <input type="password" class="form-control" name="newPassword" required>
            </div>

            <div class="mb-3">
              <label class="form-label">Confirmer le mot de passe</label>
              <input type="password" class="form-control" name="confirmPassword" required>
            </div>

            <div class="text-end">
              <button type="submit" class="btn btn-primary">
                <i class="bi bi-key"></i> Changer le mot de passe
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  </div>

  <%-- Code PIN de changement rapide de vendeur (issue #8 — F13).
       Le PIN permet de reprendre la caisse sans retaper identifiant + mot de
       passe. Il est stocké haché. Le mot de passe courant autorise sa mise à jour. --%>
  <div class="row mt-4">
    <div class="col-md-6">
      <div class="card shadow">
        <div class="card-header">
          <h5 class="mb-0"><i class="bi bi-person-badge"></i> Code PIN vendeur</h5>
        </div>
        <div class="card-body">
          <p class="text-muted small">
            Définissez un code à 4 à 6 chiffres pour reprendre rapidement la caisse
            depuis l'écran de vente, sans retaper votre identifiant ni votre mot de passe.
          </p>
          <form action="<c:url value='/profile/pin'/>" method="post" class="needs-validation" novalidate>
            <div class="mb-3">
              <label class="form-label">Mot de passe actuel</label>
              <input type="password" class="form-control" name="motDePasse" autocomplete="off" required>
            </div>

            <div class="mb-3">
              <label class="form-label">Nouveau code PIN (4 à 6 chiffres)</label>
              <input type="password" class="form-control" name="pin" inputmode="numeric"
                     autocomplete="off" pattern="\d{4,6}" minlength="4" maxlength="6" required>
            </div>

            <div class="mb-3">
              <label class="form-label">Confirmer le code PIN</label>
              <input type="password" class="form-control" name="confirmPin" inputmode="numeric"
                     autocomplete="off" pattern="\d{4,6}" minlength="4" maxlength="6" required>
            </div>

            <div class="text-end">
              <button type="submit" class="btn btn-primary">
                <i class="bi bi-save"></i> Enregistrer le code PIN
              </button>
            </div>
          </form>

          <hr>
          <%-- Suppression du PIN : exige aussi le mot de passe courant. --%>
          <form action="<c:url value='/profile/pin/supprimer'/>" method="post" class="row g-2 align-items-end">
            <div class="col-sm-7">
              <label class="form-label mb-1">Mot de passe actuel</label>
              <input type="password" class="form-control" name="motDePasse" autocomplete="off" required>
            </div>
            <div class="col-sm-5 text-end">
              <button type="submit" class="btn btn-outline-danger">
                <i class="bi bi-trash"></i> Supprimer le code PIN
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  </div>
</div>
    <!-- Footer -->
    <c:import url="../layout/footer.jsp"/>
  </div>

  <script>


    document.addEventListener('DOMContentLoaded', function() {
      // Validation des dates
      const formFiltre = document.querySelector('form');
      formFiltre.addEventListener('submit', function(e) {
        const dateDebut = document.getElementById('dateDebut').value;
        const dateFin = document.getElementById('dateFin').value;

        if (dateDebut && dateFin) {
          if (dateDebut > dateFin) {
            e.preventDefault();
            alert('La date de début doit être antérieure à la date de fin');
          }
        }
      });
    });
    // Auto-dismiss alerts after 5 seconds
    document.addEventListener('DOMContentLoaded', function() {
      setTimeout(function () {
        var alerts = document.querySelectorAll('.alert');
        alerts.forEach(function (alert) {
          var bsAlert = new bootstrap.Alert(alert);
          bsAlert.close();
        });
      }, 5000);
    });
  </script>
  <!-- Scripts -->
  <script src="<c:url value='/resources/js/popper.min.js'/>"></script>
  <script src="<c:url value='/resources/js/bootstrap.bundle.min.js'/>"></script>
</body>
</html>