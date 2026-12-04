package ad.ra1.ficheros;

import ad.ra1.modelo.Jugador; // Representa en memoria los datos de cada fila o registro.

import java.io.BufferedInputStream; // Lee bloques de bytes por adelantado.
import java.io.BufferedOutputStream; // Agrupa escrituras de bytes antes de enviarlas al fichero.
import java.io.BufferedReader; // Acumula caracteres y permite leer una línea cada vez.
import java.io.DataInput; // Lectura de tipos Java común al acceso secuencial y aleatorio.
import java.io.DataInputStream; // Lee tipos Java desde un flujo de bytes.
import java.io.DataOutputStream; // Escribe tipos Java con tamaños definidos.
import java.io.IOException; // Comunica fallos de lectura y escritura.
import java.io.RandomAccessFile; // Permite cambiar la posición de lectura y escritura con seek.
import java.nio.charset.StandardCharsets; // Proporciona la codificación UTF-8 del CSV.
import java.nio.file.Files; // Abre flujos y consulta el tamaño en disco.
import java.nio.file.Path; // Representa las rutas.
import java.util.ArrayList; // Permite ir añadiendo jugadores en memoria.
import java.util.List; // Expone los jugadores en el orden de lectura.

/** Lectura y escritura del CSV y del binario de jugadores de Golea. */
public final class AccesoJugadores {

    private static final String CABECERA = "id;nombre;posicion;dorsal;edad;cuotaMensual";
    private static final int CARACTERES_TEXTO = 20;
    // Antes del dorsal hay un int y dos textos de 20 unidades de 2 bytes cada uno.
    private static final int OFFSET_DORSAL = Integer.BYTES + 2 * CARACTERES_TEXTO * Character.BYTES;

    /** Prepara el acceso a los ficheros de jugadores. */
    public AccesoJugadores() {
    }

    /** Bytes por registro, incluidos el dorsal, la edad y la cuota que siguen a los textos. */
    public static final int TAM_REGISTRO = OFFSET_DORSAL + 2 * Integer.BYTES + Double.BYTES;

    /**
     * Lee el CSV en UTF-8 y devuelve una lista de jugadores en memoria.
     * @param fichero ruta del fichero
     * @return jugadores en el orden de las filas
     * @throws IOException si falla la lectura o la cabecera o una fila tiene un formato incorrecto
     */
    public List<Jugador> leerCsv(Path fichero) throws IOException {
        List<Jugador> jugadores = new ArrayList<>();
        // try-with-resources cierra el lector incluso si se detecta un error.
        try (BufferedReader lector = Files.newBufferedReader(fichero, StandardCharsets.UTF_8)) {
            if (!CABECERA.equals(lector.readLine())) {
                throw new IOException("Línea 1: se esperaba la cabecera " + CABECERA);
            }
            int numeroLinea = 1;
            String linea;
            while ((linea = lector.readLine()) != null) {
                numeroLinea++;
                if (linea.isBlank()) {
                    continue;
                }
                String[] campos = linea.split(";", -1);
                if (campos.length != 6) {
                    throw new IOException("Línea " + numeroLinea + ": se esperaban 6 campos y hay " + campos.length);
                }
                try {
                    Jugador jugador = new Jugador(Integer.parseInt(campos[0].trim()), campos[1].trim(),
                            campos[2].trim(), Integer.parseInt(campos[3].trim()),
                            Integer.parseInt(campos[4].trim()), Double.parseDouble(campos[5].trim()));
                    validarJugador(jugador);
                    jugadores.add(jugador);
                } catch (NumberFormatException e) {
                    throw new IOException("Línea " + numeroLinea + ": número con formato incorrecto", e);
                } catch (IllegalArgumentException e) {
                    throw new IOException("Línea " + numeroLinea + ": " + e.getMessage(), e);
                }
            }
        }
        return jugadores;
    }

    /**
     * Guarda los jugadores como registros fijos en disco. Sustituye el binario si ya existe.
     * @param fichero ruta del fichero
     * @param jugadores lista de jugadores en el orden de escritura
     * @throws IllegalArgumentException si un jugador contiene valores no admitidos por el formato
     * @throws IOException si falla la escritura
     */
    public void escribirBinario(Path fichero, List<Jugador> jugadores) throws IOException {
        // Validamos toda la lista antes de abrir el destino para no truncarlo por un error de formato.
        for (Jugador jugador : jugadores) {
            validarJugador(jugador);
        }
        // El búfer agrupa bytes en RAM. Al cerrar el flujo exterior se vacía y se cierran los flujos internos.
        try (DataOutputStream salida = new DataOutputStream(
                new BufferedOutputStream(Files.newOutputStream(fichero)))) {
            for (Jugador jugador : jugadores) {
                salida.writeInt(jugador.getId());
                escribirTextoFijo(salida, jugador.getNombre());
                escribirTextoFijo(salida, jugador.getPosicion());
                salida.writeInt(jugador.getDorsal());
                salida.writeInt(jugador.getEdad());
                salida.writeDouble(jugador.getCuotaMensual());
            }
        }
    }

