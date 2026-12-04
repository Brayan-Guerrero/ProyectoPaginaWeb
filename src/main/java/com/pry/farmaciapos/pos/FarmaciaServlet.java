package com.pry.farmaciapos.pos;

import java.io.IOException;
import java.math.BigDecimal;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

@WebServlet("/app/*")
public class FarmaciaServlet extends HttpServlet {

    private String view(HttpServletRequest req) {
        String path = req.getPathInfo();
        return path == null ? "/inicio" : path;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            String path = view(req);
            if ("/inicio".equals(path)) {
                req.setAttribute("resumen", Database.dashboard());
                req.setAttribute("medicamentos", Database.medicines());
                forward(req, resp, "inicio");
            } else if ("/medicamentos".equals(path)) {
                req.setAttribute("medicamentos", Database.medicines());
                forward(req, resp, "medicamentos");
            } else if ("/ventas".equals(path)) {
                req.setAttribute("medicamentos", Database.medicines());
                forward(req, resp, "ventas");
            } else if ("/reportes".equals(path)) {
                req.setAttribute("ventas", Database.sales());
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
                String code = req.getParameter("codigo").trim(), name = req.getParameter("nombre").trim();
                BigDecimal price = new BigDecimal(req.getParameter("precio"));
                int stock = Integer.parseInt(req.getParameter("stock"));
                int min = Integer.parseInt(req.getParameter("minimo"));
                if (code.isEmpty() || name.isEmpty() || price.signum() <= 0 || stock < 0 || min < 0) {
                    throw new IllegalArgumentException("Revisa los datos del medicamento.");
                }
                Database.addMedicine(code, name, price, stock, min);
                flash(req, "Medicamento agregado al inventario.");
                resp.sendRedirect(req.getContextPath() + "/app/medicamentos");
            } else if ("/medicamentos/actualizar-stock".equals(path)) {
                Database.updateStock(Long.parseLong(req.getParameter("id")), Integer.parseInt(req.getParameter("stock")));
                flash(req, "Existencias actualizadas.");
                resp.sendRedirect(req.getContextPath() + "/app/medicamentos");
            } else if ("/medicamentos/eliminar".equals(path)) {
                Database.deleteMedicine(Long.parseLong(req.getParameter("id")));
                flash(req, "Medicamento eliminado.");
                resp.sendRedirect(req.getContextPath() + "/app/medicamentos");
            } else if ("/ventas/registrar".equals(path)) {
                Database.recordSale(req.getParameterValues("medicamentoId"), req.getParameterValues("cantidad"));
                flash(req, "Venta registrada y existencias actualizadas.");
                resp.sendRedirect(req.getContextPath() + "/app/ventas");
            } else {
                resp.sendError(404);
            }
        } catch (Exception ex) {
            flash(req, "No se pudo completar la operación: " + ex.getMessage());
            resp.sendRedirect(req.getContextPath() + ("/ventas/registrar".equals(path) ? "/app/ventas" : "/app/medicamentos"));
        }
    }

    private void forward(HttpServletRequest req, HttpServletResponse resp, String page) throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/jsp/" + page + ".jsp").forward(req, resp);
    }

    private void flash(HttpServletRequest req, String message) {
        req.getSession().setAttribute("flash", message);
    }
}
