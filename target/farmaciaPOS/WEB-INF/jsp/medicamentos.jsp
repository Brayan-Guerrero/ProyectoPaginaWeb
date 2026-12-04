<%@ include file="header.jspf" %>

<section class="page-heading">
    <div>
        <p class="eyebrow">CATÁLOGO</p>
        <h1>Inventario de medicamentos</h1>
        <p>Administra precios y existencias disponibles.</p>
    </div>
</section>

<div class="split">
    <section class="panel">
        <div class="panel-heading">
            <div>
                <h2>Agregar medicamento</h2>
                <p>Completa la información del producto.</p>
            </div>
        </div>

        <form class="form-grid" method="post" action="<c:url value='/app/medicamentos/crear'/>">
            <label>Código de barras
                <input name="codigo" maxlength="40" required placeholder="Ej. 7501005">
            </label>
            <label>Nombre
                <input name="nombre" maxlength="140" required placeholder="Nombre y presentación">
            </label>
            <label>Precio (MXN)
                <input name="precio" type="number" min="0.01" step="0.01" required>
            </label>
            <label>Existencia inicial
                <input name="stock" type="number" min="0" required value="0">
            </label>
            <label>Mínimo de stock
                <input name="minimo" type="number" min="0" required value="5">
            </label>
            <button class="button primary" type="submit">Guardar medicamento</button>
        </form>
    </section>

    <section class="panel">
        <div class="panel-heading">
            <div>
                <h2>Catálogo actual</h2>
                <p>${medicamentos.size()} productos registrados.</p>
            </div>
        </div>

        <div class="table-wrap">
            <table>
                <thead>
                    <tr>
                        <th>Medicamento</th>
                        <th>Código</th>
                        <th>Precio</th>
                        <th>Stock</th>
                        <th>Actualizar</th>
                        <th></th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="m" items="${medicamentos}">
                        <tr>
                            <td><b><c:out value="${m.nombre}"/></b></td>
                            <td><c:out value="${m.codigo}"/></td>
                            <td><fmt:formatNumber value="${m.precio}" type="currency" currencySymbol="$"/></td>
                            <td>
                                <span class="badge ${m.stock le m.minimo ? 'danger' : 'success'}">${m.stock}</span>
                            </td>
                            <td>
                                <form class="stock-form" method="post" action="<c:url value='/app/medicamentos/actualizar-stock'/>">
                                    <input type="hidden" name="id" value="${m.id}">
                                    <input aria-label="Nueva existencia" name="stock" type="number" min="0" value="${m.stock}" required>
                                    <button class="icon-button" type="submit">Guardar</button>
                                </form>
                            </td>
                            <td>
                                <form method="post" action="<c:url value='/app/medicamentos/eliminar'/>">
                                    <input type="hidden" name="id" value="${m.id}">
                                    <button class="icon-button" title="Eliminar" onclick="return confirm('¿Eliminar este medicamento?')">Eliminar</button>
                                </form>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty medicamentos}">
                        <tr>
                            <td colspan="6" class="empty">Aún no hay medicamentos.</td>
                        </tr>
                    </c:if>
                </tbody>
            </table>
        </div>
    </section>
</div>

</main>
</body>
</html>
