<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>

<%-- Impression : ne garder que le rapport (issue #21 — F12) --%>
<style>
    @media print {
        .sidebar, .app-header, header, .toolbar-cloture, .no-print { display: none !important; }
        .main-content { margin: 0 !important; }
    }
</style>

<div class="container-fluid mt-4 mb-4">
    <c:import url="../fragments/messages.jsp"/>

    <div class="page-header">
        <h1 class="page-title">
            <i class="bi bi-cash-coin"></i> Clôture de caisse — Rapport Z
        </h1>
        <span class="badge bg-primary fs-6">Journée du ${fn:escapeXml(dateLabel)}</span>
    </div>

    <%-- Barre d'outils : choix de la journée, impression, PDF --%>
    <div class="toolbar-cloture d-flex flex-wrap justify-content-between align-items-end gap-2 mb-3">
        <form method="get" action="<c:url value='/cloture'/>" class="d-flex gap-2 align-items-end">
            <div>
                <label for="date" class="form-label mb-1 small text-muted">Journée</label>
                <input type="date" id="date" name="date" value="${fn:escapeXml(dateIso)}"
                       max="${fn:escapeXml(dateMax)}" class="form-control form-control-sm">
            </div>
            <button type="submit" class="btn btn-sm btn-primary">
                <i class="bi bi-arrow-repeat"></i> Afficher
            </button>
            <c:if test="${not estAujourdhui}">
                <a href="<c:url value='/cloture'/>" class="btn btn-sm btn-outline-secondary">Aujourd'hui</a>
            </c:if>
        </form>

        <div class="no-print d-flex gap-2">
            <button type="button" class="btn btn-sm btn-outline-dark" onclick="window.print()">
                <i class="bi bi-printer"></i> Imprimer
            </button>
            <a class="btn btn-sm btn-outline-danger"
               href="<c:url value='/cloture/pdf'><c:param name='date' value='${dateIso}'/></c:url>">
                <i class="bi bi-file-earmark-pdf"></i> PDF
            </a>
        </div>
    </div>

    <%-- Indicateurs de synthèse --%>
    <div class="row g-3 mb-4">
        <div class="col-6 col-lg-3">
            <div class="card stat-card h-100">
                <div class="card-body">
                    <div class="text-muted small">Total encaissé</div>
                    <div class="fs-4 fw-bold text-success">
                        <fmt:formatNumber value="${totalEncaisse}" pattern="#,##0"/> FCFA
                    </div>
                </div>
            </div>
        </div>
        <div class="col-6 col-lg-3">
            <div class="card stat-card h-100">
                <div class="card-body">
                    <div class="text-muted small">Nombre de factures</div>
                    <div class="fs-4 fw-bold">${nombreFactures}</div>
                </div>
            </div>
        </div>
        <div class="col-6 col-lg-3">
            <div class="card stat-card h-100">
                <div class="card-body">
                    <div class="text-muted small">Total des ventes</div>
                    <div class="fs-4 fw-bold">
                        <fmt:formatNumber value="${totalVentes}" pattern="#,##0"/> FCFA
                    </div>
                </div>
            </div>
        </div>
        <div class="col-6 col-lg-3">
            <div class="card stat-card h-100">
                <div class="card-body">
                    <div class="text-muted small" title="Reste dû actuel des ventes du jour">
                        Crédits accordés
                    </div>
                    <div class="fs-4 fw-bold ${creditsAccordes > 0 ? 'text-danger' : ''}">
                        <fmt:formatNumber value="${creditsAccordes}" pattern="#,##0"/> FCFA
                    </div>
                    <div class="small text-muted">reste dû actuel</div>
                </div>
            </div>
        </div>
    </div>

    <%-- Encaissé du jour par moyen de paiement --%>
    <div class="table-card">
        <div class="table-responsive">
            <table class="table table-hover align-middle mb-0">
                <thead>
                <tr>
                    <th>Moyen de paiement</th>
                    <th class="text-end">Montant encaissé</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach items="${encaissements}" var="ligne">
                    <tr>
                        <td>${fn:escapeXml(ligne.libelle)}</td>
                        <td class="text-end ${ligne.montant > 0 ? 'fw-bold' : 'text-muted'}">
                            <fmt:formatNumber value="${ligne.montant}" pattern="#,##0"/> FCFA
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
                <tfoot>
                <tr class="table-light">
                    <th>Total encaissé</th>
                    <th class="text-end text-success">
                        <fmt:formatNumber value="${totalEncaisse}" pattern="#,##0"/> FCFA
                    </th>
                </tr>
                </tfoot>
            </table>
        </div>
    </div>
</div>
