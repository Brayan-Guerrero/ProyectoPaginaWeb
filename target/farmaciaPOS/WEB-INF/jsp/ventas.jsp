<%@ include file="header.jspf" %>

<section class="page-heading">
    <div>
        <p class="eyebrow">PUNTO DE VENTA</p>
        <h1>Nueva venta</h1>
        <p>Agrega productos y confirma para actualizar el inventario.</p>
    </div>
</section>

<section class="panel sale-panel">
    <div class="panel-heading">
        <div>
            <h2>Productos de la venta</h2>
            <p>El sistema valida existencias antes de guardar.</p>
        </div>
        <button class="button secondary" type="button" onclick="addRow()">+ Agregar producto</button>
    </div>

    <form method="post" action="<c:url value='/app/ventas/registrar'/>" onsubmit="return confirm('¿Confirmar esta venta?')">
        <div id="saleRows">
            <div class="sale-row">
                <label>Medicamento
                    <select name="medicamentoId" required>
                        <c:forEach var="m" items="${medicamentos}">
                            <option value="${m.id}" ${m.stock le 0 ? 'disabled' : ''}>
                                <c:out value="${m.nombre}"/> ? $<fmt:formatNumber value="${m.precio}" minFractionDigits="2"/> (stock: ${m.stock})
                            </option>
                        </c:forEach>
                    </select>
                </label>

                <label>Cantidad
                    <input name="cantidad" type="number" min="1" value="1" required>
                </label>

                <button type="button" class="icon-button remove" onclick="this.parentElement.remove()">Quitar</button>
            </div>
        </div>

        <c:if test="${empty medicamentos}">
            <p class="empty">Agrega medicamentos al inventario antes de vender.</p>
        </c:if>

        <div class="sale-actions">
            <span>El total se calcula al registrar.</span>
            <button class="button primary" type="submit" ${empty medicamentos ? 'disabled' : ''}>Confirmar venta</button>
        </div>
    </form>
</section>

<script>
    function addRow() {
        const first = document.querySelector('.sale-row');
        if (!first) return;
        const row = first.cloneNode(true);
        row.querySelector('input').value = 1;
        document.getElementById('saleRows').appendChild(row);
    }
</script>

</main>
</body>
</html>