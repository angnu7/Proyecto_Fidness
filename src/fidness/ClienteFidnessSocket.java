package fidness;


import java.io.*;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

public class ClienteFidnessSocket implements AutoCloseable {
    private final Socket socket;
    private final BufferedReader entrada;
    private final PrintWriter salida;

    public ClienteFidnessSocket(String host, int puerto) throws IOException {
        this.socket = new Socket(host, puerto);
        this.entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        this.salida = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true);
    }

    public synchronized String enviarComando(String comando) throws IOException {
        salida.println(comando);
        String respuesta = entrada.readLine();
        if (respuesta == null) {
            throw new IOException("Conexión cerrada por el servidor.");
        }
        if (respuesta.startsWith("ERROR::")) {
            throw new IOException(respuesta.substring(7));
        }
        return respuesta;
    }

    public Usuario autenticar(String correo, String contrasena) throws IOException {
        String resp = enviarComando("LOGIN::" + correo + "::" + contrasena);
        if (resp.startsWith("OK::")) {
            String[] datos = resp.split("::");
            return new Usuario(datos[1], datos[2], datos[3], contrasena);
        }
        return null;
    }

    public List<Ejercicio> obtenerCatalogo(String categoria) throws IOException {
        String resp = enviarComando("CATALOGO::" + categoria);
        return parsearEjercicios(resp);
    }

    public List<Ejercicio> obtenerRutinaUsuario(String idUsuario) throws IOException {
        String resp = enviarComando("OBTENER_RUTINA::" + idUsuario);
        return parsearEjercicios(resp);
    }

    public void agregarEjercicioARutina(String idUsuario, String idEjercicio) throws IOException {
        enviarComando("AGREGAR_RUTINA::" + idUsuario + "::" + idEjercicio);
    }

    public void eliminarEjercicioDeRutina(String idUsuario, String idEjercicio) throws IOException {
        enviarComando("ELIMINAR_RUTINA::" + idUsuario + "::" + idEjercicio);
    }

    private List<Ejercicio> parsearEjercicios(String resp) {
        List<Ejercicio> lista = new ArrayList<>();
        if (resp.startsWith("OK")) {
            String cuerpo = resp.length() > 2 ? resp.substring(2) : "";
            if (!cuerpo.isEmpty()) {
                String[] bloques = cuerpo.split("##");
                for (String bloque : bloques) {
                    if (bloque.isEmpty()) continue;
                    String[] campos = bloque.split("\\|", -1);
                    if (campos.length >= 5) {
                        lista.add(new Ejercicio(campos[0], campos[1], campos[2], campos[3], campos[4]));
                    }
                }
            }
        }
        return lista;
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}
