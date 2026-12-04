package ad.ra1.xml;

import ad.ra1.ficheros.GestorFicheros; // Crea temporales y sustituye el fichero de destino.
import ad.ra1.modelo.Jugador; // Contiene los datos del jugador en memoria.
import org.w3c.dom.Document; // Representa el árbol DOM completo.
import org.w3c.dom.Element; // Permite crear etiquetas, atributos e hijos.
import org.w3c.dom.Node; // Representa una entrada del árbol, como una etiqueta o un texto.
import org.w3c.dom.NodeList; // Permite recorrer los hijos de la raíz.
import org.xml.sax.SAXException; // Comunica errores al analizar un XML existente.

import javax.xml.parsers.ParserConfigurationException; // Indica un fallo al preparar DOM.
import javax.xml.stream.XMLOutputFactory; // Crea el escritor StAX.
import javax.xml.stream.XMLStreamException; // Comunica fallos de escritura con StAX.
import javax.xml.stream.XMLStreamWriter; // Escribe etiquetas, atributos y texto en orden.
import javax.xml.transform.TransformerException; // Comunica errores al volcar el árbol DOM.
import java.io.IOException; // Comunica errores de entrada y salida.
import java.io.OutputStream; // Recibe los bytes que se escribirán en el temporal.
import java.nio.file.Files; // Abre la salida y limpia el temporal.
import java.nio.file.Path; // Representa las rutas en disco.
import java.util.HashSet; // Detecta identificadores repetidos en una lista inicial.
import java.util.List; // Contiene los jugadores que se van a escribir.
import java.util.Set; // Conserva los identificadores que ya se han visto.

/** Escritura y modificación del XML de jugadores de Golea. */
public final class EscritorJugadoresXml {

    /** Prepara el escritor XML de Golea. */
    public EscritorJugadoresXml() {
    }

    /** Identifica un ID repetido sin que el servicio tenga que interpretar el texto del error. */
    public static final class IdDuplicadoException extends IllegalArgumentException {

        private static final long serialVersionUID = 1L;

        private IdDuplicadoException(String mensaje) {
            super(mensaje);
        }
    }

    private final GestorFicheros gestor = new GestorFicheros();

    /**
     * Construye en memoria un árbol DOM con los jugadores y lo guarda en el destino.
     * @param destino ruta del fichero de salida
     * @param jugadores lista de jugadores en el orden de escritura
     * @throws IllegalArgumentException si la lista contiene algún identificador repetido
     * @throws IOException si falla el acceso al fichero
     * @throws ParserConfigurationException si no se puede preparar DOM
     * @throws TransformerException si no se puede escribir el árbol
     */
    public void escribirConDom(Path destino, List<Jugador> jugadores)
            throws IOException, ParserConfigurationException, TransformerException {
        comprobarIds(jugadores);
        Document documento = XmlSeguro.fabricaDom().newDocumentBuilder().newDocument();
        Element raiz = documento.createElement("jugadores");
        documento.appendChild(raiz);
        for (Jugador jugador : jugadores) {
            raiz.appendChild(crearElemento(documento, jugador));
        }
        EscritorXml.guardar(documento, destino, gestor);
    }

