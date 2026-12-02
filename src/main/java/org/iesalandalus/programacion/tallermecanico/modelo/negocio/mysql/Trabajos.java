package org.iesalandalus.programacion.tallermecanico.modelo.negocio.mysql;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.iesalandalus.programacion.tallermecanico.modelo.TallerMecanicoExcepcion;
import org.iesalandalus.programacion.tallermecanico.modelo.dominio.Cliente;
import org.iesalandalus.programacion.tallermecanico.modelo.dominio.Mecanico;
import org.iesalandalus.programacion.tallermecanico.modelo.dominio.Revision;
import org.iesalandalus.programacion.tallermecanico.modelo.dominio.TipoTrabajo;
import org.iesalandalus.programacion.tallermecanico.modelo.dominio.Trabajo;
import org.iesalandalus.programacion.tallermecanico.modelo.dominio.Vehiculo;
import org.iesalandalus.programacion.tallermecanico.modelo.negocio.ITrabajos;

public class Trabajos implements ITrabajos {

    private static final String URL = "jdbc:mysql://localhost:3306/tallermecanico";
    private static final String USUARIO = "root";
    private static final String PASSWORD = "";

    private static Trabajos instancia;
    private Connection conexion;

    private Trabajos() {
    }

    public static Trabajos getInstancia() {
        if (instancia == null) {
            instancia = new Trabajos();
        }
        return instancia;
    }

    @Override
    public void comenzar() {
        try {
            conexion = DriverManager.getConnection(URL, USUARIO, PASSWORD);
        } catch (SQLException e) {
            throw new RuntimeException("Error al conectar con la base de datos: " + e.getMessage(), e);
        }
    }

