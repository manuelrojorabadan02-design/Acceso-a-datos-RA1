package ad.ra1.app;

import ad.ra1.ficheros.AccesoJugadores; // Convierte el CSV y maneja el binario de Golea.
import ad.ra1.ficheros.BenchmarkLectura;
import ad.ra1.ficheros.GestorFicheros;
import ad.ra1.modelo.Jugador; // Representa los datos de cada jugador en memoria.
import ad.ra1.servicio.GoleaException; // Expone el mensaje público de la opción 6.
import ad.ra1.servicio.ServicioGolea; // Traduce los fallos y los registra en un fichero.
import ad.ra1.xml.ConversorXml; // Transforma XML con XSLT y exporta los jugadores a JSON.
import ad.ra1.xml.EscritorJugadoresXml; // Genera y modifica el XML de jugadores.
import ad.ra1.xml.EscritorJugadoresXml.IdDuplicadoException; // Identifica el rechazo esperado en la opción 4.
import ad.ra1.xml.LectorJugadoresXml; // Lee y consulta el XML de jugadores de Golea.

import java.io.IOException;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList; // Permite reunir los jugadores esperados tras los cambios.
import java.util.Arrays; // Compara los bytes del XML antes y después de un rechazo.
import java.util.List;
import java.util.Scanner;

/**
 * Menú de la práctica Golea. Cada opción indica el criterio del RA1 que ilustra.
 */
public class Main {

    private static final Path DATOS = Path.of("datos");
    private static final Path SALIDA = Path.of("salida");

    private static final GestorFicheros gestor = new GestorFicheros();
    private static final AccesoJugadores acceso = new AccesoJugadores();

