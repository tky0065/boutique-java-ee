<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>

<%-- Impression : ne garder que la liste (issue #20 — F9) --%>
<style>
    @media print {
        .sidebar, .app-header, header, .toolbar-creances, .no-print,
        .creances-actions { display: none !important; }
        .main-content { margin: 0 !important; }
    }
</style>

<div class="container-fluid mt-4 mb-4">
    <c:import url="../fragments/messages.jsp"/>

    <div class="page-header">
        <h1 class="page-title">Créances clients</h1>
        <span class="badge ${totalGeneral > 0 ? 'bg-danger' : 'bg-success'} fs-5">
            Total dû : <fmt:formatNumber value="${totalGeneral}" pattern="#,##0"/> FCFA
        </span>
    </div>

    <%-- Barre d'outils : filtre, tri, impression / PDF (relances F9) --%>
    <div class="toolbar-creances d-flex flex-wrap justify-content-between align-items-end gap-2 mb-3">
        <form method="get" action="<c:url value='/creances'/>" class="d-flex gap-2 align-items-end">
            <input type="hidden" name="tri" value="${fn:escapeXml(tri)}"/>
            <div>
                <label for="q" class="form-label mb-1 small text-muted">Rechercher (nom / téléphone)</label>
                <input type="text" id="q" name="q" value="${fn:escapeXml(q)}"
                       class="form-control form-control-sm" placeholder="Nom ou téléphone">
            </div>
            <button type="submit" class="btn btn-sm btn-primary">
                <i class="bi bi-search"></i> Filtrer
            </button>
            <c:if test="${not empty q}">
                <a href="<c:url value='/creances'><c:param name='tri' value='${tri}'/></c:url>"
                   class="btn btn-sm btn-outline-secondary">Réinitialiser</a>
            </c:if>
        </form>

        <div class="creances-actions d-flex gap-2">
            <button type="button" class="btn btn-sm btn-outline-dark" onclick="window.print()">
                <i class="bi bi-printer"></i> Imprimer
            </button>
            <c:if test="${sessionScope.userRole == 'ADMIN'}">
                <a class="btn btn-sm btn-outline-danger"
                   href="<c:url value='/creances/pdf'><c:param name='tri' value='${tri}'/><c:param name='q' value='${q}'/></c:url>">
                    <i class="bi bi-file-earmark-pdf"></i> PDF
                </a>
            </c:if>
        </div>
    </div>

    <div class="table-card">
        <div class="table-responsive">
            <table class="table table-hover align-middle">
                <thead>
                <tr>
                    <th>Client</th>
                    <th>Téléphone</th>
                    <th class="text-center">Ventes dues</th>
                    <th class="text-center">
                        <a class="text-decoration-none ${tri == 'anciennete' ? 'fw-bold' : 'text-muted'}"
                           href="<c:url value='/creances'><c:param name='tri' value='anciennete'/><c:param name='q' value='${q}'/></c:url>"
                           title="Trier par ancienneté (le plus ancien d'abord)">
                            Ancienneté <i class="bi bi-sort-down"></i>
                        </a>
                    </th>
                    <th class="text-end">
                        <a class="text-decoration-none ${tri == 'montant' ? 'fw-bold' : 'text-muted'}"
                           href="<c:url value='/creances'><c:param name='tri' value='montant'/><c:param name='q' value='${q}'/></c:url>"
                           title="Trier par montant (décroissant)">
                            Créance <i class="bi bi-sort-down"></i>
                        </a>
                    </th>
                    <th class="text-end no-print"></th>
                </tr>
                </thead>
                <tbody>
                <c:choose>
                    <c:when test="${empty creances}">
                        <tr>
                            <td colspan="6" class="text-center text-success py-4">
                                <i class="bi bi-check-circle"></i>
                                <c:choose>
                                    <c:when test="${not empty q}">Aucun client ne correspond à « ${fn:escapeXml(q)} ».</c:when>
                                    <c:otherwise>Aucune créance en cours.</c:otherwise>
                                </c:choose>
                            </td>
                        </tr>
                    </c:when>
                    <c:otherwise>
                        <c:forEach items="${creances}" var="c">
                            <tr>
                                <td>${fn:escapeXml(c.clientNom)}</td>
                                <td>${empty c.clientTelephone ? '—' : fn:escapeXml(c.clientTelephone)}</td>
                                <td class="text-center">${c.nombreVentes}</td>
                                <td class="text-center">
                                    <span class="badge ${c.ancienneteJours >= 30 ? 'bg-danger' : (c.ancienneteJours >= 7 ? 'bg-warning text-dark' : 'bg-secondary')}">
                                        ${c.ancienneteJours} j
                                    </span>
                                </td>
                                <td class="text-end fw-bold text-danger">
                                    <fmt:formatNumber value="${c.totalCreance}" pattern="#,##0"/> FCFA
                                </td>
                                <td class="text-end no-print">
                                    <a href="<c:url value='/clients/${c.clientId}'/>"
                                       class="btn btn-sm btn-outline-primary" title="Voir la fiche">
                                        <i class="bi bi-person-lines-fill"></i>
                                    </a>
                                    <c:if test="${sessionScope.userRole == 'ADMIN' && not empty c.lienWhatsApp}">
                                        <a href="${fn:escapeXml(c.lienWhatsApp)}" target="_blank" rel="noopener"
                                           class="btn btn-sm btn-outline-success" title="Préparer une relance WhatsApp">
                                            <i class="bi bi-whatsapp"></i> Relancer
                                        </a>
                                    </c:if>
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
