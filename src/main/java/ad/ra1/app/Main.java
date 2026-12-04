package ad.ra1.app;

import ad.ra1.ficheros.AccesoJugadores; // Convierte el CSV y maneja el binario de Golea.
import ad.ra1.ficheros.BenchmarkLectura;
import ad.ra1.ficheros.GestorFicheros;
import ad.ra1.modelo.Jugador; // Representa los datos de cada jugador en memoria.
import ad.ra1.modelo.Producto;
import ad.ra1.servicio.InventarioException;
import ad.ra1.servicio.ServicioInventario;
import ad.ra1.servicio.ServicioInventario.Metodo;
import ad.ra1.xml.EscritorXml;
import ad.ra1.xml.LectorJugadoresXml; // Lee y consulta el XML de jugadores de Golea.

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Scanner;

/**
 * Menú de demostración del proyecto de referencia (inventario de una tienda de informática).
 * Cada opción indica el criterio del RA1 que ilustra.
 */
public class Main {

    private static final Path DATOS = Path.of("datos");
    private static final Path SALIDA = Path.of("salida");
    private static final Path INVENTARIO = DATOS.resolve("inventario.xml");

    private static final GestorFicheros gestor = new GestorFicheros();
    private static final AccesoJugadores acceso = new AccesoJugadores();
    private static final ServicioInventario servicio = new ServicioInventario();

    /**
     * Abre el menú RA1 y comparte un único Scanner para leer opciones y pausas.
     *
     * @param args argumentos de inicio, que este menú no necesita
     */
    public static void main(String[] args) {
        try (Scanner teclado = new Scanner(System.in)) {
            boolean salir = false;
            while (!salir) {
                System.out.println();
                System.out.println("===== INVENTARIO - RA1 Acceso a Datos =====");
                System.out.println("1. Golea: ficheros y directorios           (criterio a)");
                System.out.println("2. Golea: acceso a ficheros de jugadores   (criterio b)");
                System.out.println("3. Golea: leer XML con DOM, StAX y XPath   (criterio c)");
                System.out.println("4. Escribir y modificar XML                (criterio d)");
                System.out.println("5. Convertir XML a HTML, CSV y JSON        (criterio e)");
                System.out.println("6. Excepciones: casos de error             (criterio f)");
                System.out.println("7. Comparar velocidades de lectura         (criterio b)");
                System.out.println("0. Salir");
                System.out.print("Elige: ");
                if (!teclado.hasNextLine()) {
                    break;
                }
                String opcion = teclado.nextLine().trim();
                try {
                    switch (opcion) {
                        case "1" -> demoFicheros(teclado);
                        case "2" -> demoAcceso();
                        case "3" -> demoLecturaXml();
                        case "4" -> demoEscrituraXml();
                        case "5" -> demoConversion();
                        case "6" -> demoExcepciones();
                        case "7" -> BenchmarkLectura.ejecutar(200_000, System.out);
                        case "0" -> salir = true;
                        default -> System.out.println("Opción no válida.");
                    }
                } catch (InventarioException e) {
                    System.out.println("[ERROR] " + e.getMessage());
                } catch (IOException | RuntimeException e) {
                    System.out.println("[ERROR] " + e.getMessage());
                } catch (Exception e) {
                    System.out.println("[ERROR INESPERADO] " + e);
                }
            }
            System.out.println("Fin.");
        }
    }

