package ad.ra1.ficheros;

import java.io.BufferedReader; // Lee texto línea a línea con un búfer.
import java.io.BufferedWriter; // Agrupa la escritura del fichero de prueba.
import java.io.IOException; // Comunica fallos de lectura y escritura.
import java.io.PrintStream; // Recibe la salida de la comparación.
import java.io.UncheckedIOException; // Envuelve los errores de lectura de un Stream.
import java.nio.charset.StandardCharsets; // Permite usar UTF-8 en todas las variantes.
import java.nio.file.Files; // Crea, abre y elimina el fichero temporal.
import java.nio.file.Path; // Representa la ruta del fichero.
import java.util.Arrays; // Ordena los tiempos para obtener la mediana.
import java.util.Iterator; // Recorre las líneas del Stream una a una.
import java.util.Scanner; // Lee líneas mediante hasNextLine y nextLine.
import java.util.stream.Stream; // Es el tipo de flujo que devuelve Files.lines.

/** Comparación orientativa de formas de leer un fichero de texto (criterio b). */
public final class BenchmarkLectura {

    private enum Metodo {
        BUFFERED_READER("BufferedReader"),
        READ_ALL_LINES("Files.readAllLines"),
        FILES_LINES("Files.lines"),
        SCANNER("Scanner");

        private final String nombre;

        Metodo(String nombre) {
            this.nombre = nombre;
        }
    }

    private BenchmarkLectura() {
    }

    /**
     * Genera un fichero temporal de Golea y muestra la mediana de cinco lecturas por método.
     * @param lineas número de líneas del fichero de prueba
     * @param salida flujo en el que se muestran las medianas
     * @throws IOException si falla el acceso o no se cuentan todas las líneas
     */
    public static void ejecutar(int lineas, PrintStream salida) throws IOException {
        Path fichero = Files.createTempFile("golea-benchmark-", ".txt");
        try {
            generar(fichero, lineas);
            salida.printf("Golea: %,d líneas de prueba, %.1f MiB%n", lineas, Files.size(fichero) / 1_048_576.0);
            salida.println("Cinco lecturas por método");
            for (Metodo metodo : Metodo.values()) {
                medir(salida, fichero, metodo, lineas);
            }
        } finally {
            Files.deleteIfExists(fichero);
        }
    }

    private static void generar(Path fichero, int lineas) throws IOException {
        // El escritor acumula texto en RAM y lo vuelca al fichero al llenar el búfer o cerrarse.
        try (BufferedWriter escritor = Files.newBufferedWriter(fichero, StandardCharsets.UTF_8)) {
            for (int i = 0; i < lineas; i++) {
                escritor.write((i + 1) + ";Jugador " + i + ";Defensa;" + (i % 99 + 1) + ";"
                        + (i % 18 + 18) + ";25.50");
                escritor.newLine();
            }
        }
    }

    private static void medir(PrintStream salida, Path fichero, Metodo metodo, int lineas) throws IOException {
        long[] tiempos = new long[5];
        for (int i = 0; i < tiempos.length; i++) {
            long inicio = System.nanoTime();
            long leidas = contar(fichero, metodo);
            tiempos[i] = System.nanoTime() - inicio;
            if (leidas != lineas) {
                throw new IOException(metodo.nombre + " contó " + leidas + " líneas, se esperaban " + lineas);
            }
        }
        Arrays.sort(tiempos);
        salida.printf("  %-20s %9.3f ms (mediana)   líneas: %d%n", metodo.nombre, tiempos[2] / 1_000_000.0, lineas);
    }

    private static long contar(Path fichero, Metodo metodo) throws IOException {
        if (metodo == Metodo.READ_ALL_LINES) {
            // En este método se conserva todo el texto en RAM hasta obtener el tamaño de la lista.
            return Files.readAllLines(fichero, StandardCharsets.UTF_8).size();
        }
        if (metodo == Metodo.BUFFERED_READER) {
            long lineas = 0;
            try (BufferedReader lector = Files.newBufferedReader(fichero, StandardCharsets.UTF_8)) {
                while (lector.readLine() != null) {
                    lineas++;
                }
            }
            return lineas;
        }
        if (metodo == Metodo.FILES_LINES) {
            long lineas = 0;
            // El iterador va pidiendo las líneas al flujo. try-with-resources cierra el fichero.
            try (Stream<String> flujo = Files.lines(fichero, StandardCharsets.UTF_8)) {
                Iterator<String> iterador = flujo.iterator();
                while (iterador.hasNext()) {
                    iterador.next();
                    lineas++;
                }
            } catch (UncheckedIOException e) {
                throw e.getCause();
            }
            return lineas;
        }
        long lineas = 0;
        try (Scanner lector = new Scanner(fichero, StandardCharsets.UTF_8)) {
            while (lector.hasNextLine()) {
                lector.nextLine();
                lineas++;
            }
            // Scanner guarda el fallo de E/S en ioException. Se propaga al menú como IOException.
            IOException fallo = lector.ioException();
            if (fallo != null) {
                throw fallo;
            }
        }
        return lineas;
    }
}
