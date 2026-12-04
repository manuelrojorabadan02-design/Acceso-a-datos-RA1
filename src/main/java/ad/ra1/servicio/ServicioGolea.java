package ad.ra1.servicio;

import ad.ra1.ficheros.GestorFicheros; // Crea ficheros sin sobrescribir los existentes.
import ad.ra1.modelo.Jugador; // Representa los datos de la plantilla.
import ad.ra1.xml.EscritorJugadoresXml; // Guarda las altas de jugadores.
import ad.ra1.xml.EscritorJugadoresXml.IdDuplicadoException; // Distingue un ID repetido de otros datos no válidos.
import ad.ra1.xml.LectorJugadoresXml; // Lee los jugadores con DOM o StAX.
import ad.ra1.xml.LectorJugadoresXml.DoctypeNoPermitidoException; // Identifica el rechazo explícito en StAX.
import org.xml.sax.SAXException; // Comunica errores al analizar XML con DOM.
import org.xml.sax.SAXParseException; // Añade línea y columna a un error de análisis.

import javax.xml.parsers.ParserConfigurationException; // Comunica fallos de configuración de DOM.
import javax.xml.stream.Location; // Proporciona la posición de un evento StAX.
import javax.xml.stream.XMLStreamException; // Comunica fallos al avanzar por el XML.
import javax.xml.transform.TransformerException; // Comunica fallos al guardar el árbol DOM.
import java.io.IOException; // Representa fallos generales de entrada y salida.
import java.nio.charset.StandardCharsets; // Permite registrar texto en UTF-8.
import java.nio.file.AccessDeniedException; // Señala falta de acceso al fichero.
import java.nio.file.FileAlreadyExistsException; // Señala que el destino ya existe.
import java.nio.file.NoSuchFileException; // Señala que el fichero no existe.
import java.nio.file.Path; // Representa el fichero de trabajo o del registro.
import java.util.List; // Contiene los jugadores recuperados.
import java.util.logging.FileHandler; // Envía el registro técnico a un fichero.
import java.util.logging.Level; // Clasifica la importancia de los sucesos.
import java.util.logging.Logger; // Recibe los mensajes y las causas técnicas.
import java.util.logging.SimpleFormatter; // Escribe las entradas y las trazas en texto legible.

/** Coordina las operaciones y traduce sus fallos a mensajes públicos de Golea. */
public final class ServicioGolea implements AutoCloseable {

    private enum Operacion { LEER_DOM, LEER_STAX, CREAR_FICHERO, ANADIR_JUGADOR }

    private final GestorFicheros gestor = new GestorFicheros();
    private final LectorJugadoresXml lector = new LectorJugadoresXml();
    private final EscritorJugadoresXml escritor = new EscritorJugadoresXml();
    private final Logger log = Logger.getAnonymousLogger();
    private final FileHandler destinoLog;

    /**
     * Abre un registro técnico UTF-8 en el fichero indicado, en modo de añadir.
     * @param rutaLog ruta del fichero de registro técnico
     * @throws GoleaException si no se puede preparar el registro
     */
    public ServicioGolea(Path rutaLog) throws GoleaException {
        log.setUseParentHandlers(false); // El registro no se propaga al gestor de consola del programa.
        log.setLevel(Level.WARNING);
        FileHandler manejador = null;
        try {
            gestor.crearDirectorio(rutaLog.toAbsolutePath().getParent());
            // FileHandler reserva % para sus patrones. %% representa un porcentaje literal.
            manejador = new FileHandler(rutaLog.toString().replace("%", "%%"), true);
            manejador.setEncoding(StandardCharsets.UTF_8.name());
            manejador.setFormatter(new SimpleFormatter());
            log.addHandler(manejador);
            destinoLog = manejador;
        } catch (IOException | SecurityException e) {
            if (manejador != null) {
                manejador.close();
            }
            throw new GoleaException("No se pudo abrir el registro técnico de Golea.", e);
        }
    }

    /**
     * Carga la plantilla con DOM y traduce los errores a {@link GoleaException}.
     *
     * @param fichero ruta del fichero
     * @return jugadores en el orden del XML
     * @throws GoleaException si falla la operación y el servicio traduce el error
     */
    public List<Jugador> cargarDom(Path fichero) throws GoleaException {
        return ejecutar(Operacion.LEER_DOM, fichero, null);
    }

    /**
     * Carga la plantilla con StAX y traduce los errores a {@link GoleaException}.
     *
     * @param fichero ruta del fichero
     * @return jugadores en el orden del XML
     * @throws GoleaException si falla la operación y el servicio traduce el error
     */
    public List<Jugador> cargarStax(Path fichero) throws GoleaException {
        return ejecutar(Operacion.LEER_STAX, fichero, null);
    }

    /**
     * Crea un fichero vacío. Si ya existe, informa sin cambiarlo.
     *
     * @param fichero ruta del fichero vacío que se va a crear
     * @throws GoleaException si falla la operación y el servicio traduce el error
     */
    public void crearFichero(Path fichero) throws GoleaException {
        ejecutar(Operacion.CREAR_FICHERO, fichero, null);
    }

