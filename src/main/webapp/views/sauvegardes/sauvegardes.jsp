<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Gestion Boutique - Sauvegardes</title>

    <link href="<c:url value='/resources/css/bootstrap.min.css'/>" rel="stylesheet">
    <link href="<c:url value='/resources/css/bootstrap-icons.css'/>" rel="stylesheet">
    <link href="<c:url value='/resources/css/theme.css'/>" rel="stylesheet">
    <link href="<c:url value='/resources/css/dashboard.css'/>" rel="stylesheet">
</head>
<body>
<div class="dashboard-container">
    <c:import url="../layout/sidebar.jsp"/>

    <div class="main-content">
        <c:import url="../layout/header.jsp"/>

        <div class="content-wrapper">
            <div class="container-fluid">
                <c:import url="../fragments/messages.jsp"/>

                <div class="d-flex justify-content-between align-items-center mb-4">
                    <h1 class="h3 mb-0"><i class="bi bi-shield-check"></i> Sauvegardes</h1>
                    <form action="<c:url value='/sauvegardes/executer'/>" method="post" class="mb-0">
                        <button type="submit" class="btn btn-primary">
                            <i class="bi bi-save"></i> Sauvegarder maintenant
                        </button>
                    </form>
                </div>

                <c:if test="${not actif}">
                    <div class="alert alert-info" role="alert">
                        <i class="bi bi-info-circle"></i>
                        Les sauvegardes automatiques sont inactives (base en mémoire ou
                        <code>backup.enabled=false</code>).
                    </div>
                </c:if>

                <div class="card shadow mb-4">
                    <div class="card-header">
                        <i class="bi bi-clock-history"></i> Sauvegardes disponibles
                    </div>
                    <div class="card-body">
                        <c:choose>
                            <c:when test="${empty backups}">
                                <p class="text-muted mb-0">Aucune sauvegarde pour le moment.</p>
                            </c:when>
                            <c:otherwise>
                                <div class="table-responsive">
                                    <table class="table table-hover align-middle">
                                        <thead>
                                        <tr>
                                            <th>Date et heure</th>
                                            <th>Fichier</th>
                                            <th class="text-end">Taille</th>
                                        </tr>
                                        </thead>
                                        <tbody>
                                        <c:forEach var="b" items="${backups}">
                                            <tr>
                                                <td>${b.dateHeure}</td>
                                                <td><code>${b.fileName}</code></td>
                                                <td class="text-end">${b.tailleKo} Ko</td>
                                            </tr>
                                        </c:forEach>
                                        </tbody>
                                    </table>
                                </div>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </div>

                <div class="card shadow">
                    <div class="card-header">
                        <i class="bi bi-arrow-counterclockwise"></i> Restaurer une sauvegarde
                    </div>
                    <div class="card-body">
                        <p>
                            La restauration se fait <strong>application fermée</strong> (le fichier de
                            la base ne doit pas être ouvert), en une commande :
                        </p>
                        <ol class="mb-0">
                            <li>Fermez l'application (<code>stop-boutique.bat</code>).</li>
                            <li>Lancez <code>restore-boutique.bat</code> (dans <code>C:\Boutique</code>).</li>
                            <li>Choisissez le numéro de la sauvegarde à restaurer.</li>
                            <li>Relancez Boutique : la base est dans l'état choisi.</li>
                        </ol>
                    </div>
                </div>
            </div>
        </div>

        <c:import url="../layout/footer.jsp"/>
    </div>
</div>

<script src="<c:url value='/resources/js/popper.min.js'/>"></script>
<script src="<c:url value='/resources/js/bootstrap.bundle.min.js'/>"></script>
</body>
</html>
