package ad.ra1.golea;

import ad.ra1.modelo.Jugador;
import ad.ra1.xml.EscritorJugadoresXml;
import ad.ra1.xml.EscritorJugadoresXml.IdDuplicadoException;
import ad.ra1.xml.LectorJugadoresXml;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GoleaEscrituraXmlTest {

    @TempDir
    Path carpeta;

    private final EscritorJugadoresXml escritor = new EscritorJugadoresXml();
    private final LectorJugadoresXml lector = new LectorJugadoresXml();

    @Test
    void losDosEscritoresConservanCaracteresEspeciales() throws Exception {
        Jugador jugador = new Jugador(7, "Lía & Sol <La \"Zurda\">", "Defensa", 17, 24, 26.50);
        Path dom = carpeta.resolve("dom.xml");
        Path stax = carpeta.resolve("stax.xml");
        escritor.escribirConDom(dom, List.of(jugador));
        escritor.escribirConStax(stax, List.of(jugador));
        for (Path ruta : List.of(dom, stax)) {
            String texto = Files.readString(ruta);
            assertTrue(texto.contains("&amp;"));
            assertTrue(texto.contains("&lt;"));
            DatosPrueba.comprobarCampos(jugador, lector.leerConDom(ruta).getFirst());
            DatosPrueba.comprobarCampos(jugador, lector.leerConStax(ruta).getFirst());
        }
    }

    @Test
    void anadeUnJugadorAlFinal() throws Exception {
        Path xml = DatosPrueba.xml(carpeta);
        Jugador nuevo = new Jugador(7, "Irene Sierra", "Defensa", 17, 22, 25.25);
        escritor.anadirJugador(xml, nuevo);
        List<Jugador> leidos = lector.leerConDom(xml);
        assertEquals(3, leidos.size());
        DatosPrueba.comprobarCampos(nuevo, leidos.getLast());
    }

    @Test
    void modificaElDorsalYConservaLosDemasDatos() throws Exception {
        Path xml = DatosPrueba.xml(carpeta);
        assertTrue(escritor.actualizarDorsal(xml, 2, 12));
        List<Jugador> leidos = lector.leerConDom(xml);
        DatosPrueba.comprobarCampos(DatosPrueba.jugadores().getFirst(), leidos.getFirst());
        DatosPrueba.comprobarCampos(new Jugador(2, "Álex Valle", "Portero", 12, 26, 24.50), leidos.get(1));
    }

    @Test
    void eliminaSoloElJugadorSeleccionado() throws Exception {
        Path xml = DatosPrueba.xml(carpeta);
        assertTrue(escritor.eliminarJugador(xml, 1));
        List<Jugador> leidos = lector.leerConDom(xml);
        assertEquals(1, leidos.size());
        DatosPrueba.comprobarCampos(DatosPrueba.jugadores().get(1), leidos.getFirst());
    }

    @Test
    void rechazaUnIdDuplicadoSinModificarElFichero() throws Exception {
        Path xml = DatosPrueba.xml(carpeta);
        byte[] original = Files.readAllBytes(xml);
        assertThrows(IdDuplicadoException.class, new AnadirDuplicado(xml));
        assertArrayEquals(original, Files.readAllBytes(xml));
    }

    @Test
    void dejaIntactoElXmlSiElIdNoExiste() throws Exception {
        Path xml = DatosPrueba.xml(carpeta);
        byte[] original = Files.readAllBytes(xml);
        assertFalse(escritor.actualizarDorsal(xml, 99, 12));
        assertArrayEquals(original, Files.readAllBytes(xml));
        assertFalse(escritor.eliminarJugador(xml, 99));
        assertArrayEquals(original, Files.readAllBytes(xml));
    }

    @Test
    void limpiaElTemporalStaxSiNoPuedeSustituirElDestino() throws IOException {
        Path destino = Files.createDirectory(carpeta.resolve("ocupado.xml"));
        Path contenido = Files.writeString(destino.resolve("dato.txt"), "intacto");
        assertThrows(IOException.class, new EscribirSobreDirectorio(destino));
        assertEquals("intacto", Files.readString(contenido));
        try (var temporales = Files.newDirectoryStream(carpeta, "tmp-*.part")) {
            assertFalse(temporales.iterator().hasNext());
        }
    }

    // Cada Executable conserva el destino de la operación que assertThrows debe comprobar.
    private final class AnadirDuplicado implements Executable {
        private final Path ruta;

        private AnadirDuplicado(Path ruta) {
            this.ruta = ruta;
        }

        @Override
        public void execute() throws Exception {
            escritor.anadirJugador(ruta, DatosPrueba.jugadores().getFirst());
        }
    }

    private final class EscribirSobreDirectorio implements Executable {
        private final Path ruta;

        private EscribirSobreDirectorio(Path ruta) {
            this.ruta = ruta;
        }

        @Override
        public void execute() throws Exception {
            escritor.escribirConStax(ruta, DatosPrueba.jugadores());
        }
    }
}
