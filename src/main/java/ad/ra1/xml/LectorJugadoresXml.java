package ad.ra1.xml;

import ad.ra1.modelo.Jugador; // Representa en memoria un registro del XML.
import org.w3c.dom.Document; // Representa el árbol DOM completo.
import org.w3c.dom.Element; // Permite consultar una etiqueta, sus atributos y sus hijos.
import org.w3c.dom.Node; // Representa un nodo del árbol, como un elemento o un texto.
import org.w3c.dom.NodeList; // Permite recorrer nodos de DOM o de una consulta XPath.
import org.xml.sax.SAXException; // Comunica errores al analizar XML con DOM.

import javax.xml.namespace.QName; // Identifica por nombre una variable XPath.
import javax.xml.parsers.ParserConfigurationException; // Comunica problemas de configuración de DOM.
import javax.xml.stream.Location; // Indica la línea y la columna de un evento.
import javax.xml.stream.XMLStreamConstants; // Identifica cada tipo de evento de StAX.
import javax.xml.stream.XMLStreamException; // Comunica errores del lector StAX.
import javax.xml.stream.XMLStreamReader; // Avanza por los eventos del documento.
import javax.xml.xpath.XPath; // Evalúa una expresión sobre el árbol.
import javax.xml.xpath.XPathConstants; // Indica el tipo de resultado solicitado a XPath.
import javax.xml.xpath.XPathExpressionException; // Comunica errores al evaluar una consulta.
import javax.xml.xpath.XPathFactoryConfigurationException; // Comunica problemas de configuración de XPath.
import javax.xml.xpath.XPathVariableResolver; // Entrega el valor de una variable durante la consulta.
import java.io.IOException; // Comunica errores de entrada y salida.
import java.io.InputStream; // Lee los bytes del fichero en disco.
import java.nio.file.Files; // Abre el flujo de entrada.
import java.nio.file.Path; // Representa la ruta al XML.
import java.util.ArrayList; // Acumula los jugadores en orden.
import java.util.HashMap; // Guarda el texto de los campos del jugador actual en StAX.
import java.util.List; // Contiene los objetos que devuelve cada lectura.
import java.util.Map; // Asocia cada nombre de campo al texto leído.

/** Lectura y consultas del XML de jugadores de Golea. */
public final class LectorJugadoresXml {

    /** Prepara el lector XML de jugadores. */
    public LectorJugadoresXml() {
    }

    /** Identifica un DOCTYPE rechazado por StAX y conserva la posición del evento. */
    public static final class DoctypeNoPermitidoException extends XMLStreamException {

        private static final long serialVersionUID = 1L;

        private DoctypeNoPermitidoException(Location posicion) {
            super("DOCTYPE no permitido", posicion);
        }
    }

    /**
     * Carga el XML en un árbol DOM y devuelve los jugadores en orden de aparición.
     * @param fichero ruta del fichero
     * @return jugadores en el orden en que aparecen en el XML
     * @throws SAXException si el analizador rechaza el documento
     * @throws IOException si no se puede leer el fichero
     * @throws ParserConfigurationException si falla la configuración del analizador
     * @throws IllegalArgumentException si un identificador o un campo del jugador falta o tiene un formato no válido
     */
    public List<Jugador> leerConDom(Path fichero) throws IOException, SAXException, ParserConfigurationException {
        // XmlSeguro cierra el flujo. El árbol y los jugadores construidos están en memoria.
        Document documento = XmlSeguro.parsearDom(fichero);
        Element raiz = documento.getDocumentElement();
        if (!"jugadores".equals(raiz.getTagName())) {
            throw new SAXException("Se esperaba el elemento raíz <jugadores>");
        }
        List<Jugador> jugadores = new ArrayList<>();
        NodeList hijos = raiz.getChildNodes();
        for (int i = 0; i < hijos.getLength(); i++) {
            Node hijo = hijos.item(i);
            if (hijo instanceof Element jugador && "jugador".equals(jugador.getTagName())) {
                jugadores.add(aJugador(jugador));
            }
        }
        return jugadores;
    }