    /** Crea la clase de entrada del menú de Golea. */
    public Main() {
    }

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
                System.out.println("4. Golea: escribir y modificar XML         (criterio d)");
                System.out.println("5. Golea: convertir XML a HTML, CSV y JSON (criterio e)");
                System.out.println("6. Golea: gestión de excepciones           (criterio f)");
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
                } catch (GoleaException e) {
                    System.out.println("[ERROR] " + e.getMessage());
                } catch (Exception e) {
                    informarFalloDelMenu(e);
                }
            }
            System.out.println("Fin.");
        }
    }

    private static void informarFalloDelMenu(Exception causa) {
        try {
            Path rutaLog = gestor.resolverSeguro(SALIDA, "golea/actividad1f/golea.log");
            try (ServicioGolea golea = new ServicioGolea(rutaLog)) {
                System.out.println("[ERROR] " + golea.falloDeOperacion(causa).getMessage());
            }
        } catch (GoleaException | IllegalArgumentException falloRegistro) {
            System.out.println("[ERROR] No se pudo completar la operación ni guardar el detalle técnico.");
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
            System.out.println("Ruta rechazada: la ruta «../../secreto.txt» se sale del directorio permitido.");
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
        Path origen = DATOS.resolve("jugadores.xml");
        Path conDom = gestor.resolverSeguro(SALIDA, "golea/actividad1d/jugadores-dom.xml");
        Path conStax = gestor.resolverSeguro(SALIDA, "golea/actividad1d/jugadores-stax.xml");
        Path copia = gestor.resolverSeguro(SALIDA, "golea/actividad1d/jugadores-antes.xml");
        LectorJugadoresXml lector = new LectorJugadoresXml();
        EscritorJugadoresXml escritor = new EscritorJugadoresXml();
        List<Jugador> originales = lector.leerConDom(origen);

        System.out.println("-- Generar XML de jugadores --");
        escritor.escribirConDom(conDom, originales);
        escritor.escribirConStax(conStax, originales);
        System.out.println("DOM: " + conDom);
        System.out.println("StAX: " + conStax);
        comprobarJugadores(originales, lector.leerConDom(conDom));
        comprobarJugadores(originales, lector.leerConStax(conStax));
        System.out.println("Los dos XML recuperan los " + originales.size() + " jugadores originales en el mismo orden.");
        copiarXmlInicial(conDom, copia);
        System.out.println("Copia inicial: " + copia);

        System.out.println("-- Modificar el XML de DOM --");
        Jugador nuevo = new Jugador(7, "Lía & Sol <La \"Zurda\">", "Centrocampista", 17, 24, 26.50);
        int idModificado = 4;
        int idEliminado = 2;
        List<Jugador> plantillaAmpliada = new ArrayList<>(originales);
        plantillaAmpliada.add(nuevo);
        int nuevoDorsal = dorsalLibre(plantillaAmpliada);
        escritor.anadirJugador(conDom, nuevo);
        if (!escritor.actualizarDorsal(conDom, idModificado, nuevoDorsal)
                || !escritor.eliminarJugador(conDom, idEliminado)) {
            throw new IOException("No se encontraron los jugadores que había que modificar y eliminar");
        }

        // La lista esperada se construye a partir del origen y se compara con otra lectura del disco.
        List<Jugador> esperados = new ArrayList<>();
        for (Jugador jugador : originales) {
            if (jugador.getId() == idModificado) {
                esperados.add(new Jugador(jugador.getId(), jugador.getNombre(), jugador.getPosicion(),
                        nuevoDorsal, jugador.getEdad(), jugador.getCuotaMensual()));
                System.out.println("ID " + idModificado + ": dorsal " + jugador.getDorsal() + " → " + nuevoDorsal);
            } else if (jugador.getId() != idEliminado) {
                esperados.add(jugador);
            }
        }
        esperados.add(nuevo);
        List<Jugador> finales = lector.leerConDom(conDom);
        comprobarJugadores(esperados, finales);
        comprobarJugadores(originales, lector.leerConDom(copia));
        System.out.println("Eliminado el ID " + idEliminado + ".");
        System.out.println("Añadido el ID 7. Nombre recuperado: " + finales.getLast().getNombre());
        System.out.println("Las tres modificaciones están en el XML final. La copia inicial conserva sus datos.");

        comprobarRechazosXml(escritor, conDom, nuevo);
    }

    private static void copiarXmlInicial(Path origen, Path destino) throws IOException {
        Path temporal = gestor.crearTemporalJuntoA(destino);
        try {
            gestor.copiar(origen, temporal, true);
            gestor.reemplazar(temporal, destino);
        } finally {
            gestor.eliminar(temporal);
        }
    }

    private static void comprobarJugadores(List<Jugador> esperados, List<Jugador> leidos) throws IOException {
        if (esperados.size() != leidos.size()) {
            throw new IOException("No coincide el número de jugadores del XML");
        }
        for (int i = 0; i < esperados.size(); i++) {
            if (!mismosDatos(esperados.get(i), leidos.get(i))) {
                throw new IOException("No coinciden los datos del jugador con id " + esperados.get(i).getId());
            }
        }
    }

    private static void comprobarRechazosXml(EscritorJugadoresXml escritor, Path fichero, Jugador repetido)
            throws Exception {
        System.out.println("-- Comprobar operaciones rechazadas --");
        byte[] antes = Files.readAllBytes(fichero);
        try {
            escritor.anadirJugador(fichero, repetido);
            throw new IOException("Se aceptó un identificador repetido");
        } catch (IdDuplicadoException e) {
            System.out.println("Alta rechazada: Ya existe un jugador con id " + repetido.getId());
        }

        int idInexistente = 999;
        if (escritor.actualizarDorsal(fichero, idInexistente, 30)) {
            throw new IOException("Se modificó un identificador que no existe");
        }
        System.out.println("Cambio de dorsal rechazado: no existe el ID " + idInexistente + ".");
        if (escritor.eliminarJugador(fichero, idInexistente)) {
            throw new IOException("Se eliminó un identificador que no existe");
        }
        System.out.println("Baja rechazada: no existe el ID " + idInexistente + ".");
        if (!Arrays.equals(antes, Files.readAllBytes(fichero))) {
            throw new IOException("El XML cambió tras una operación rechazada");
        }
        System.out.println("El XML final conserva exactamente su contenido tras los rechazos.");
    }

    // ------------------------------------------------------------------ e
    private static void demoConversion() throws Exception {
        Path origen = DATOS.resolve("jugadores.xml");
        Path html = gestor.resolverSeguro(SALIDA, "golea/actividad1e/jugadores.html");
        Path csv = gestor.resolverSeguro(SALIDA, "golea/actividad1e/jugadores.csv");
        Path json = gestor.resolverSeguro(SALIDA, "golea/actividad1e/jugadores.json");
        ConversorXml conversor = new ConversorXml();

        System.out.println("-- Convertir " + origen + " --");
        conversor.transformar(origen, Path.of("xslt", "jugadores-html.xsl"), html);
        System.out.println("HTML generado: " + html);
        conversor.transformar(origen, Path.of("xslt", "jugadores-csv.xsl"), csv);
        System.out.println("CSV generado: " + csv);
        conversor.jugadoresAJson(origen, json);
        System.out.println("JSON generado: " + json);
    }

    // ------------------------------------------------------------------ f
    private static void demoExcepciones() throws GoleaException {
        Path errores = DATOS.resolve("errores-golea");
        Path rutaLog;
        try {
            rutaLog = gestor.resolverSeguro(SALIDA, "golea/actividad1f/golea.log");
        } catch (IllegalArgumentException e) {
            throw new GoleaException("No se pudo preparar una ubicación segura para el registro técnico.", e);
        }

        // Al terminar, try-with-resources cierra el servicio y el fichero del registro.
        try (ServicioGolea golea = new ServicioGolea(rutaLog)) {
            Path pruebas;
            try {
                pruebas = Files.createTempDirectory(rutaLog.getParent(), "casos-");
            } catch (IOException e) {
                System.out.println(golea.falloDePreparacion(e).getMessage());
                return;
            }
            String[] casos = {"Fichero inexistente", "Fichero ya existente", "XML mal formado",
                    "XML con DOCTYPE", "Número con formato incorrecto", "Datos no válidos", "ID duplicado"};
            for (int i = 0; i < casos.length; i++) {
                System.out.println("\n-- " + casos[i] + " --");
                try {
                    switch (i) {
                        case 0:
                            golea.cargarDom(pruebas.resolve("jugadores-ausentes.xml"));
                            break;
                        case 1:
                            Path existente = pruebas.resolve("ya-existe.txt");
                            golea.crearFichero(existente);
                            golea.crearFichero(existente);
                            break;
                        case 2:
                            golea.cargarDom(errores.resolve("jugadores-malformado.xml"));
                            break;
                        case 3:
                            golea.cargarStax(errores.resolve("jugadores-doctype.xml"));
                            break;
                        case 4:
                            golea.cargarDom(errores.resolve("jugadores-numero-incorrecto.xml"));
                            break;
                        case 5:
                            golea.cargarDom(errores.resolve("jugadores-datos-invalidos.xml"));
                            break;
                        case 6:
                            probarIdDuplicado(golea, pruebas);
                            break;
                    }
                    System.out.println("La operación terminó sin el rechazo previsto.");
                } catch (GoleaException e) {
                    System.out.println(e.getMessage());
                } catch (IOException e) {
                    System.out.println(golea.falloDePreparacion(e).getMessage());
                }
            }
            System.out.println("\nAcceso denegado: traducción disponible, sin cambiar permisos en la demostración.");
            System.out.println("Registro técnico: salida/golea/actividad1f/golea.log");
            System.out.println("Todos los casos han terminado. Vuelta al menú.");
        }
    }

    private static void probarIdDuplicado(ServicioGolea golea, Path pruebas) throws IOException, GoleaException {
        Path original = DATOS.resolve("jugadores.xml");
        Path copia = pruebas.resolve("jugadores-copia.xml");
        byte[] datosIniciales = Files.readAllBytes(original);
        gestor.copiar(original, copia, false);
        Jugador repetido = golea.cargarDom(copia).getFirst();
        try {
            golea.anadirJugador(copia, repetido);
        } catch (GoleaException e) {
            if (!Arrays.equals(datosIniciales, Files.readAllBytes(copia))
                    || !Arrays.equals(datosIniciales, Files.readAllBytes(original))) {
                throw new IOException("El rechazo alteró la copia o el XML original", e);
            }
            System.out.println("El XML original y la copia conservan su contenido.");
            throw e;
        }
    }
}