    // ------------------------------------------------------------------ a
    private static void demoFicheros(Scanner teclado) throws IOException {
        // El directorio de trabajo es el que se configura al lanzar Main.
        // Con la raíz del proyecto como directorio de trabajo, la ruta física
        // queda dentro de salida/golea/actividad1a. Path solo guarda la ruta en RAM.
        Path base = gestor.resolverSeguro(SALIDA, "golea/actividad1a");
        System.out.println("\n-- Golea · Actividad AD-1.a --");
        System.out.println("Directorio de trabajo: " + Path.of("").toAbsolutePath());
        System.out.println("Carpeta de la actividad: " + base);

        gestor.crearDirectorio(base);
        if (!gestor.listar(base).isEmpty()) {
            System.out.println("Demostración detenida. La carpeta contiene datos previos: " + base);
            return;
        }

        if (!pausar(teclado)) {
            return;
        }
        if (!gestor.listar(base).isEmpty()) {
            System.out.println("Demostración detenida. La carpeta contiene datos: " + base);
            return;
        }

        System.out.println("\n-- Crear, copiar y renombrar --");
        Path informes = gestor.crearDirectorio(base.resolve("informes/2026"));
        Path jugadores = gestor.crearFichero(base.resolve("jugadores.txt"));
        // El String está en RAM. Files.writeString lo escribe en disco como UTF-8.
        String plantilla = """
                Dorsal;Nombre;Posición
                4;Vega Salcedo;Defensa
                8;Leo Ribera;Centrocampista
                11;Nora Campos;Delantera
                """;
        Files.writeString(jugadores, plantilla);
        System.out.println("Creado: " + base.relativize(jugadores));

        Path copia = gestor.copiar(jugadores, informes.resolve("jugadores.txt"), false);
        System.out.println("Copia: " + base.relativize(copia));
        Path informe = gestor.mover(copia, informes.resolve("plantilla-golea.txt"), false);
        System.out.println("Copia renombrada: " + base.relativize(informe));

        System.out.println("\n-- Listar y buscar --");
        System.out.println("Contenido de la carpeta de la actividad:");
        for (Path entrada : gestor.listar(base)) {
            System.out.println("  " + entrada.getFileName());
        }
        System.out.println("Ficheros *.txt (búsqueda recursiva):");
        for (Path coincidencia : gestor.buscarRecursivo(base, "*.txt")) {
            System.out.println("  " + base.relativize(coincidencia));
        }

        System.out.println("\n-- Atributos --");
        System.out.println(gestor.describir(jugadores));
        System.out.println("Tamaño total de los ficheros: " + gestor.tamanoTotal(base) + " bytes");

        System.out.println("\n-- Validar rutas --");
        Path permitida = gestor.resolverSeguro(base, "informes/2026/plantilla-golea.txt");
        System.out.println("Ruta permitida: " + permitida);
        try {
            // Solo se comprueba la ruta. Aquí no se abre ningún fichero.
            gestor.resolverSeguro(base, "../../secreto.txt");
        } catch (IllegalArgumentException e) {
            System.out.println("Ruta rechazada: " + e.getMessage());
        }

        System.out.println("\n-- Borrado simple --");
        try {
            gestor.eliminar(base);
        } catch (DirectoryNotEmptyException e) {
            // catch permite mostrar el fallo esperado y continuar con la demostración.
            System.out.println("La carpeta sigue intacta porque tiene contenido (DirectoryNotEmptyException).");
        }

        if (!pausar(teclado)) {
            return;
        }

        System.out.println("\n-- Borrado recursivo --");
        gestor.eliminarRecursivo(base);
        if (Files.notExists(base, LinkOption.NOFOLLOW_LINKS)) {
            System.out.println("Carpeta de la actividad eliminada: " + base);
        } else {
            System.out.println("No se ha podido confirmar la eliminación de la carpeta: " + base);
        }
        pausar(teclado);
    }

    private static boolean pausar(Scanner teclado) {
        System.out.println();
        System.out.println("Pulsa Intro para continuar");
        if (!teclado.hasNextLine()) {
            return false;
        }
        teclado.nextLine();
        return true;
    }

