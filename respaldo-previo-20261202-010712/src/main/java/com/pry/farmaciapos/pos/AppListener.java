package com.pry.farmaciapos.pos;
import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;
@WebListener
public class AppListener implements ServletContextListener {
    @Override public void contextInitialized(ServletContextEvent event) {
        try { Database.initialize(); }
        catch (Exception ex) { throw new IllegalStateException("No fue posible iniciar la base de datos SQLite de Farmacia POS", ex); }
    }
}
