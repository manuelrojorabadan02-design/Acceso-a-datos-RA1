package ad.ra1.xml;

import ad.ra1.ficheros.GestorFicheros; // Crea el temporal y sustituye el destino.
import ad.ra1.modelo.Jugador; // Proporciona los campos de los jugadores para JSON.
import ad.ra1.modelo.Producto; // Mantiene la exportación del inventario de referencia.
import org.w3c.dom.Document; // Representa el árbol XML que recibe la transformación.
import org.xml.sax.SAXException; // Comunica errores al analizar XML con DOM.

import javax.xml.parsers.ParserConfigurationException; // Comunica problemas al preparar DOM.
import javax.xml.stream.XMLStreamException; // Comunica errores en la lectura StAX.
import javax.xml.transform.Transformer; // Aplica las reglas XSLT.
import javax.xml.transform.TransformerException; // Comunica fallos de la transformación.
import javax.xml.transform.dom.DOMSource; // Entrega el árbol XML al transformador.
import javax.xml.transform.stream.StreamResult; // Envía el resultado al fichero temporal.
import javax.xml.transform.stream.StreamSource; // Entrega el flujo de la hoja XSLT.
import java.io.IOException; // Comunica errores de entrada y salida.
import java.io.InputStream; // Lee la hoja XSLT desde disco.
import java.io.OutputStream; // Escribe los bytes de la transformación.
import java.nio.charset.StandardCharsets; // Proporciona UTF-8 para el JSON.
import java.nio.file.Files; // Abre, escribe y limpia ficheros.
import java.nio.file.Path; // Representa las rutas de entrada y salida.
import java.util.List; // Conserva los datos en el orden de lectura.

/**
 * Conversión de un fichero XML a otros formatos (criterio e).
 * <ul>
 *   <li><b>XML a HTML</b> y <b>XML a CSV</b>: con XSLT, un lenguaje pensado para transformar XML.
 *       El JDK incluye un procesador de XSLT 1.0.</li>
 *   <li><b>XML a JSON</b>: leyendo los datos con StAX y escribiendo el JSON con Java.</li>
 * </ul>
 */
public class ConversorXml {

    private final GestorFicheros gestor = new GestorFicheros();

    /** Prepara las conversiones de XML a otros formatos. */
    public ConversorXml() {
    }

    /**
     * Aplica una hoja XSLT, un conjunto de reglas para transformar XML, y guarda el resultado en disco.
     * La hoja decide si la salida se serializa como HTML o como texto plano.
     *
     * @param xml     fichero XML de origen
     * @param hoja    hoja de estilo XSLT
     * @param destino fichero de salida
     * @throws IOException si falla el acceso al fichero
     * @throws SAXException si el documento XML no se puede analizar
     * @throws ParserConfigurationException si no se puede configurar DOM
     * @throws TransformerException si la transformación no puede completarse
     */
    public void transformar(Path xml, Path hoja, Path destino)
            throws IOException, SAXException, ParserConfigurationException, TransformerException {
        Document origen = XmlSeguro.parsearDom(xml); // el origen se lee con el analizador seguro
        Transformer transformador;
        // Se prepara la hoja desde disco y se cierra la entrada una vez creada la transformación.
        try (InputStream entradaHoja = Files.newInputStream(hoja)) {
            transformador = XmlSeguro.fabricaTransformer().newTransformer(
                    new StreamSource(entradaHoja, hoja.toUri().toString()));
        }

        Path temporal = gestor.crearTemporalJuntoA(destino);
        try {
            try (OutputStream salida = Files.newOutputStream(temporal)) {
                transformador.transform(new DOMSource(origen), new StreamResult(salida));
            }
            // Se sustituye el destino cuando la transformación ha terminado y su salida está cerrada.
            gestor.reemplazar(temporal, destino);
        } finally {
            Files.deleteIfExists(temporal);
        }
    }

    /**
     * Convierte el inventario XML a un fichero JSON.
     *
     * @param xml ruta del XML de origen
     * @param destino ruta del fichero de salida
     * @throws IOException si falla el acceso al fichero
     * @throws XMLStreamException si el lector o escritor StAX rechaza la operación
     */
    public void aJson(Path xml, Path destino) throws IOException, XMLStreamException {
        List<Producto> productos = new LectorXml().leerConStax(xml);
        guardarJson(destino, construirJson(productos));
    }