    /**
     * Escribe los jugadores mediante StAX en el orden de la lista, sin crear un árbol DOM.
     * @param destino ruta del fichero de salida
     * @param jugadores lista de jugadores en el orden de escritura
     * @throws IllegalArgumentException si la lista contiene algún identificador repetido
     * @throws IOException si falla el acceso al fichero
     * @throws XMLStreamException si falla la escritura del XML
     */
    public void escribirConStax(Path destino, List<Jugador> jugadores) throws IOException, XMLStreamException {
        comprobarIds(jugadores);
        Path temporal = gestor.crearTemporalJuntoA(destino);
        try {
            // El escritor emite cada parte directamente al temporal. La lista sigue en RAM.
            try (OutputStream salida = Files.newOutputStream(temporal)) {
                XMLStreamWriter escritor = XMLOutputFactory.newFactory().createXMLStreamWriter(salida, "UTF-8");
                try {
                    escritor.writeStartDocument("UTF-8", "1.0");
                    escritor.writeCharacters("\n");
                    escritor.writeStartElement("jugadores");
                    for (Jugador jugador : jugadores) {
                        escribirJugador(escritor, jugador);
                    }
                    escritor.writeCharacters("\n");
                    escritor.writeEndElement();
                    escritor.writeEndDocument();
                    escritor.flush();
                } finally {
                    // Cerrar el escritor no cierra el flujo. Lo cierra el try-with-resources.
                    escritor.close();
                }
            }
            // Se intenta una sustitución atómica una vez cerrada la salida.
            gestor.reemplazar(temporal, destino);
        } finally {
            // Si la escritura o la sustitución falla, se borra el temporal.
            Files.deleteIfExists(temporal);
        }
    }

    /**
     * Añade un jugador al final del XML existente y guarda el árbol actualizado.
     * @param fichero ruta del fichero
     * @param jugador jugador que se quiere añadir
     * @throws IllegalArgumentException si el ID ya existe. En ese caso el fichero queda intacto.
     * Las excepciones de lectura, configuración y escritura se propagan a quien llama.
     * @throws IOException si falla el acceso al fichero
     * @throws SAXException si el documento XML no se puede analizar
     * @throws ParserConfigurationException si no se puede configurar DOM
     * @throws TransformerException si la transformación no puede completarse
     */
    public void anadirJugador(Path fichero, Jugador jugador)
            throws IOException, SAXException, ParserConfigurationException, TransformerException {
        Document documento = leerDocumento(fichero);
        if (buscar(documento, jugador.getId()) != null) {
            throw new IdDuplicadoException("Ya existe un jugador con id " + jugador.getId());
        }
        documento.getDocumentElement().appendChild(crearElemento(documento, jugador));
        EscritorXml.guardar(documento, fichero, gestor);
    }

    /**
     * Actualiza el dorsal del jugador identificado por su atributo id.
     * @param fichero ruta del fichero
     * @param id identificador del jugador
     * @param nuevoDorsal número de camiseta que se va a guardar
     * @return true si se guardó el cambio, o false si el ID no existe
     * @throws IllegalArgumentException si el nuevo dorsal está fuera del intervalo de 1 a 99
     * Las excepciones de lectura, configuración y escritura se propagan a quien llama.
     * @throws IOException si falla el acceso al fichero
     * @throws SAXException si el documento XML no se puede analizar
     * @throws ParserConfigurationException si no se puede configurar DOM
     * @throws TransformerException si la transformación no puede completarse
     * @throws IdDuplicadoException si el XML contiene varios jugadores con ese ID
     */
    public boolean actualizarDorsal(Path fichero, int id, int nuevoDorsal)
            throws IOException, SAXException, ParserConfigurationException, TransformerException {
        if (nuevoDorsal < 1 || nuevoDorsal > 99) {
            throw new IllegalArgumentException("El dorsal debe estar entre 1 y 99");
        }
        Document documento = leerDocumento(fichero);
        Element jugador = buscar(documento, id);
        if (jugador == null) {
            return false;
        }
        Node dorsal = jugador.getElementsByTagName("dorsal").item(0);
        if (dorsal == null) {
            throw new SAXException("Falta el elemento <dorsal> en el jugador con id " + id);
        }
        dorsal.setTextContent(Integer.toString(nuevoDorsal));
        EscritorXml.guardar(documento, fichero, gestor);
        return true;
    }

