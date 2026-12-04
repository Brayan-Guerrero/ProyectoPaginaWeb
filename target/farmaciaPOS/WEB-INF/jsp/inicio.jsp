<%@ include file="header.jspf" %>
<section class="page-heading">
    <div>
        <p class="eyebrow">RESUMEN DE OPERACIÓN</p>
        <h1>Panel de farmacia</h1>
        <p>Inventario y actividad de hoy.</p>
    </div>
    <a class="button primary" href="<c:url value='/app/ventas'/>"> Registrar venta</a>
</section>
<section class="stats"><article class="stat"><span>Productos</span>
        <strong>${resumen.productos}</strong>
        <small>catalogo</small>
    </article>
        <article class="stat"><span>Unidades en stock</span>
            <strong>${resumen.unidades}</strong>
            <small>unidades disponibles</small>
        </article>
            <article class="stat warn"><span>Stock bajo</span>
                <strong>${resumen.bajo}</strong>
                <small>Bajo</small>
            </article>
                <article class="stat accent">
                    <span>Ventas de hoy</span><strong>
                        <fmt:formatNumber value="${resumen.hoy}" type="currency" currencySymbol="$"/>
                    </strong><small>${resumen.tickets} tickets</small></article>
</section>
<section class="panel">
    <div class="panel-heading">
        <div>
            <h2>Revisar inventario</h2>
            <p>Productos con bajo stock</p>
        </div>
        <a class="text-link" href="<c:url value='/app/medicamentos'/>">Ver inventario</a>
        <img class="text-link" src="<c:url value='/images/iconoInventario.png'/>" width="50" height="50" alt="Icono inventario">
    </div>
    <div class="table-wrap"><table>
            <thead><tr><th>Medicamento</th><th>Código</th><th>Precio</th><th>Existencia</th><th>Estado</th></tr>
            </thead>
            <tbody><c:set var="found" value="false"/><c:forEach var="m" items="${medicamentos}"><c:if test="${m.stock le m.minimo}"><c:set var="found" value="true"/><tr><td><b><c:out value="${m.nombre}"/></b></td>
                            <td><c:out value="${m.codigo}"/></td>
                            <td><fmt:formatNumber value="${m.precio}" type="currency" currencySymbol="$"/>
                            </td><td>${m.stock}</td><td><span class="badge danger">Reabastecer</span></td>
                        </tr></c:if></c:forEach><c:if test="${not found}"><tr><td colspan="5" class="empty">Todo el inventario esta por encima del minimo.</td></tr></c:if>
            </tbody>
        </table>
    </div>
</section>
</main></body></html>