    /**
     * Lee el XML mediante eventos StAX sin construir un árbol y devuelve los jugadores en orden.
     * @param fichero ruta del fichero
     * @return jugadores en el orden en que aparecen en el XML
     * @throws XMLStreamException si el XML está mal formado o contiene un DOCTYPE
     * @throws IOException si no se puede abrir el fichero
     * @throws IllegalArgumentException si un identificador o un campo del jugador falta o tiene un formato no válido
     */
    public List<Jugador> leerConStax(Path fichero) throws IOException, XMLStreamException {
        List<Jugador> jugadores = new ArrayList<>();
        try (InputStream entrada = Files.newInputStream(fichero)) {
            XMLStreamReader lector = XmlSeguro.fabricaStax().createXMLStreamReader(entrada);
            try {
                leerRaiz(lector);
                // nextTag pide el siguiente inicio o cierre de etiqueta, saltando el espacio entre ellas.
                while (lector.nextTag() == XMLStreamConstants.START_ELEMENT) {
                    if (!"jugador".equals(lector.getLocalName())) {
                        throw new XMLStreamException("Se esperaba el elemento <jugador>", lector.getLocation());
                    }
                    jugadores.add(leerJugador(lector));
                }
                // Se consume el final del documento para detectar contenido mal formado tras la raíz.
                while (lector.hasNext()) {
                    lector.next();
                }
            } finally {
                // El lector no cierra el InputStream. El try-with-resources lo cierra al salir.
                lector.close();
            }
        }
        return jugadores;
    }

    private void leerRaiz(XMLStreamReader lector) throws XMLStreamException {
        while (lector.hasNext()) {
            int evento = lector.next();
            // Desactivar el procesamiento de DTD puede dejar visible el evento de la declaración.
            if (evento == XMLStreamConstants.DTD) {
                throw new DoctypeNoPermitidoException(lector.getLocation());
            }
            if (evento == XMLStreamConstants.START_ELEMENT && "jugadores".equals(lector.getLocalName())) {
                return;
            }
            if (evento == XMLStreamConstants.START_ELEMENT) {
                break;
            }
        }
        throw new XMLStreamException("Se esperaba el elemento raíz <jugadores>", lector.getLocation());
    }

    private Jugador leerJugador(XMLStreamReader lector) throws XMLStreamException {
        // El id está en la propia etiqueta. Los demás valores son texto dentro de elementos hijos.
        String id = lector.getAttributeValue(null, "id");
        Map<String, String> campos = new HashMap<>();
        while (lector.nextTag() == XMLStreamConstants.START_ELEMENT) {
            String nombreCampo = lector.getLocalName();
            // getElementText lee hasta el cierre del hijo y devuelve el texto, con &amp; ya interpretado.
            campos.put(nombreCampo, lector.getElementText());
        }
        return crearJugador(id, campos.get("nombre"), campos.get("posicion"), campos.get("dorsal"),
                campos.get("edad"), campos.get("cuotaMensual"));
    }

    /**
     * Busca por el atributo id y devuelve el primer jugador que coincide o {@code null} si no existe.
     * Las excepciones de entrada, análisis y XPath se propagan a quien llama.
     *
     * @param fichero ruta del fichero
     * @param id identificador buscado
     * @return primer jugador con ese ID o {@code null} si no existe
     * @throws IOException si falla el acceso al fichero
     * @throws SAXException si el documento XML no se puede analizar
     * @throws ParserConfigurationException si no se puede configurar DOM
     * @throws XPathExpressionException si la consulta no se puede evaluar
     * @throws XPathFactoryConfigurationException si no se puede configurar XPath
     * @throws IllegalArgumentException si un identificador o un campo del jugador falta o tiene un formato no válido
     */
    public Jugador buscarPorId(Path fichero, int id)
            throws IOException, SAXException, ParserConfigurationException, XPathExpressionException,
            XPathFactoryConfigurationException {
        Element nodo = (Element) consultar(fichero, "/jugadores/jugador[number(@id) = $id]",
                "id", id, XPathConstants.NODE);
        if (nodo == null) {
            return null;
        }
        return aJugador(nodo);
    }

