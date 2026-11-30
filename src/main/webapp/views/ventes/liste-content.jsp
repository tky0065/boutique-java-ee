<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>

<div class="container-fluid mt-4 mb-4">
    <!-- Messages flash -->
    <c:import url="../fragments/messages.jsp"/>
    <!-- En-tête -->
    <div class="page-header">
        <h1 class="page-title">Liste des Ventes</h1>
        <a href="<c:url value='/ventes/nouvelle'/>" class="btn btn-primary">
            <i class="bi bi-plus-lg"></i> Nouvelle Vente
        </a>
    </div>

    <!-- Filtres -->
    <div class="card shadow mb-4">
        <div class="card-body">
            <form method="get" class="row g-3">
                <div class="col-md-4">
                    <label for="dateDebut" class="form-label">Date début</label>
                    <input type="date" class="form-control" id="dateDebut" name="dateDebut"
                           value="${param.dateDebut}">
                </div>
                <div class="col-md-4">
                    <label for="dateFin" class="form-label">Date fin</label>
                    <input type="date" class="form-control" id="dateFin" name="dateFin"
                           value="${param.dateFin}">
                </div>
                <div class="col-md-4">
                    <label class="form-label d-block">&nbsp;</label>
                    <button type="submit" class="btn btn-primary">
                        <i class="bi bi-search"></i> Filtrer
                    </button>
                    <a href="<c:url value='/ventes'/>" class="btn btn-secondary">
                        <i class="bi bi-x-circle"></i> Réinitialiser
                    </a>
                </div>
            </form>
        </div>
    </div>

    <!-- Liste des ventes -->
    <div class="table-card">
            <div class="table-responsive">
                <table class="table table-hover">
                    <thead>
                    <tr>
                        <th>N° Vente</th>
                        <th>N° Facture</th>
                        <th>Date</th>
                        <th>Client</th>
                        <th>Montant</th>
                        <th>Statut</th>
                        <th>Vendeur</th>
                        <th>Actions</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach items="${ventes}" var="vente">
                        <tr>
                            <td>${vente.id}</td>
                            <td>
                                <c:choose>
                                    <c:when test="${not empty vente.numeroFacture}">${vente.numeroFacture}</c:when>
                                    <c:otherwise><span class="text-muted">—</span></c:otherwise>
                                </c:choose>
                            </td>
                            <td>
                              ${vente.dateVenteFormatted}
                            </td>
                            <td><c:out value="${vente.nomClient}"/></td>
                            <td>
                                <fmt:formatNumber value="${vente.montantTotal}" pattern="#,##0"/> FCFA
                            </td>
                            <td>
                                <c:set var="statutClasse"
                                       value="${vente.statut == 'PAYEE' ? 'bg-success' : (vente.statut == 'PARTIELLE' ? 'bg-warning text-dark' : 'bg-danger')}"/>
                                <span class="badge ${statutClasse}">${vente.statutLibelle}</span>
                            </td>
                            <td>${vente.utilisateurNomComplet}</td>
                            <td>
                                <div class="btn-group gap-1">
                                    <a href="<c:url value='/ventes/${vente.id}'/>"
                                       class="btn btn-sm btn-outline-secondary" title="Détails">
                                        <i class="bi bi-eye"></i>
                                    </a>
                                    <a href="<c:url value='/tickets/${vente.id}'/>"
                                       class="btn btn-sm btn-outline-secondary" title="Ticket">
                                        <i class="bi bi-receipt"></i>
                                    </a>
                                    <a href="<c:url value='/ventes/editer/${vente.id}'/>"
                                       class="btn btn-sm btn-outline-secondary" title="Modifier">
                                        <i class="bi bi-pencil"></i>
                                    </a>
                                    <button type="button" class="btn btn-sm btn-danger" title="Supprimer"
                                            onclick="confirmerSuppression(${vente.id})">
                                        <i class="bi bi-trash"></i>
                                    </button>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </div>
</div>
<!-- Modal de confirmation de suppression -->
<div class="modal fade" id="suppressionModal" tabindex="-1">
    <div class="modal-dialog">
        <div class="modal-content">
            <div class="modal-header">
                <h5 class="modal-title">Confirmation de suppression</h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
            </div>
            <div class="modal-body">
                Êtes-vous sûr de vouloir supprimer ce produit ?
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Annuler</button>
                <button type="button" class="btn btn-danger" id="confirmDelete">Supprimer</button>
            </div>
        </div>
    </div>
</div>
<script>

    let venteASupprimer = null;

    function confirmerSuppression(venteId) {
        venteASupprimer = venteId;
        var suppressionModal = new bootstrap.Modal(document.getElementById('suppressionModal'));
        suppressionModal.show();
    }

    document.getElementById('confirmDelete').addEventListener('click', function() {
        if (venteASupprimer) {
            // Créer un formulaire dynamiquement
            const form = document.createElement('form');
            form.method = 'post';
            form.action = '<c:url value="/ventes/delete/"/>' + venteASupprimer;
            document.body.appendChild(form);
            form.submit();
        }
    });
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