    /**
     * Añade un jugador. Si el ID ya existe, informa sin cambiar el XML.
     *
     * @param fichero ruta del fichero
     * @param jugador jugador que se quiere añadir
     * @throws GoleaException si falla la operación y el servicio traduce el error
     */
    public void anadirJugador(Path fichero, Jugador jugador) throws GoleaException {
        ejecutar(Operacion.ANADIR_JUGADOR, fichero, jugador);
    }

    /**
     * Traduce y registra un fallo de E/S al preparar los ficheros de demostración.
     *
     * @param causa fallo de entrada o salida durante la preparación
     * @return excepción pública que conserva la causa
     */
    public GoleaException falloDePreparacion(IOException causa) {
        return error("No se pudieron preparar o comprobar los ficheros de la demostración.", causa);
    }

    /**
     * Registra un fallo técnico que llegó al menú sin traducir y prepara un mensaje general.
     *
     * @param causa excepción original que se guarda en el registro técnico
     * @return excepción pública que conserva la causa
     */
    public GoleaException falloDeOperacion(Exception causa) {
        return error("No se pudo completar la operación. El detalle está en el registro técnico.", causa);
    }

    private List<Jugador> ejecutar(Operacion operacion, Path fichero, Jugador jugador) throws GoleaException {
        // try delimita la operación. catch selecciona el tratamiento y throw entrega el mensaje traducido.
        try {
            switch (operacion) {
                case LEER_DOM:
                    return lector.leerConDom(fichero);
                case LEER_STAX:
                    return lector.leerConStax(fichero);
                case CREAR_FICHERO:
                    gestor.crearFichero(fichero);
                    break;
                case ANADIR_JUGADOR:
                    escritor.anadirJugador(fichero, jugador);
                    break;
            }
            return List.of();

        // Las subclases van antes. Si IOException estuviera primero, capturaría también sus subclases.
        } catch (NoSuchFileException e) {
            throw error("No existe el fichero solicitado.", e);
        } catch (AccessDeniedException e) {
            throw error("No hay permiso para acceder al fichero.", e);
        } catch (FileAlreadyExistsException e) {
            throw error("El fichero ya existe y se ha conservado.", e);
        } catch (IOException e) {
            throw error(mensajeDeCausa(e, "No se pudo leer o escribir el fichero."), e);

        } catch (SAXParseException e) {
            // El analizador DOM del JDK identifica la regla en el mensaje técnico. Ese texto queda en el registro.
            String detalle = e.getMessage();
            if (detalle != null && detalle.contains("disallow-doctype-decl")) {
                throw error("El XML contiene un DOCTYPE no permitido.", e);
            }
            throw error(mensajeXml(e.getLineNumber(), e.getColumnNumber()), e);
        } catch (SAXException e) {
            throw error(mensajeDeCausa(e, "El XML no tiene la estructura esperada."), e);
        } catch (DoctypeNoPermitidoException e) {
            throw error("El XML contiene un DOCTYPE no permitido.", e);
        } catch (XMLStreamException e) {
            Location posicion = e.getLocation();
            String mensaje = "No se pudo leer el XML.";
            if (posicion != null) {
                mensaje = mensajeXml(posicion.getLineNumber(), posicion.getColumnNumber());
            }
            throw error(mensajeDeCausa(e, mensaje), e);
        } catch (ParserConfigurationException | TransformerException e) {
            throw error("No se pudo procesar el XML.", e);

        // Una excepción no comprobada puede aparecer sin que el método declare throws.
        } catch (NumberFormatException e) {
            throw error("Hay un número con formato incorrecto.", e);
        } catch (IdDuplicadoException e) {
            throw error("Ya existe un jugador con ese ID.", e);
        } catch (IllegalArgumentException e) {
            throw error(mensajeDeCausa(e, "Los datos del jugador no son válidos."), e);
        }
    }

    private String mensajeDeCausa(Exception error, String mensajePorDefecto) {
        // El lector puede envolver NumberFormatException. Se clasifica por el tipo sin perder el error exterior.
        for (Throwable causa = error.getCause(); causa != null; causa = causa.getCause()) {
            if (causa instanceof NumberFormatException) {
                return "Hay un número con formato incorrecto.";
            }
            if (causa instanceof AccessDeniedException) {
                return "No hay permiso para acceder al fichero.";
            }
        }
        return mensajePorDefecto;
    }

    private String mensajeXml(int linea, int columna) {
        if (linea > 0 && columna > 0) {
            return "El XML no está bien formado (línea " + linea + ", columna " + columna + ").";
        }
        if (linea > 0) {
            return "El XML no está bien formado (línea " + linea + ").";
        }
        if (columna > 0) {
            return "El XML no está bien formado (columna " + columna + ").";
        }
        return "El XML no está bien formado.";
    }

    private GoleaException error(String mensajePublico, Exception causa) {
        // WARNING identifica un fallo gestionado. El Logger escribe la traza solo en el registro técnico.
        GoleaException error = new GoleaException(mensajePublico, causa);
        log.log(Level.WARNING, mensajePublico, error.getCause());
        return error;
    }

    /**
     * Cierra el registro técnico. try-with-resources garantiza el cierre al salir
     * del bloque, igual que un finally que se ejecuta aunque haya una excepción.
     */
    @Override
    public void close() {
        log.removeHandler(destinoLog);
        destinoLog.close();
    }
}
