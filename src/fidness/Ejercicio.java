package fidness;

import java.util.Objects;

public class Ejercicio {
    private String idEjercicio;
    private String nombre;
    private String categoria;
    private String descripcion;
    private String instrucciones;

    public Ejercicio(String idEjercicio, String nombre, String categoria, String descripcion, String instrucciones) {
        this.idEjercicio = idEjercicio;
        this.nombre = nombre;
        this.categoria = categoria;
        this.descripcion = descripcion;
        this.instrucciones = instrucciones;
    }

    public String getIdEjercicio() {
        return idEjercicio;
    }

    public String getNombre() {
        return nombre;
    }

    public String getCategoria() {
        return categoria;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public String getInstrucciones() {
        return instrucciones;
    }

    @Override
    public String toString() {
        return nombre;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Ejercicio)) return false;
        Ejercicio ejercicio = (Ejercicio) o;
        return Objects.equals(idEjercicio, ejercicio.idEjercicio);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idEjercicio);
    }
}
