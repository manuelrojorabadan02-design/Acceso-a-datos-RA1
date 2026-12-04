package ad.ra1.golea;

import ad.ra1.modelo.Jugador;
import ad.ra1.xml.LectorJugadoresXml;
import ad.ra1.xml.LectorJugadoresXml.DoctypeNoPermitidoException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;
import org.xml.sax.SAXParseException;

import javax.xml.stream.XMLStreamException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GoleaLecturaXmlTest {

    @TempDir
    Path carpeta;

    private final LectorJugadoresXml lector = new LectorJugadoresXml();

    @Test
    void domYStaxRecuperanLosMismosCamposIncluidoElAmpersand() throws Exception {
        Path xml = DatosPrueba.xml(carpeta);
        List<Jugador> dom = lector.leerConDom(xml);
        List<Jugador> stax = lector.leerConStax(xml);
        assertEquals(2, dom.size());
        assertEquals(2, stax.size());
        for (int i = 0; i < dom.size(); i++) {
            DatosPrueba.comprobarCampos(DatosPrueba.jugadores().get(i), dom.get(i));
            DatosPrueba.comprobarCampos(dom.get(i), stax.get(i));
        }
        assertEquals("Vega & Sol", stax.getFirst().getNombre());
    }

    @Test
    void xpathBuscaPorIdInclusoCuandoNoHayCoincidencia() throws Exception {
        Path xml = DatosPrueba.xml(carpeta);
        DatosPrueba.comprobarCampos(DatosPrueba.jugadores().get(1), lector.buscarPorId(xml, 2));
        assertNull(lector.buscarPorId(xml, 99));
    }

    @Test
    void xpathExcluyeLaEdadIgualAlMinimo() throws Exception {
        Path xml = DatosPrueba.xml(carpeta);
        List<Jugador> mayores = lector.filtrarPorEdadMinima(xml, 23);
        assertEquals(1, mayores.size());
        assertEquals(2, mayores.getFirst().getId());
    }

    @Test
    void losDosLectoresRechazanUnXmlMalFormado() throws Exception {
        Path xml = Files.writeString(carpeta.resolve("roto.xml"), "<jugadores><jugador></jugadores>");
        assertThrows(SAXParseException.class, new LeerDom(xml));
        assertThrows(XMLStreamException.class, new LeerStax(xml));
    }

    @Test
    void losDosLectoresRechazanUnDoctypeInocuo() throws Exception {
        Path xml = Files.writeString(carpeta.resolve("doctype.xml"), "<!DOCTYPE jugadores><jugadores/>");
        assertThrows(SAXParseException.class, new LeerDom(xml));
        assertThrows(DoctypeNoPermitidoException.class, new LeerStax(xml));
    }

    // Los Executable separan la preparación del XML de la llamada concreta que debe fallar.
    private final class LeerDom implements Executable {
        private final Path ruta;

        private LeerDom(Path ruta) {
            this.ruta = ruta;
        }

        @Override
        public void execute() throws Exception {
            lector.leerConDom(ruta);
        }
    }

    private final class LeerStax implements Executable {
        private final Path ruta;

        private LeerStax(Path ruta) {
            this.ruta = ruta;
        }

        @Override
        public void execute() throws Exception {
            lector.leerConStax(ruta);
        }
    }
}
