<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Gestion Boutique - Client</title>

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
            <div class="container-fluid mt-4 mb-4">
                <c:import url="detail-content.jsp"/>
            </div>
        </div>
        <c:import url="../layout/footer.jsp"/>
    </div>
</div>
<script src="<c:url value='/resources/js/popper.min.js'/>"></script>
<script src="<c:url value='/resources/js/bootstrap.bundle.min.js'/>"></script>
</body>
</html>