    /**
     * Lee los jugadores con StAX y guarda su JSON en UTF-8.
     * @param xml ruta del XML de origen
     * @param destino ruta del fichero de salida
     * @throws IOException si no se puede leer el origen o guardar el destino
     * @throws XMLStreamException si el analizador StAX rechaza el XML
     * @throws IllegalArgumentException si un jugador tiene una cuota no finita
     */
    public void jugadoresAJson(Path xml, Path destino) throws IOException, XMLStreamException {
        List<Jugador> jugadores = new LectorJugadoresXml().leerConStax(xml);
        guardarJson(destino, construirJsonJugadores(jugadores));
    }

    /**
     * Devuelve el JSON de Golea con sus seis campos por jugador y los valores numéricos sin comillas.
     * @param jugadores lista de jugadores en el orden de escritura
     * @return representación JSON de la plantilla
     * @throws IllegalArgumentException si una cuota no se puede representar como número JSON
     */
    public static String construirJsonJugadores(List<Jugador> jugadores) {
        // El JSON se prepara en memoria. Solo los campos de texto necesitan comillas y escapes.
        StringBuilder json = new StringBuilder("{\n  \"jugadores\": [\n");
        for (int i = 0; i < jugadores.size(); i++) {
            Jugador jugador = jugadores.get(i);
            if (!Double.isFinite(jugador.getCuotaMensual())) {
                throw new IllegalArgumentException("La cuota del jugador con id " + jugador.getId()
                        + " debe ser un número finito para exportarla a JSON");
            }
            if (i > 0) {
                json.append(",\n");
            }
            json.append("    {\"id\": ").append(jugador.getId())
                    .append(", \"nombre\": \"").append(escaparJson(jugador.getNombre())).append("\"")
                    .append(", \"posicion\": \"").append(escaparJson(jugador.getPosicion())).append("\"")
                    .append(", \"dorsal\": ").append(jugador.getDorsal())
                    .append(", \"edad\": ").append(jugador.getEdad())
                    .append(", \"cuotaMensual\": ").append(jugador.getCuotaMensual())
                    .append("}");
        }
        return json.append("\n  ]\n}\n").toString();
    }

    private void guardarJson(Path destino, String json) throws IOException {
        // El temporal queda junto al destino. Files.writeString cierra su salida antes de volver.
        Path temporal = gestor.crearTemporalJuntoA(destino);
        try {
            Files.writeString(temporal, json, StandardCharsets.UTF_8);
            gestor.reemplazar(temporal, destino);
        } finally {
            Files.deleteIfExists(temporal);
        }
    }

    /**
     * Construye el texto JSON de una lista de productos (un objeto por línea).
     *
     * @param productos lista de productos del inventario
     * @return representación JSON del inventario
     */
    public static String construirJson(List<Producto> productos) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n  \"productos\": [\n");
        for (int i = 0; i < productos.size(); i++) {
            Producto p = productos.get(i);
            sb.append("    {")
              .append("\"id\": ").append(p.id()).append(", ")
              .append("\"nombre\": \"").append(escaparJson(p.nombre())).append("\", ")
              .append("\"categoria\": \"").append(escaparJson(p.categoria())).append("\", ")
              .append("\"precio\": ").append(p.precio().toPlainString()).append(", ")
              .append("\"stock\": ").append(p.stock())
              .append("}");
            sb.append(i < productos.size() - 1 ? ",\n" : "\n");
        }
        sb.append("  ]\n}\n");
        return sb.toString();
    }

    /**
     * Escapa un texto para meterlo entre comillas en JSON (comillas, barra invertida y caracteres de control).
     *
     * @param texto contenido que se va a incluir en una cadena JSON
     * @return contenido escapado, sin las comillas que lo delimitan
     */
    public static String escaparJson(String texto) {
        StringBuilder sb = new StringBuilder(texto.length() + 8);
        for (char c : texto.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }
}