    /**
     * Elimina el elemento jugador identificado por su atributo id.
     * @param fichero ruta del fichero
     * @param id identificador del jugador que se quiere eliminar
     * @return true si se guardó el cambio, o false si el ID no existe
     * Las excepciones de lectura, configuración y escritura se propagan a quien llama.
     * @throws IOException si falla el acceso al fichero
     * @throws SAXException si el documento XML no se puede analizar
     * @throws ParserConfigurationException si no se puede configurar DOM
     * @throws TransformerException si la transformación no puede completarse
     * @throws IdDuplicadoException si el XML contiene varios jugadores con ese ID
     */
    public boolean eliminarJugador(Path fichero, int id)
            throws IOException, SAXException, ParserConfigurationException, TransformerException {
        Document documento = leerDocumento(fichero);
        Element jugador = buscar(documento, id);
        if (jugador == null) {
            return false;
        }
        documento.getDocumentElement().removeChild(jugador);
        EscritorXml.guardar(documento, fichero, gestor);
        return true;
    }

    private Document leerDocumento(Path fichero) throws IOException, SAXException, ParserConfigurationException {
        Document documento = XmlSeguro.parsearDom(fichero);
        if (!"jugadores".equals(documento.getDocumentElement().getTagName())) {
            throw new SAXException("Se esperaba el elemento raíz <jugadores>");
        }
        return documento;
    }

    private Element buscar(Document documento, int id) throws SAXException {
        // Se recorren los hijos directos. El id es un atributo de <jugador>, no un elemento.
        Element encontrado = null;
        NodeList hijos = documento.getDocumentElement().getChildNodes();
        for (int i = 0; i < hijos.getLength(); i++) {
            if (hijos.item(i) instanceof Element jugador && "jugador".equals(jugador.getTagName())) {
                int idEncontrado;
                try {
                    idEncontrado = Integer.parseInt(jugador.getAttribute("id").trim());
                } catch (NumberFormatException e) {
                    throw new SAXException("El jugador tiene un id no válido", e);
                }
                if (idEncontrado == id) {
                    if (encontrado != null) {
                        throw new IdDuplicadoException("El XML ya contiene varios jugadores con id " + id);
                    }
                    encontrado = jugador;
                }
            }
        }
        return encontrado;
    }

    private void comprobarIds(List<Jugador> jugadores) {
        Set<Integer> ids = new HashSet<>();
        for (Jugador jugador : jugadores) {
            if (!ids.add(jugador.getId())) {
                throw new IdDuplicadoException("Ya existe un jugador con id " + jugador.getId());
            }
        }
    }

    private Element crearElemento(Document documento, Jugador jugador) {
        Element elemento = documento.createElement("jugador");
        elemento.setAttribute("id", Integer.toString(jugador.getId()));
        // El árbol contiene texto normal en RAM. El transformador lo escapa al guardarlo.
        elemento.appendChild(EscritorXml.campo(documento, "nombre", jugador.getNombre()));
        elemento.appendChild(EscritorXml.campo(documento, "posicion", jugador.getPosicion()));
        elemento.appendChild(EscritorXml.campo(documento, "dorsal", Integer.toString(jugador.getDorsal())));
        elemento.appendChild(EscritorXml.campo(documento, "edad", Integer.toString(jugador.getEdad())));
        elemento.appendChild(EscritorXml.campo(documento, "cuotaMensual", Double.toString(jugador.getCuotaMensual())));
        return elemento;
    }

    private void escribirJugador(XMLStreamWriter escritor, Jugador jugador) throws XMLStreamException {
        escritor.writeCharacters("\n    ");
        escritor.writeStartElement("jugador");
        escritor.writeAttribute("id", Integer.toString(jugador.getId()));
        // campo usa writeCharacters, que escapa & y < cuando forman parte del texto.
        EscritorXml.campo(escritor, "nombre", jugador.getNombre());
        EscritorXml.campo(escritor, "posicion", jugador.getPosicion());
        EscritorXml.campo(escritor, "dorsal", Integer.toString(jugador.getDorsal()));
        EscritorXml.campo(escritor, "edad", Integer.toString(jugador.getEdad()));
        EscritorXml.campo(escritor, "cuotaMensual", Double.toString(jugador.getCuotaMensual()));
        escritor.writeCharacters("\n    ");
        escritor.writeEndElement();
    }
}
