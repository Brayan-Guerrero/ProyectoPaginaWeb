<%@ include file="header.jspf" %>

<section class="page-heading">
    <div>
        <p class="eyebrow">HISTORIAL</p>
        <h1>Ventas registradas</h1>
        <p>Últimos 100 tickets guardados en el sistema.</p>
    </div>
    <a class="button primary" href="<c:url value='/app/ventas'/>">+ Nueva venta</a>
</section>

<section class="panel">
    <div class="table-wrap">
        <table>
            <thead>
                <tr>
                    <th>Ticket</th>
                    <th>Fecha</th>
                    <th>Partidas</th>
                    <th>Total</th>
                </tr>
            </thead>
            <tbody>
                <c:forEach var="v" items="${ventas}">
                    <tr>
                        <td><b>#${v.id}</b></td>
                        <td><fmt:formatDate value="${v.fecha}" pattern="dd/MM/yyyy HH:mm"/></td>
                        <td>${v.partidas}</td>
                        <td><b><fmt:formatNumber value="${v.total}" type="currency" currencySymbol="$"/></b></td>
                    </tr>
                </c:forEach>
                <c:if test="${empty ventas}">
                    <tr>
                        <td colspan="4" class="empty">Todavía no hay ventas registradas.</td>
                    </tr>
                </c:if>
            </tbody>
        </table>
    </div>
</section>

</main>
</body>
</html>