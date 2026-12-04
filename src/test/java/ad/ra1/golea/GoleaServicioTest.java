package ad.ra1.golea;

import ad.ra1.modelo.Jugador;
import ad.ra1.servicio.GoleaException;
import ad.ra1.servicio.ServicioGolea;
import ad.ra1.xml.EscritorJugadoresXml.IdDuplicadoException;
import ad.ra1.xml.LectorJugadoresXml.DoctypeNoPermitidoException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

import org.xml.sax.SAXParseException;

import javax.xml.stream.XMLStreamException;

import static org.junit.jupiter.api.Assertions.*;

class GoleaServicioTest {

    @TempDir
    Path carpeta;

    @Test
    void laExcepcionPropiaConservaLaCausaOriginal() {
        IOException causa = new IOException("Detalle técnico");
        GoleaException fallo = new GoleaException("Mensaje público", causa);
        assertEquals("Mensaje público", fallo.getMessage());
        assertSame(causa, fallo.getCause());
        assertNull(new GoleaException("Sin causa técnica").getCause());
    }

    @Test
    void separaElMensajePublicoDeLaRutaQueSeRegistra() throws Exception {
        Path log = carpeta.resolve("golea.log");
        Path ausente = carpeta.resolve("ausente.xml").toAbsolutePath();
        try (ServicioGolea servicio = new ServicioGolea(log)) {
            GoleaException fallo = assertThrows(GoleaException.class, new CargarXml(servicio, ausente, false));
            assertEquals("No existe el fichero solicitado.", fallo.getMessage());
            assertFalse(fallo.getMessage().contains(ausente.toString()));
            assertInstanceOf(NoSuchFileException.class, fallo.getCause());
        }
        String tecnico = Files.readString(log);
        assertTrue(tecnico.contains("NoSuchFileException"));
        assertTrue(tecnico.contains(ausente.toString()));
    }

    @Test
    void conservaLaCausaNumericaEnvueltaPorElLector() throws Exception {
        Path xml = DatosPrueba.xml(carpeta);
        Files.writeString(xml, Files.readString(xml).replace("<edad>23</edad>", "<edad>joven</edad>"));
        try (ServicioGolea servicio = new ServicioGolea(carpeta.resolve("golea.log"))) {
            GoleaException fallo = assertThrows(GoleaException.class, new CargarXml(servicio, xml, false));
            assertEquals("Hay un número con formato incorrecto.", fallo.getMessage());
            assertInstanceOf(IllegalArgumentException.class, fallo.getCause());
            assertInstanceOf(NumberFormatException.class, fallo.getCause().getCause());
        }
    }

    @Test
    void traduceElDoctypeRechazadoPorStax() throws Exception {
        Path xml = Files.writeString(carpeta.resolve("doctype.xml"), "<!DOCTYPE jugadores><jugadores/>");
        try (ServicioGolea servicio = new ServicioGolea(carpeta.resolve("golea.log"))) {
            GoleaException fallo = assertThrows(GoleaException.class, new CargarXml(servicio, xml, true));
            assertEquals("El XML contiene un DOCTYPE no permitido.", fallo.getMessage());
            assertInstanceOf(DoctypeNoPermitidoException.class, fallo.getCause());
        }
    }

    @Test
    void traduceUnIdDuplicadoYConservaElXml() throws Exception {
        Path xml = DatosPrueba.xml(carpeta);
        byte[] original = Files.readAllBytes(xml);
        try (ServicioGolea servicio = new ServicioGolea(carpeta.resolve("golea.log"))) {
            GoleaException fallo = assertThrows(GoleaException.class, new AnadirDuplicado(servicio, xml));
            assertEquals("Ya existe un jugador con ese ID.", fallo.getMessage());
            assertInstanceOf(IdDuplicadoException.class, fallo.getCause());
        }
        assertArrayEquals(original, Files.readAllBytes(xml));
    }

