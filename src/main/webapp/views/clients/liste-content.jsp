<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ page import="com.enokdev.boutique.utils.StringUtils" %>

<!-- Messages flash -->
<c:import url="../fragments/messages.jsp"/>

<!-- En-tête -->
<div class="d-flex justify-content-between align-items-center mb-4">
    <h1 class="h3 mb-0">Annuaire des clients</h1>
    <c:if test="${sessionScope.userRole == 'ADMIN' || sessionScope.userRole == 'VENDEUR'}">
        <a href="<c:url value='/clients/nouveau'/>" class="btn btn-primary">
            <i class="bi bi-person-plus"></i> Nouveau client
        </a>
    </c:if>
</div>

<!-- Recherche -->
<div class="card shadow-sm mb-4">
    <div class="card-body">
        <form method="get" class="row g-3">
            <input type="hidden" name="page" value="0">
            <input type="hidden" name="size" value="${pageSize}">
            <div class="col-md-8">
                <div class="input-group">
                    <input type="text" class="form-control" name="search"
                           placeholder="Rechercher par nom ou téléphone..." value="${fn:escapeXml(search)}">
                    <button type="submit" class="btn btn-primary">
                        <i class="bi bi-search"></i>
                    </button>
                </div>
            </div>
            <c:if test="${not empty search}">
                <div class="col-md-4">
                    <a href="<c:url value='/clients'/>" class="btn btn-outline-secondary">
                        <i class="bi bi-x-circle"></i> Réinitialiser
                    </a>
                </div>
            </c:if>
        </form>
    </div>
</div>

<!-- Liste -->
<div class="card shadow-sm">
    <div class="card-body">
        <div class="table-responsive">
            <table class="table table-hover align-middle">
                <thead class="table-light">
                <tr>
                    <th>Nom</th>
                    <th>Téléphone</th>
                    <th>Quartier</th>
                    <th>Ville</th>
                    <th class="text-end">Actions</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach items="${clients.content}" var="client">
                    <tr>
                        <td>${fn:escapeXml(StringUtils.truncate(client.nom, 40))}</td>
                        <td>
                            <c:choose>
                                <c:when test="${not empty client.telephone}">${fn:escapeXml(client.telephone)}</c:when>
                                <c:otherwise><span class="text-muted">—</span></c:otherwise>
                            </c:choose>
                        </td>
                        <td>
                            <c:choose>
                                <c:when test="${not empty client.quartier}">${fn:escapeXml(client.quartier)}</c:when>
                                <c:otherwise><span class="text-muted">—</span></c:otherwise>
                            </c:choose>
                        </td>
                        <td>
                            <c:choose>
                                <c:when test="${not empty client.ville}">${fn:escapeXml(client.ville)}</c:when>
                                <c:otherwise><span class="text-muted">—</span></c:otherwise>
                            </c:choose>
                        </td>
                        <td class="text-end">
                            <div class="btn-group">
                                <a href="<c:url value='/clients/${client.id}'/>"
                                   class="btn btn-sm btn-info" title="Détails">
                                    <i class="bi bi-eye"></i>
                                </a>
                                <c:if test="${sessionScope.userRole == 'ADMIN'}">
                                    <a href="<c:url value='/clients/editer/${client.id}'/>"
                                       class="btn btn-sm btn-warning" title="Modifier">
                                        <i class="bi bi-pencil"></i>
                                    </a>
                                    <button type="button" class="btn btn-sm btn-danger" title="Supprimer"
                                            onclick="confirmerSuppression(${client.id})">
                                        <i class="bi bi-trash"></i>
                                    </button>
                                </c:if>
                            </div>
                        </td>
                    </tr>
                </c:forEach>
                <c:if test="${empty clients.content}">
                    <tr>
                        <td colspan="5" class="text-center text-muted py-4">
                            <i class="bi bi-people"></i> Aucun client trouvé.
                        </td>
                    </tr>
                </c:if>
                </tbody>
            </table>
        </div>
    </div>

    <!-- Pagination -->
    <div class="card-footer">
        <div class="d-flex justify-content-between align-items-center flex-wrap gap-2">
            <div>
                Affichage de ${clients.numberOfElements} sur ${clients.totalElements} clients
            </div>
            <nav>
                <ul class="pagination mb-0">
                    <li class="page-item ${clients.first ? 'disabled' : ''}">
                        <a class="page-link" href="?page=${currentPage - 1}&size=${pageSize}&search=${fn:escapeXml(search)}">
                            <i class="bi bi-chevron-left"></i>
                        </a>
                    </li>
                    <c:forEach begin="${Math.max(0, currentPage - 2)}"
                               end="${Math.min(clients.totalPages - 1, currentPage + 2)}"
                               var="i">
                        <li class="page-item ${currentPage == i ? 'active' : ''}">
                            <a class="page-link" href="?page=${i}&size=${pageSize}&search=${fn:escapeXml(search)}">${i + 1}</a>
                        </li>
                    </c:forEach>
                    <li class="page-item ${clients.last ? 'disabled' : ''}">
                        <a class="page-link" href="?page=${currentPage + 1}&size=${pageSize}&search=${fn:escapeXml(search)}">
                            <i class="bi bi-chevron-right"></i>
                        </a>
                    </li>
                </ul>
            </nav>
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
                Êtes-vous sûr de vouloir supprimer ce client ? Les ventes existantes
                le conservent par leur libellé (nom du client).
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Annuler</button>
                <button type="button" class="btn btn-danger" id="confirmDelete">Supprimer</button>
            </div>
        </div>
    </div>
</div>

<script>
    let clientASupprimer = null;

    function confirmerSuppression(clientId) {
        clientASupprimer = clientId;
        new bootstrap.Modal(document.getElementById('suppressionModal')).show();
    }

    document.getElementById('confirmDelete').addEventListener('click', function () {
        if (clientASupprimer) {
            const form = document.createElement('form');
            form.method = 'post';
            form.action = '<c:url value="/clients/delete/"/>' + clientASupprimer;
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
