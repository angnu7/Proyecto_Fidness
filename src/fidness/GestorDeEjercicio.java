package fidness;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class GestorDeEjercicio {
    private final ClienteFidnessSocket cliente;

    public GestorDeEjercicio(ClienteFidnessSocket cliente) {
        this.cliente = cliente;
    }

    public List<Ejercicio> obtenerTodos() {
        try {
            return cliente.obtenerCatalogo("Todos");
        } catch (IOException e) {
            System.err.println("Error al obtener catálogo: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    public List<Ejercicio> buscarPorCategoria(String categoria) {
        try {
            return cliente.obtenerCatalogo(categoria);
        } catch (IOException e) {
            System.err.println("Error al filtrar catálogo: " + e.getMessage());
            return new ArrayList<>();
        }
    }
}