    @Test
    void creaUnFicheroYConservaSuContenidoSiYaExiste() throws Exception {
        Path fichero = carpeta.resolve("partido.txt");
        try (ServicioGolea servicio = new ServicioGolea(carpeta.resolve("golea.log"))) {
            servicio.crearFichero(fichero);
            Files.writeString(fichero, "Informe previo");
            GoleaException fallo = assertThrows(GoleaException.class, new CrearFichero(servicio, fichero));
            assertEquals("El fichero ya existe y se ha conservado.", fallo.getMessage());
            assertInstanceOf(FileAlreadyExistsException.class, fallo.getCause());
        }
        assertEquals("Informe previo", Files.readString(fichero));
    }

    @Test
    void traduceXmlMalFormadoConPosicionEnLosDosLectores() throws Exception {
        Path xml = Files.writeString(carpeta.resolve("roto.xml"), "<jugadores>\n<jugador></jugadores>");
        try (ServicioGolea servicio = new ServicioGolea(carpeta.resolve("golea.log"))) {
            GoleaException dom = assertThrows(GoleaException.class, new CargarXml(servicio, xml, false));
            assertTrue(dom.getMessage().contains("línea 2, columna"));
            assertInstanceOf(SAXParseException.class, dom.getCause());
            GoleaException stax = assertThrows(GoleaException.class, new CargarXml(servicio, xml, true));
            assertTrue(stax.getMessage().contains("línea 2, columna"));
            assertInstanceOf(XMLStreamException.class, stax.getCause());
        }
    }

    @Test
    void traduceDatosVaciosSinMostrarElDetalleInterno() throws Exception {
        Path xml = DatosPrueba.xml(carpeta);
        Files.writeString(xml, Files.readString(xml).replace("Defensa", ""));
        try (ServicioGolea servicio = new ServicioGolea(carpeta.resolve("golea.log"))) {
            GoleaException fallo = assertThrows(GoleaException.class, new CargarXml(servicio, xml, false));
            assertEquals("Los datos del jugador no son válidos.", fallo.getMessage());
            assertInstanceOf(IllegalArgumentException.class, fallo.getCause());
        }
    }

    @Test
    void cargaYAnadeJugadoresSinRegistrarUnError() throws Exception {
        Path xml = DatosPrueba.xml(carpeta);
        Path log = carpeta.resolve("golea.log");
        Jugador nuevo = new Jugador(7, "Irene Sierra", "Defensa", 17, 22, 25.25);
        try (ServicioGolea servicio = new ServicioGolea(log)) {
            assertEquals(2, servicio.cargarDom(xml).size());
            servicio.anadirJugador(xml, nuevo);
            var leidos = servicio.cargarStax(xml);
            assertEquals(3, leidos.size());
            DatosPrueba.comprobarCampos(nuevo, leidos.getLast());
        }
        assertEquals("", Files.readString(log));
    }

    // Executable entrega la llamada al servicio a assertThrows, con el registro aún abierto.
    private static final class CargarXml implements Executable {
        private final ServicioGolea servicio;
        private final Path ruta;
        private final boolean stax;

        private CargarXml(ServicioGolea servicio, Path ruta, boolean stax) {
            this.servicio = servicio;
            this.ruta = ruta;
            this.stax = stax;
        }

        @Override
        public void execute() throws GoleaException {
            if (stax) {
                servicio.cargarStax(ruta);
            } else {
                servicio.cargarDom(ruta);
            }
        }
    }

    private static final class CrearFichero implements Executable {
        private final ServicioGolea servicio;
        private final Path ruta;

        private CrearFichero(ServicioGolea servicio, Path ruta) {
            this.servicio = servicio;
            this.ruta = ruta;
        }

        @Override
        public void execute() throws GoleaException {
            servicio.crearFichero(ruta);
        }
    }

    private static final class AnadirDuplicado implements Executable {
        private final ServicioGolea servicio;
        private final Path ruta;

        private AnadirDuplicado(ServicioGolea servicio, Path ruta) {
            this.servicio = servicio;
            this.ruta = ruta;
        }

        @Override
        public void execute() throws GoleaException {
            servicio.anadirJugador(ruta, DatosPrueba.jugadores().getFirst());
        }
    }
}
