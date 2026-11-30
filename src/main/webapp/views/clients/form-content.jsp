<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>

<c:import url="../fragments/messages.jsp"/>

<div class="row justify-content-center">
    <div class="col-lg-8">
        <div class="card shadow">
            <div class="card-header">
                <h3 class="card-title mb-0">${isEdition ? 'Modifier le' : 'Nouveau'} client</h3>
            </div>
            <div class="card-body">
                <form action="<c:url value='${isEdition ? "/clients/editer/".concat(client.id) : "/clients/nouveau"}'/>"
                      method="post" class="needs-validation" novalidate>
                    <c:if test="${isEdition}">
                        <input type="hidden" name="id" value="${client.id}">
                    </c:if>

                    <div class="mb-3">
                        <label for="nom" class="form-label">Nom <span class="text-danger">*</span></label>
                        <input type="text" class="form-control" id="nom" name="nom"
                               value="${fn:escapeXml(client.nom)}"
                               placeholder="Nom du client" minlength="2" maxlength="100" required>
                        <div class="invalid-feedback">Le nom du client est obligatoire (2 caractères min.).</div>
                    </div>

                    <div class="mb-3">
                        <label for="telephone" class="form-label">Téléphone</label>
                        <input type="text" class="form-control" id="telephone" name="telephone"
                               value="${fn:escapeXml(client.telephone)}"
                               placeholder="Ex. 77 123 45 67" maxlength="30">
                    </div>

                    <div class="row">
                        <div class="col-md-6 mb-3">
                            <label for="quartier" class="form-label">Quartier</label>
                            <input type="text" class="form-control" id="quartier" name="quartier"
                                   value="${fn:escapeXml(client.quartier)}"
                                   placeholder="Quartier (optionnel)" maxlength="100">
                        </div>
                        <div class="col-md-6 mb-3">
                            <label for="ville" class="form-label">Ville</label>
                            <input type="text" class="form-control" id="ville" name="ville"
                                   value="${fn:escapeXml(client.ville)}"
                                   placeholder="Ville (optionnel)" maxlength="100">
                        </div>
                    </div>

                    <div class="text-end">
                        <a href="<c:url value='/clients'/>" class="btn btn-secondary">
                            <i class="bi bi-x-circle"></i> Annuler
                        </a>
                        <button type="submit" class="btn btn-primary">
                            <i class="bi bi-check-lg"></i> ${isEdition ? 'Modifier' : 'Enregistrer'}
                        </button>
                    </div>
                </form>
            </div>
        </div>
    </div>
</div>

<script>
    // Validation Bootstrap côté client
    (function () {
        document.querySelectorAll('.needs-validation').forEach(function (form) {
            form.addEventListener('submit', function (event) {
                if (!form.checkValidity()) {
                    event.preventDefault();
                    event.stopPropagation();
                }
                form.classList.add('was-validated');
            }, false);
        });
    })();
</script>