    // ------------------------------------------------------------------ b
    private static void demoAcceso() throws IOException {
        Path csv = DATOS.resolve("jugadores.csv");
        Path binario = gestor.resolverSeguro(SALIDA, "golea/actividad1b/jugadores.dat");

        System.out.println("-- Texto secuencial: leer " + csv + " --");
        List<Jugador> jugadores = acceso.leerCsv(csv);
        if (jugadores.size() < 3) {
            throw new IOException("La demostración necesita al menos tres jugadores");
        }
        for (Jugador jugador : jugadores) {
            System.out.println("  " + jugador);
        }

        System.out.println("-- Escritura y lectura del binario secuencial --");
        gestor.crearDirectorio(binario.getParent());
        acceso.escribirBinario(binario, jugadores);
        System.out.println("Fichero: " + binario);
        System.out.println(jugadores.size() + " registros × " + AccesoJugadores.TAM_REGISTRO
                + " bytes = " + Files.size(binario) + " bytes");
        List<Jugador> antes = acceso.leerBinario(binario);
        System.out.println("Registros recuperados en orden: " + antes.size());
        for (Jugador jugador : antes) {
            System.out.println("  " + jugador);
        }

        int indice = 2;
        System.out.println("-- Acceso aleatorio: tercer jugador (índice " + indice + ") --");
        System.out.println("Antes:   " + acceso.leerRegistro(binario, indice));
        int dorsal = dorsalLibre(antes);
        acceso.actualizarDorsal(binario, indice, dorsal);
        System.out.println("Después: " + acceso.leerRegistro(binario, indice));

        // Se compara lo leído antes en RAM con otra lectura del fichero tras la escritura.
        List<Jugador> despues = acceso.leerBinario(binario);
        if (antes.size() != despues.size()) {
            throw new IOException("Ha cambiado el número de registros del binario");
        }
        for (int i = 0; i < antes.size(); i++) {
            if (i != indice && !mismosDatos(antes.get(i), despues.get(i))) {
                throw new IOException("Se han modificado los datos del registro " + i);
            }
        }
        System.out.println("Comprobación: los otros " + (antes.size() - 1) + " registros conservan sus datos.");
    }

    private static int dorsalLibre(List<Jugador> jugadores) throws IOException {
        boolean[] ocupados = new boolean[100];
        for (Jugador jugador : jugadores) {
            ocupados[jugador.getDorsal()] = true;
        }
        for (int dorsal = 1; dorsal < ocupados.length; dorsal++) {
            if (!ocupados[dorsal]) {
                return dorsal;
            }
        }
        throw new IOException("No hay ningún dorsal libre entre 1 y 99");
    }

    private static boolean mismosDatos(Jugador primero, Jugador segundo) {
        return primero.getId() == segundo.getId()
                && primero.getNombre().equals(segundo.getNombre())
                && primero.getPosicion().equals(segundo.getPosicion())
                && primero.getDorsal() == segundo.getDorsal()
                && primero.getEdad() == segundo.getEdad()
                && Double.compare(primero.getCuotaMensual(), segundo.getCuotaMensual()) == 0;
    }

    // ------------------------------------------------------------------ c
    private static void demoLecturaXml() throws Exception {
        Path fichero = DATOS.resolve("jugadores.xml");
        LectorJugadoresXml lector = new LectorJugadoresXml();
        System.out.println("-- Lectura de " + fichero + " --");
        List<Jugador> dom = lector.leerConDom(fichero);
        List<Jugador> stax = lector.leerConStax(fichero);
        for (Jugador jugador : dom) {
            System.out.println("  " + jugador);
        }

        boolean coinciden = dom.size() == stax.size();
        for (int i = 0; coinciden && i < dom.size(); i++) {
            coinciden = mismosDatos(dom.get(i), stax.get(i));
        }
        System.out.println("DOM: " + dom.size() + " jugadores | StAX: " + stax.size() + " jugadores");
        System.out.println("¿Coinciden todos los campos en el mismo orden? " + (coinciden ? "Sí" : "No"));
        for (Jugador jugador : dom) {
            if (jugador.getPosicion().contains("&")) {
                System.out.println("Texto recuperado de XML: " + jugador.getPosicion());
            }
        }

        int id = 3;
        System.out.println("-- XPath: jugador con id " + id + " --");
        Jugador encontrado = lector.buscarPorId(fichero, id);
        if (encontrado == null) {
            System.out.println("No se encontró ningún jugador con ese id.");
        } else {
            System.out.println("  " + encontrado);
        }

        int edadMinima = 23;
        System.out.println("-- XPath: jugadores de más de " + edadMinima + " años --");
        List<Jugador> mayores = lector.filtrarPorEdadMinima(fichero, edadMinima);
        for (Jugador jugador : mayores) {
            System.out.println("  " + jugador.getNombre() + " | edad " + jugador.getEdad());
        }
        System.out.println("Jugadores encontrados: " + mayores.size());
    }

