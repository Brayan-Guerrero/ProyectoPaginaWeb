package com.pry.farmaciapos.controller;
import com.pry.farmaciapos.service.FarmaciaService;

import java.io.IOException;
import java.math.BigDecimal;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

@WebServlet("/app/*")
public class FarmaciaServlet extends HttpServlet {
    private final FarmaciaService servicio = new FarmaciaService();

    private String view(HttpServletRequest req) {
        String path = req.getPathInfo();
        return path == null ? "/inicio" : path;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            String path = view(req);
            if ("/inicio".equals(path)) {
                req.setAttribute("resumen", servicio.resumen());
                req.setAttribute("medicamentos", servicio.productos());
                forward(req, resp, "inicio");
            } else if ("/medicamentos".equals(path)) {
                req.setAttribute("medicamentos", servicio.productos());
                forward(req, resp, "medicamentos");
            } else if ("/ventas".equals(path)) {
                req.setAttribute("medicamentos", servicio.productos());
                forward(req, resp, "ventas");
            } else if ("/reportes".equals(path)) {
                req.setAttribute("ventas", servicio.ventas());
                forward(req, resp, "reportes");
            } else {
                resp.sendError(404);
            }
        } catch (Exception ex) {
            throw new ServletException(ex);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String path = view(req);
        try {
            if ("/medicamentos/crear".equals(path)) {
                String code = parametro(req,"codigo"), name = parametro(req,"nombre");
                BigDecimal price = new BigDecimal(parametro(req, "precio"));
                int stock = Integer.parseInt(req.getParameter("stock"));
                int min = Integer.parseInt(req.getParameter("minimo"));
                servicio.crearProducto(code, name, price, stock, min);
                flash(req, "Medicamento agregado al inventario.");
                resp.sendRedirect(req.getContextPath() + "/app/medicamentos");
            } else if ("/medicamentos/actualizar-stock".equals(path)) {
                servicio.ajustarExistencias(Long.parseLong(req.getParameter("id")), Integer.parseInt(req.getParameter("stock")));
                flash(req, "Existencias actualizadas.");
                resp.sendRedirect(req.getContextPath() + "/app/medicamentos");
            } else if ("/medicamentos/eliminar".equals(path)) {
                servicio.desactivarProducto(Long.parseLong(req.getParameter("id")));
                flash(req, "Producto desactivado.");
                resp.sendRedirect(req.getContextPath() + "/app/medicamentos");
            } else if ("/ventas/registrar".equals(path)) {
                servicio.vender(req.getParameterValues("medicamentoId"), req.getParameterValues("cantidad"));
                flash(req, "Venta registrada y existencias actualizadas.");
                resp.sendRedirect(req.getContextPath() + "/app/ventas");
            } else {
                resp.sendError(404);
            }
        } catch (Exception ex) {
            log("Error al procesar la operaciÃ³n", ex);
            flash(req, ex instanceof IllegalArgumentException ? "Revisa los datos capturados: " + ex.getMessage() : "No se pudo guardar. Revisa que el cÃ³digo no estÃ© repetido e intenta nuevamente.");
            resp.sendRedirect(req.getContextPath() + ("/ventas/registrar".equals(path) ? "/app/ventas" : "/app/medicamentos"));
        }
    }

    private String parametro(HttpServletRequest req, String nombre) {
        String valor=req.getParameter(nombre); return valor==null ? "" : valor.trim();
    }

    private void forward(HttpServletRequest req, HttpServletResponse resp, String page) throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/jsp/" + page + ".jsp").forward(req, resp);
    }

    private void flash(HttpServletRequest req, String message) {
        req.getSession().setAttribute("flash", message);
    }
}
