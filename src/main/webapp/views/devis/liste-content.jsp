<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>

<div class="container-fluid mt-4 mb-4">
    <!-- Messages flash -->
    <c:import url="../fragments/messages.jsp"/>
    <!-- En-tête -->
    <div class="page-header">
        <h1 class="page-title">Devis</h1>
        <a href="<c:url value='/devis/nouveau'/>" class="btn btn-primary">
            <i class="bi bi-plus-lg"></i> Nouveau devis
        </a>
    </div>

    <div class="table-card">
        <div class="table-responsive">
            <table class="table table-hover">
                <thead>
                <tr>
                    <th>Référence</th>
                    <th>Date</th>
                    <th>Client</th>
                    <th>Montant</th>
                    <th>Statut</th>
                    <th>N° Facture</th>
                    <th>Vendeur</th>
                    <th>Actions</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach items="${devisList}" var="devis">
                    <tr>
                        <td>${devis.reference}</td>
                        <td>${devis.dateDevisFormatted}</td>
                        <td><c:out value="${devis.nomClient}"/></td>
                        <td><fmt:formatNumber value="${devis.montantTotal}" pattern="#,##0"/> FCFA</td>
                        <td>
                            <c:set var="statutClasse"
                                   value="${devis.statut == 'TRANSFORME' ? 'bg-success' : (devis.statut == 'EXPIRE' ? 'bg-secondary' : 'bg-info text-dark')}"/>
                            <span class="badge ${statutClasse}">${devis.statutLibelle}</span>
                        </td>
                        <td>
                            <c:choose>
                                <c:when test="${not empty devis.numeroFacture}">
                                    <a href="<c:url value='/ventes/${devis.venteId}'/>">${devis.numeroFacture}</a>
                                </c:when>
                                <c:otherwise><span class="text-muted">—</span></c:otherwise>
                            </c:choose>
                        </td>
                        <td>${devis.utilisateurNomComplet}</td>
                        <td>
                            <div class="btn-group gap-1">
                                <a href="<c:url value='/devis/${devis.id}'/>"
                                   class="btn btn-sm btn-outline-secondary" title="Détails">
                                    <i class="bi bi-eye"></i>
                                </a>
                                <a href="<c:url value='/devis/${devis.id}/pdf'/>" target="_blank"
                                   class="btn btn-sm btn-outline-secondary" title="Imprimer / PDF">
                                    <i class="bi bi-printer"></i>
                                </a>
                                <c:if test="${devis.statut != 'TRANSFORME'}">
                                    <button type="button" class="btn btn-sm btn-danger" title="Supprimer"
                                            onclick="confirmerSuppression(${devis.id})">
                                        <i class="bi bi-trash"></i>
                                    </button>
                                </c:if>
                            </div>
                        </td>
                    </tr>
                </c:forEach>
                <c:if test="${empty devisList}">
                    <tr>
                        <td colspan="8" class="text-center text-muted py-4">
                            Aucun devis enregistré.
                        </td>
                    </tr>
                </c:if>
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
                Êtes-vous sûr de vouloir supprimer ce devis ?
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Annuler</button>
                <button type="button" class="btn btn-danger" id="confirmDelete">Supprimer</button>
            </div>
        </div>
    </div>
</div>
<script>
    let devisASupprimer = null;

    function confirmerSuppression(devisId) {
        devisASupprimer = devisId;
        var suppressionModal = new bootstrap.Modal(document.getElementById('suppressionModal'));
        suppressionModal.show();
    }

    document.getElementById('confirmDelete').addEventListener('click', function () {
        if (devisASupprimer) {
            const form = document.createElement('form');
            form.method = 'post';
            form.action = '<c:url value="/devis/delete/"/>' + devisASupprimer;
            document.body.appendChild(form);
            form.submit();
        }
    });

    document.addEventListener('DOMContentLoaded', function () {
        setTimeout(function () {
            document.querySelectorAll('.alert').forEach(function (alert) {
                new bootstrap.Alert(alert).close();
            });
        }, 5000);
    });
</script>
