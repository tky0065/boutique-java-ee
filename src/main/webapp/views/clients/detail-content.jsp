<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>

<c:import url="../fragments/messages.jsp"/>

<div class="d-flex justify-content-between align-items-center mb-4">
    <h1 class="h3 mb-0"><i class="bi bi-person-circle"></i> ${fn:escapeXml(client.nom)}</h1>
    <div class="d-flex gap-2">
        <a href="<c:url value='/clients'/>" class="btn btn-outline-secondary">
            <i class="bi bi-arrow-left"></i> Retour
        </a>
        <c:if test="${sessionScope.userRole == 'ADMIN'}">
            <a href="<c:url value='/clients/editer/${client.id}'/>" class="btn btn-warning">
                <i class="bi bi-pencil"></i> Modifier
            </a>
        </c:if>
    </div>
</div>

<div class="row">
    <div class="col-lg-6">
        <div class="card shadow-sm mb-4">
            <div class="card-header"><h5 class="mb-0">Coordonnées</h5></div>
            <div class="card-body">
                <dl class="row mb-0">
                    <dt class="col-sm-4">Nom</dt>
                    <dd class="col-sm-8">${fn:escapeXml(client.nom)}</dd>

                    <dt class="col-sm-4">Téléphone</dt>
                    <dd class="col-sm-8">
                        <c:choose>
                            <c:when test="${not empty client.telephone}">${fn:escapeXml(client.telephone)}</c:when>
                            <c:otherwise><span class="text-muted">Non renseigné</span></c:otherwise>
                        </c:choose>
                    </dd>

                    <dt class="col-sm-4">Quartier</dt>
                    <dd class="col-sm-8">
                        <c:choose>
                            <c:when test="${not empty client.quartier}">${fn:escapeXml(client.quartier)}</c:when>
                            <c:otherwise><span class="text-muted">Non renseigné</span></c:otherwise>
                        </c:choose>
                    </dd>

                    <dt class="col-sm-4">Ville</dt>
                    <dd class="col-sm-8">
                        <c:choose>
                            <c:when test="${not empty client.ville}">${fn:escapeXml(client.ville)}</c:when>
                            <c:otherwise><span class="text-muted">Non renseigné</span></c:otherwise>
                        </c:choose>
                    </dd>
                </dl>
            </div>
        </div>
    </div>
    <div class="col-lg-6">
        <div class="card shadow-sm mb-4">
            <div class="card-header d-flex justify-content-between align-items-center">
                <h5 class="mb-0">Créances</h5>
                <span class="badge ${totalCreance > 0 ? 'bg-danger' : 'bg-success'} fs-6">
                    <fmt:formatNumber value="${totalCreance}" pattern="#,##0"/> FCFA
                </span>
            </div>
            <div class="card-body">
                <c:choose>
                    <c:when test="${empty ventesCreance}">
                        <p class="text-success mb-0">
                            <i class="bi bi-check-circle"></i> Aucune créance : ce client est à jour.
                        </p>
                    </c:when>
                    <c:otherwise>
                        <div class="table-responsive">
                            <table class="table table-sm align-middle mb-0">
                                <thead>
                                <tr>
                                    <th>Vente</th>
                                    <th>Date</th>
                                    <th class="text-end">Total</th>
                                    <th class="text-end">Reste dû</th>
                                    <th>Statut</th>
                                    <th></th>
                                </tr>
                                </thead>
                                <tbody>
                                <c:forEach items="${ventesCreance}" var="v">
                                    <c:set var="stCl"
                                           value="${v.statut == 'PARTIELLE' ? 'bg-warning text-dark' : 'bg-danger'}"/>
                                    <tr>
                                        <td>#${v.id}</td>
                                        <td>${v.dateVenteFormatted}</td>
                                        <td class="text-end">
                                            <fmt:formatNumber value="${v.montantTotal}" pattern="#,##0"/>
                                        </td>
                                        <td class="text-end fw-bold text-danger">
                                            <fmt:formatNumber value="${v.resteDu}" pattern="#,##0"/>
                                        </td>
                                        <td><span class="badge ${stCl}">${v.statutLibelle}</span></td>
                                        <td class="text-end">
                                            <a href="<c:url value='/ventes/${v.id}'/>"
                                               class="btn btn-sm btn-outline-primary" title="Encaisser">
                                                <i class="bi bi-cash-coin"></i>
                                            </a>
                                        </td>
                                    </tr>
                                </c:forEach>
                                </tbody>
                            </table>
                        </div>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>
    </div>
</div>
