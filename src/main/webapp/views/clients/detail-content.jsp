<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>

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
            <div class="card-header"><h5 class="mb-0">Créances</h5></div>
            <div class="card-body text-muted">
                <i class="bi bi-info-circle"></i>
                Le suivi des créances par client arrivera avec l'évolution F8.
            </div>
        </div>
    </div>
</div>
