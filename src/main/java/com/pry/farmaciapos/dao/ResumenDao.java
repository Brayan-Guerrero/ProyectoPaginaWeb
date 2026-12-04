package com.pry.farmaciapos.dao;
import java.sql.*;
import java.util.*;
import com.pry.farmaciapos.config.Conexion;
import com.pry.farmaciapos.model.*;
public final class ResumenDao {
    public Resumen consultar() throws SQLException {
        String sql = "SELECT (SELECT COUNT(*) FROM productos WHERE activo = 1) AS productos, "
                + "(SELECT COALESCE(SUM(existencias_disponibles), 0) FROM vista_inventario WHERE activo = 1) AS unidades, "
                + "(SELECT COUNT(*) FROM vista_inventario WHERE activo = 1 AND existencias_disponibles <= stock_minimo) AS bajo, "
                + "(SELECT COALESCE(SUM(total_centavos), 0) FROM ventas WHERE date(fecha_hora) = date('now','localtime')) AS hoy, "
                + "(SELECT COUNT(*) FROM ventas WHERE date(fecha_hora) = date('now','localtime')) AS tickets";
        try (Connection c = Conexion.open(); Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            r.next();
            return new Resumen(r.getInt("productos"), r.getInt("unidades"), r.getInt("bajo"), r.getLong("hoy"), r.getInt("tickets"));
        }
    }
}