    @Override
    public void terminar() {
        try {
            if (conexion != null && !conexion.isClosed()) {
                conexion.close();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al cerrar la conexión con la base de datos: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Trabajo> get() {
        List<Trabajo> trabajos = new ArrayList<>();
        String sql = "SELECT * FROM trabajos";
        try (PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                trabajos.add(mapearTrabajo(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al obtener los trabajos: " + e.getMessage(), e);
        }
        return trabajos;
    }

    @Override
    public List<Trabajo> get(Cliente cliente) {
        List<Trabajo> resultado = new ArrayList<>();
        if (cliente == null) {
            return resultado;
        }
        for (Trabajo trabajo : get()) {
            if (cliente.equals(trabajo.getCliente())) {
                resultado.add(trabajo);
            }
        }
        return resultado;
    }

    @Override
    public List<Trabajo> get(Vehiculo vehiculo) {
        List<Trabajo> resultado = new ArrayList<>();
        if (vehiculo == null) {
            return resultado;
        }
        for (Trabajo trabajo : get()) {
            if (vehiculo.equals(trabajo.getVehiculo())) {
                resultado.add(trabajo);
            }
        }
        return resultado;
    }

    @Override
    public Map<TipoTrabajo, Integer> getEstadisticasMensuales(LocalDate mes) {
        Map<TipoTrabajo, Integer> estadisticas = new EnumMap<>(TipoTrabajo.class);
        for (TipoTrabajo tipo : TipoTrabajo.values()) {
            estadisticas.put(tipo, 0);
        }
        if (mes == null) {
            return estadisticas;
        }
        for (Trabajo trabajo : get()) {
            LocalDate fecha = trabajo.getFechaInicio();
            if (fecha != null && fecha.getYear() == mes.getYear() && fecha.getMonth() == mes.getMonth()) {
                TipoTrabajo tipo = TipoTrabajo.get(trabajo); // Ajusta si usas otro método para obtener TipoTrabajo
                estadisticas.put(tipo, estadisticas.getOrDefault(tipo, 0) + 1);
            }
        }
        return estadisticas;
    }

    @Override
    public void insertar(Trabajo trabajo) throws TallerMecanicoExcepcion {
        if (trabajo == null) {
            throw new TallerMecanicoExcepcion("No se puede insertar un trabajo nulo.");
        }
        if (buscar(trabajo) != null) {
            throw new TallerMecanicoExcepcion("Ya existe ese trabajo en la base de datos.");
        }
        String sql = "INSERT INTO trabajos (dni_cliente, matricula_vehiculo, fecha_inicio, fecha_fin, horas) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            // TODO: Ajusta getter del DNI/NIF de Cliente y columnas de tu tabla trabajos
            ps.setString(1, trabajo.getCliente().getDni());
            ps.setString(2, trabajo.getVehiculo().matricula());
            ps.setDate(3, java.sql.Date.valueOf(trabajo.getFechaInicio()));
            ps.setDate(4, trabajo.getFechaFin() != null ? java.sql.Date.valueOf(trabajo.getFechaFin()) : null);
            ps.setInt(5, trabajo.getHoras());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new TallerMecanicoExcepcion("Error al insertar el trabajo: " + e.getMessage());
        }
    }

    @Override
    public Trabajo anadirHoras(Trabajo trabajo, int horas) throws TallerMecanicoExcepcion {
        Trabajo encontrado = buscar(trabajo);
        if (encontrado == null) {
            throw new TallerMecanicoExcepcion("No existe el trabajo indicado.");
        }
        encontrado.anadirHoras(horas);
        // TODO: Ejecuta el UPDATE de horas en MySQL si lo necesitas
        return encontrado;
    }

    @Override
    public Trabajo anadirPrecioMaterial(Trabajo trabajo, float precioMaterial) throws TallerMecanicoExcepcion {
        Trabajo encontrado = buscar(trabajo);
        if (encontrado == null) {
            throw new TallerMecanicoExcepcion("No existe el trabajo indicado.");
        }
        if (!(encontrado instanceof Mecanico mecanico)) {
            throw new TallerMecanicoExcepcion("No se puede añadir precio de material a un trabajo que no sea mecánico.");
        }
        mecanico.anadirPrecioMaterial(precioMaterial); // Ajusta el nombre si en Mecanico se llama distinto
        // TODO: Ejecuta el UPDATE del precio de material en MySQL si lo necesitas
        return encontrado;
    }

    @Override
    public Trabajo cerrar(Trabajo trabajo, LocalDate fechaFin) throws TallerMecanicoExcepcion {
        Trabajo encontrado = buscar(trabajo);
        if (encontrado == null) {
            throw new TallerMecanicoExcepcion("No existe el trabajo indicado.");
        }
        encontrado.cerrar(fechaFin);
        // TODO: Ejecuta el UPDATE de fecha_fin en MySQL si lo necesitas
        return encontrado;
    }

    @Override
    public Trabajo buscar(Trabajo trabajo) {
        if (trabajo == null) {
            return null;
        }
        for (Trabajo actual : get()) {
            if (actual.equals(trabajo)) {
                return actual;
            }
        }
        return null;
    }

    @Override
    public void borrar(Trabajo trabajo) throws TallerMecanicoExcepcion {
        if (trabajo == null) {
            throw new TallerMecanicoExcepcion("No se puede borrar un trabajo nulo.");
        }
        if (buscar(trabajo) == null) {
            throw new TallerMecanicoExcepcion("No existe ese trabajo en la base de datos.");
        }
        String sql = "DELETE FROM trabajos WHERE dni_cliente = ? AND matricula_vehiculo = ? AND fecha_inicio = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            // TODO: Ajusta getter del DNI/NIF de Cliente y columnas de tu tabla trabajos
            ps.setString(1, trabajo.getCliente().getDni());
            ps.setString(2, trabajo.getVehiculo().matricula());
            ps.setDate(3, java.sql.Date.valueOf(trabajo.getFechaInicio()));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new TallerMecanicoExcepcion("Error al borrar el trabajo: " + e.getMessage());
        }
    }

    private Trabajo mapearTrabajo(ResultSet rs) throws SQLException {
        // TODO: Reconstruye Cliente, Vehiculo y la subclase (Revision o Mecanico) según tu tabla SQL
        return null;
    }
}