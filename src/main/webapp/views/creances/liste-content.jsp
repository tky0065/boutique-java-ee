<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>

<div class="container-fluid mt-4 mb-4">
    <c:import url="../fragments/messages.jsp"/>

    <div class="page-header">
        <h1 class="page-title">Créances clients</h1>
        <span class="badge ${totalGeneral > 0 ? 'bg-danger' : 'bg-success'} fs-5">
            Total dû : <fmt:formatNumber value="${totalGeneral}" pattern="#,##0"/> FCFA
        </span>
    </div>

    <div class="table-card">
        <div class="table-responsive">
            <table class="table table-hover align-middle">
                <thead>
                <tr>
                    <th>Client</th>
                    <th>Téléphone</th>
                    <th class="text-center">Ventes dues</th>
                    <th class="text-end">Créance</th>
                    <th></th>
                </tr>
                </thead>
                <tbody>
                <c:choose>
                    <c:when test="${empty creances}">
                        <tr>
                            <td colspan="5" class="text-center text-success py-4">
                                <i class="bi bi-check-circle"></i> Aucune créance en cours.
                            </td>
                        </tr>
                    </c:when>
                    <c:otherwise>
                        <c:forEach items="${creances}" var="c">
                            <tr>
                                <td>${fn:escapeXml(c.clientNom)}</td>
                                <td>${empty c.clientTelephone ? '—' : fn:escapeXml(c.clientTelephone)}</td>
                                <td class="text-center">${c.nombreVentes}</td>
                                <td class="text-end fw-bold text-danger">
                                    <fmt:formatNumber value="${c.totalCreance}" pattern="#,##0"/> FCFA
                                </td>
                                <td class="text-end">
                                    <a href="<c:url value='/clients/${c.clientId}'/>"
                                       class="btn btn-sm btn-outline-primary" title="Voir la fiche">
                                        <i class="bi bi-person-lines-fill"></i> Détail
                                    </a>
                                </td>
                            </tr>
                        </c:forEach>
                    </c:otherwise>
                </c:choose>
                </tbody>
            </table>
        </div>
    </div>
</div>
