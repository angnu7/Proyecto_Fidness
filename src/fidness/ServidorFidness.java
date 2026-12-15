package fidness;


import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ServidorFidness {
    private static final int PUERTO = 5000;

    public static void main(String[] args) {
        ExecutorService poolHilos = Executors.newCachedThreadPool();
        System.out.println("Servidor Fidness escuchando en el puerto " + PUERTO + "...");

        try (ServerSocket serverSocket = new ServerSocket(PUERTO)) {
            while (true) {
                Socket clienteSocket = serverSocket.accept();
                System.out.println("Cliente conectado: " + clienteSocket.getRemoteSocketAddress());
                poolHilos.execute(new ManejadorCliente(clienteSocket));
            }
        } catch (IOException e) {
            System.err.println("Error en ServidorFidness: " + e.getMessage());
        } finally {
            poolHilos.shutdown();
        }
    }

    private static class ManejadorCliente implements Runnable {
        private final Socket socket;

        public ManejadorCliente(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try (
                BufferedReader entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                PrintWriter salida = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true)
            ) {
                String mensaje;
                while ((mensaje = entrada.readLine()) != null) {
                    salida.println(procesarMensaje(mensaje));
                }
            } catch (IOException e) {
                System.out.println("Cliente desconectado: " + socket.getRemoteSocketAddress());
            } finally {
                try {
                    socket.close();
                } catch (IOException ignored) {
                }
            }
        }

        private String procesarMensaje(String mensaje) {
            String[] partes = mensaje.split("::");
            String comando = partes[0];

            try (Connection conn = ConexionMySQL.getConexion()) {
                switch (comando) {
                    case "LOGIN": {
                        if (partes.length < 3) return "ERROR::Faltan credenciales";
                        String sql = "SELECT id_usuario, nombre, correo FROM usuarios WHERE correo = ? AND contrasena = ?";
                        try (PreparedStatement ps = conn.prepareStatement(sql)) {
                            ps.setString(1, partes[1].trim());
                            ps.setString(2, partes[2]);
                            ResultSet rs = ps.executeQuery();
                            if (rs.next()) {
                                return "OK::" + rs.getString("id_usuario") + "::" + rs.getString("nombre") + "::" + rs.getString("correo");
                            }
                            return "FAIL::Correo o contraseña incorrectos";
                        }
                    }
                    case "CATALOGO": {
                        String categoria = (partes.length > 1) ? partes[1].trim() : "Todos";
                        String sql = categoria.equalsIgnoreCase("Todos")
                                ? "SELECT id_ejercicio, nombre, categoria, descripcion, instrucciones FROM ejercicios"
                                : "SELECT id_ejercicio, nombre, categoria, descripcion, instrucciones FROM ejercicios WHERE LOWER(categoria) = LOWER(?)";

                        try (PreparedStatement ps = conn.prepareStatement(sql)) {
                            if (!categoria.equalsIgnoreCase("Todos")) {
                                ps.setString(1, categoria);
                            }
                            ResultSet rs = ps.executeQuery();
                            StringBuilder sb = new StringBuilder("OK");
                            while (rs.next()) {
                                sb.append("##")
                                  .append(limpiar(rs.getString("id_ejercicio"))).append("|")
                                  .append(limpiar(rs.getString("nombre"))).append("|")
                                  .append(limpiar(rs.getString("categoria"))).append("|")
                                  .append(limpiar(rs.getString("descripcion"))).append("|")
                                  .append(limpiar(rs.getString("instrucciones")));
                            }
                            return sb.toString();
                        }
                    }
                    case "OBTENER_RUTINA": {
                        if (partes.length < 2) return "ERROR::Falta id_usuario";
                        String sql = "SELECT e.id_ejercicio, e.nombre, e.categoria, e.descripcion, e.instrucciones " +
                                     "FROM rutina_ejercicios r " +
                                     "JOIN ejercicios e ON r.id_ejercicio = e.id_ejercicio " +
                                     "WHERE r.id_usuario = ?";
                        try (PreparedStatement ps = conn.prepareStatement(sql)) {
                            ps.setString(1, partes[1].trim());
                            ResultSet rs = ps.executeQuery();
                            StringBuilder sb = new StringBuilder("OK");
                            while (rs.next()) {
                                sb.append("##")
                                  .append(limpiar(rs.getString("id_ejercicio"))).append("|")
                                  .append(limpiar(rs.getString("nombre"))).append("|")
                                  .append(limpiar(rs.getString("categoria"))).append("|")
                                  .append(limpiar(rs.getString("descripcion"))).append("|")
                                  .append(limpiar(rs.getString("instrucciones")));
                            }
                            return sb.toString();
                        }
                    }
                    case "AGREGAR_RUTINA": {
                        if (partes.length < 3) return "ERROR::Faltan datos";
                        String sql = "INSERT IGNORE INTO rutina_ejercicios (id_usuario, id_ejercicio) VALUES (?, ?)";
                        try (PreparedStatement ps = conn.prepareStatement(sql)) {
                            ps.setString(1, partes[1].trim());
                            ps.setString(2, partes[2].trim());
                            ps.executeUpdate();
                            return "OK::Ejercicio agregado";
                        }
                    }
                    case "ELIMINAR_RUTINA": {
                        if (partes.length < 3) return "ERROR::Faltan datos";
                        String sql = "DELETE FROM rutina_ejercicios WHERE id_usuario = ? AND id_ejercicio = ?";
                        try (PreparedStatement ps = conn.prepareStatement(sql)) {
                            ps.setString(1, partes[1].trim());
                            ps.setString(2, partes[2].trim());
                            ps.executeUpdate();
                            return "OK::Ejercicio eliminado";
                        }
                    }
                    default:
                        return "ERROR::Comando no válido";
                }
            } catch (SQLException e) {
                return "ERROR::MySQL: " + e.getMessage().replace("\n", " ");
            }
        }

        private String limpiar(String texto) {
            if (texto == null) return "";
            return texto.replace("|", "/").replace("##", "-").replace("\n", " ").replace("\r", " ");
        }
    }
}