    /**
     * Lee el binario de principio a fin y devuelve los jugadores en memoria.
     * @param fichero ruta del fichero
     * @return jugadores en el orden del fichero
     * @throws IOException si falla la lectura o hay un registro incompleto
     */
    public List<Jugador> leerBinario(Path fichero) throws IOException {
        long registros = contarRegistros(Files.size(fichero));
        List<Jugador> jugadores = new ArrayList<>();
        // El búfer trae bloques de disco, mientras que DataInputStream interpreta los campos.
        try (DataInputStream entrada = new DataInputStream(
                new BufferedInputStream(Files.newInputStream(fichero)))) {
            for (long i = 0; i < registros; i++) {
                jugadores.add(leerJugador(entrada));
            }
        }
        return jugadores;
    }

    /**
     * Lee directamente el registro indicado mediante un índice que empieza en cero.
     * @param fichero ruta del fichero
     * @param indice posición del registro, empezando en cero
     * @return jugador del registro indicado
     * @throws IndexOutOfBoundsException si el índice no corresponde a un registro
     * @throws IOException si falla la lectura o el fichero tiene un registro incompleto
     */
    public Jugador leerRegistro(Path fichero, int indice) throws IOException {
        try (RandomAccessFile acceso = new RandomAccessFile(fichero.toFile(), "r")) {
            acceso.seek(inicioRegistro(acceso, indice));
            return leerJugador(acceso);
        }
    }

    /**
     * Sobrescribe los cuatro bytes del dorsal del registro indicado.
     * @param fichero ruta del fichero
     * @param indice posición del registro, empezando en cero
     * @param dorsal nuevo número de camiseta
     * @throws IllegalArgumentException si el dorsal está fuera del intervalo de 1 a 99
     * @throws IndexOutOfBoundsException si el índice no corresponde a un registro
     * @throws IOException si falla el acceso o el fichero tiene un registro incompleto
     */
    public void actualizarDorsal(Path fichero, int indice, int dorsal) throws IOException {
        validarDorsal(dorsal);
        // Consulta el tamaño primero para que el modo rw no cree un fichero si falta.
        Files.size(fichero);
        try (RandomAccessFile acceso = new RandomAccessFile(fichero.toFile(), "rw")) {
            long inicio = inicioRegistro(acceso, indice);
            // seek coloca el cursor en ese byte. Aquí saltamos además los campos anteriores al dorsal.
            acceso.seek(inicio + OFFSET_DORSAL);
            acceso.writeInt(dorsal);
        }
    }

    private long inicioRegistro(RandomAccessFile acceso, int indice) throws IOException {
        long registros = contarRegistros(acceso.length());
        if (indice < 0 || indice >= registros) {
            throw new IndexOutOfBoundsException("Índice " + indice + " fuera de rango. Registros: " + registros);
        }
        // Cada registro ocupa los mismos bytes. Con long la multiplicación no desborda un int.
        return (long) indice * TAM_REGISTRO;
    }

    private long contarRegistros(long bytes) throws IOException {
        if (bytes % TAM_REGISTRO != 0) {
            throw new IOException("Registro incompleto: " + bytes + " bytes no son múltiplo de " + TAM_REGISTRO);
        }
        return bytes / TAM_REGISTRO;
    }

    private Jugador leerJugador(DataInput entrada) throws IOException {
        // La lectura debe respetar el orden y los tamaños de escritura para interpretar cada campo.
        int id = entrada.readInt();
        String nombre = leerTextoFijo(entrada);
        String posicion = leerTextoFijo(entrada);
        int dorsal = entrada.readInt();
        int edad = entrada.readInt();
        double cuota = entrada.readDouble();
        return new Jugador(id, nombre, posicion, dorsal, edad, cuota);
    }

    private void escribirTextoFijo(DataOutputStream salida, String texto) throws IOException {
        for (int i = 0; i < CARACTERES_TEXTO; i++) {
            if (i < texto.length()) {
                salida.writeChar(texto.charAt(i));
            } else {
                salida.writeChar('\0');
            }
        }
    }

    private String leerTextoFijo(DataInput entrada) throws IOException {
        StringBuilder texto = new StringBuilder();
        for (int i = 0; i < CARACTERES_TEXTO; i++) {
            char caracter = entrada.readChar();
            if (caracter != '\0') {
                texto.append(caracter);
            }
        }
        return texto.toString();
    }

    private void validarJugador(Jugador jugador) {
        validarTexto("nombre", jugador.getNombre());
        validarTexto("posición", jugador.getPosicion());
        validarDorsal(jugador.getDorsal());
        if (!Double.isFinite(jugador.getCuotaMensual())) {
            throw new IllegalArgumentException("La cuota mensual debe ser un número finito");
        }
    }

    private void validarTexto(String campo, String texto) {
        if (texto == null || texto.isBlank() || texto.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("El campo " + campo + " debe tener texto y no contener caracteres nulos");
        }
        if (texto.length() > CARACTERES_TEXTO) {
            throw new IllegalArgumentException("El campo " + campo + " supera las " + CARACTERES_TEXTO
                    + " unidades de texto UTF-16 permitidas");
        }
    }

    private void validarDorsal(int dorsal) {
        if (dorsal < 1 || dorsal > 99) {
            throw new IllegalArgumentException("El dorsal debe estar entre 1 y 99");
        }
    }
}
