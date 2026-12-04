package ad.ra1.modelo;

/** Datos de un jugador de Golea. La cuota mensual es un importe de ejemplo. */
public final class Jugador {

    private final int id;
    private final String nombre;
    private final String posicion;
    private final int dorsal;
    private final int edad;
    private final double cuotaMensual;

    /** Construye un jugador con los seis campos de la práctica. */
    public Jugador(int id, String nombre, String posicion, int dorsal, int edad, double cuotaMensual) {
        this.id = id;
        this.nombre = nombre;
        this.posicion = posicion;
        this.dorsal = dorsal;
        this.edad = edad;
        this.cuotaMensual = cuotaMensual;
    }

    /** Devuelve el identificador del jugador. */
    public int getId() {
        return id;
    }

    /** Devuelve el nombre del jugador. */
    public String getNombre() {
        return nombre;
    }

    /** Devuelve la posición en el campo. */
    public String getPosicion() {
        return posicion;
    }

    /** Devuelve el número de la camiseta. */
    public int getDorsal() {
        return dorsal;
    }

    /** Devuelve la edad en años. */
    public int getEdad() {
        return edad;
    }

    /** Devuelve la cuota mensual de ejemplo. */
    public double getCuotaMensual() {
        return cuotaMensual;
    }

    /** Devuelve los datos del jugador en una línea para mostrarlos en consola. */
    @Override
    public String toString() {
        return "ID " + id + " | " + nombre + " | " + posicion + " | dorsal " + dorsal
                + " | edad " + edad + " | cuota mensual " + cuotaMensual;
    }
}