    // ------------------------------------------------------------------ d
    private static void demoEscrituraXml() throws Exception {
        Files.createDirectories(SALIDA);
        List<Producto> productos = servicio.cargar(INVENTARIO, Metodo.DOM);
        EscritorXml escritor = new EscritorXml();

        Path conDom = SALIDA.resolve("inventario-dom.xml");
        Path conStax = SALIDA.resolve("inventario-stax.xml");
        escritor.escribirConDom(conDom, LocalDate.of(2026, 10, 15), productos);
        servicio.guardar(conStax, LocalDate.of(2026, 10, 15), productos);
        System.out.println("Escritos: " + conDom + " y " + conStax);
        System.out.println("¿Se leen igual? " + servicio.cargar(conDom, Metodo.DOM).equals(servicio.cargar(conStax, Metodo.STAX)));

        System.out.println("-- Modificar un fichero existente --");
        servicio.anadirProducto(conDom, new Producto(7, "Altavoces <Pro> & Cía", "Audio", new BigDecimal("89.90"), 12));
        escritor.actualizarStock(conDom, 4, 30);
        escritor.eliminarProducto(conDom, 2);
        System.out.println("Añadido el producto 7 (con caracteres especiales), cambiado el stock del 4 y eliminado el 2.");
        System.out.println(Files.readString(conDom));
    }

    // ------------------------------------------------------------------ e
    private static void demoConversion() throws Exception {
        Files.createDirectories(SALIDA);
        servicio.exportar(INVENTARIO, Path.of("xslt", "inventario-html.xsl"), SALIDA.resolve("inventario.html"));
        servicio.exportar(INVENTARIO, Path.of("xslt", "inventario-csv.xsl"), SALIDA.resolve("inventario.csv"));
        servicio.exportarJson(INVENTARIO, SALIDA.resolve("inventario.json"));
        System.out.println("Generados en salida/: inventario.html, inventario.csv e inventario.json");
        System.out.println("-- inventario.csv --");
        System.out.println(Files.readString(SALIDA.resolve("inventario.csv")));
        System.out.println("-- inventario.json --");
        System.out.println(Files.readString(SALIDA.resolve("inventario.json")));
    }

    // ------------------------------------------------------------------ f
    private static void demoExcepciones() {
        probar("Fichero que no existe", () -> servicio.cargar(DATOS.resolve("no-existe.xml"), Metodo.DOM));
        probar("XML mal formado (DOM)", () -> servicio.cargar(DATOS.resolve("inventario-malformado.xml"), Metodo.DOM));
        probar("XML mal formado (StAX)", () -> servicio.cargar(DATOS.resolve("inventario-malformado.xml"), Metodo.STAX));
        probar("XML con DOCTYPE (ataque XXE)", () -> servicio.cargar(DATOS.resolve("inventario-peligroso.xml"), Metodo.SAX));
        probar("Precio que no es un número", () -> servicio.cargar(DATOS.resolve("inventario-precio-erroneo.xml"), Metodo.DOM));
        probar("Producto duplicado", () -> servicio.anadirProducto(INVENTARIO, new Producto(1, "Repetido", "x", BigDecimal.ONE, 1)));
        System.out.println("\nCada caso se ha manejado SIN que el programa se detenga.");
    }

    @FunctionalInterface
    private interface Caso {
        void ejecutar() throws Exception;
    }

    private static void probar(String descripcion, Caso caso) {
        System.out.println("\n>> " + descripcion);
        try {
            caso.ejecutar();
            System.out.println("   (no ha fallado)");
        } catch (InventarioException e) {
            System.out.println("   Mensaje al usuario: " + e.getMessage());
            System.out.println("   Causa técnica (solo para el log): " + e.getCause().getClass().getSimpleName());
        } catch (Exception e) {
            System.out.println("   Excepción no prevista: " + e);
        }
    }
}