    /**
     * Devuelve en orden los jugadores cuya edad es estrictamente mayor que la indicada.
     * Las excepciones de entrada, análisis y XPath se propagan a quien llama.
     *
     * @param fichero ruta del fichero
     * @param minimo edad que los jugadores deben superar
     * @return jugadores que cumplen la condición, en el orden del XML
     * @throws IOException si falla el acceso al fichero
     * @throws SAXException si el documento XML no se puede analizar
     * @throws ParserConfigurationException si no se puede configurar DOM
     * @throws XPathExpressionException si la consulta no se puede evaluar
     * @throws XPathFactoryConfigurationException si no se puede configurar XPath
     * @throws IllegalArgumentException si un identificador o un campo del jugador falta o tiene un formato no válido
     */
    public List<Jugador> filtrarPorEdadMinima(Path fichero, int minimo)
            throws IOException, SAXException, ParserConfigurationException, XPathExpressionException,
            XPathFactoryConfigurationException {
        NodeList nodos = (NodeList) consultar(fichero, "/jugadores/jugador[number(edad) > $minimo]",
                "minimo", minimo, XPathConstants.NODESET);
        List<Jugador> jugadores = new ArrayList<>();
        for (int i = 0; i < nodos.getLength(); i++) {
            jugadores.add(aJugador((Element) nodos.item(i)));
        }
        return jugadores;
    }

    private Object consultar(Path fichero, String expresion, String variable, int valor, QName tipo)
            throws IOException, SAXException, ParserConfigurationException, XPathExpressionException,
            XPathFactoryConfigurationException {
        Document documento = XmlSeguro.parsearDom(fichero);
        XPath xpath = XmlSeguro.fabricaXPath().newXPath();
        xpath.setXPathVariableResolver(new VariableNumerica(variable, valor));
        return xpath.evaluate(expresion, documento, tipo);
    }

    private Jugador aJugador(Element elemento) {
        return crearJugador(elemento.getAttribute("id"), LectorXml.texto(elemento, "nombre"),
                LectorXml.texto(elemento, "posicion"), LectorXml.texto(elemento, "dorsal"),
                LectorXml.texto(elemento, "edad"), LectorXml.texto(elemento, "cuotaMensual"));
    }

    private Jugador crearJugador(String id, String nombre, String posicion, String dorsal, String edad, String cuota) {
        // El XML entrega texto. Se convierte a los tipos del modelo y se informa si el formato no corresponde.
        try {
            return new Jugador(Integer.parseInt(textoObligatorio("id", id)), textoObligatorio("nombre", nombre),
                    textoObligatorio("posicion", posicion), Integer.parseInt(textoObligatorio("dorsal", dorsal)),
                    Integer.parseInt(textoObligatorio("edad", edad)),
                    Double.parseDouble(textoObligatorio("cuotaMensual", cuota)));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Valor numérico incorrecto en el jugador con id " + id, e);
        }
    }

    private String textoObligatorio(String campo, String texto) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("Falta el valor de " + campo + " en un jugador");
        }
        return texto.trim();
    }

    // XPath necesita este objeto para resolver $id o $minimo como número, sin insertar el valor en la expresión.
    private static final class VariableNumerica implements XPathVariableResolver {
        private final QName nombre;
        private final int valor;

        private VariableNumerica(String nombre, int valor) {
            this.nombre = new QName(nombre);
            this.valor = valor;
        }

        /**
         * Devuelve el número asociado a la variable solicitada, o null si es otra variable.
         *
         * @param solicitada nombre de la variable que pide XPath
         * @return valor numérico o {@code null} si el nombre es distinto
         */
        @Override
        public Object resolveVariable(QName solicitada) {
            if (nombre.equals(solicitada)) {
                return Double.valueOf(valor);
            }
            return null;
        }
    }
}
