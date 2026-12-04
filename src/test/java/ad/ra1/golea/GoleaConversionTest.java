package ad.ra1.golea;

import ad.ra1.modelo.Jugador;
import ad.ra1.xml.ConversorXml;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

import javax.xml.transform.TransformerException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GoleaConversionTest {

    @TempDir
    Path carpeta;

    private final ConversorXml conversor = new ConversorXml();

    @Test
    void generaHtmlOrdenadoConResaltadoYCuotas() throws Exception {
        Path html = carpeta.resolve("jugadores.html");
        conversor.transformar(DatosPrueba.xml(carpeta), Path.of("xslt", "jugadores-html.xsl"), html);
        String contenido = Files.readString(html);
        assertTrue(contenido.contains("mayores de 23"));
        int filaMayor = contenido.indexOf("<tr class=\"mayor\">");
        int segundoJugador = contenido.indexOf("<td>2</td>");
        int primerJugador = contenido.indexOf("<td>1</td>");
        assertTrue(filaMayor >= 0 && segundoJugador > filaMayor && primerJugador > segundoJugador);
        assertEquals(1, contenido.split("class=\"mayor\"", -1).length - 1);
        assertEquals(12, contenido.split("<td>", -1).length - 1);
        assertTrue(contenido.contains("Vega &amp; Sol"));
        assertTrue(contenido.contains("<td>24,50</td>"));
    }

    @Test
    void generaCsvConCabeceraYTodosLosCampos() throws Exception {
        Path csv = carpeta.resolve("jugadores.csv");
        conversor.transformar(DatosPrueba.xml(carpeta), Path.of("xslt", "jugadores-csv.xsl"), csv);
        assertEquals(List.of("id;nombre;posicion;dorsal;edad;cuotaMensual",
                "1;Vega & Sol;Defensa;4;23;25.50", "2;Álex Valle;Portero;1;26;24.50"), Files.readAllLines(csv));
    }

    @Test
    void rechazaCamposReservadosEnCsvSinSustituirElDestino() throws Exception {
        Path xml = DatosPrueba.xml(carpeta);
        Files.writeString(xml, Files.readString(xml).replace("Defensa", "Defensa;central"));
        Path csv = Files.writeString(carpeta.resolve("jugadores.csv"), "Contenido anterior");
        assertThrows(TransformerException.class, new ExportarCsv(xml, csv));
        assertEquals("Contenido anterior", Files.readString(csv));
        try (var temporales = Files.newDirectoryStream(carpeta, "tmp-*.part")) {
            assertFalse(temporales.iterator().hasNext());
        }
    }

    @Test
    void generaJsonConJugadoresYNumerosSinComillas() throws Exception {
        Path json = carpeta.resolve("jugadores.json");
        conversor.jugadoresAJson(DatosPrueba.xml(carpeta), json);
        String contenido = Files.readString(json);
        assertTrue(contenido.startsWith("{\n  \"jugadores\": ["));
        assertEquals(2, contenido.split("\"id\"", -1).length - 1);
        assertTrue(contenido.contains("\"nombre\": \"Vega & Sol\""));
        assertTrue(contenido.contains("\"posicion\": \"Defensa\", \"dorsal\": 4, \"edad\": 23, \"cuotaMensual\": 25.5"));
        assertTrue(contenido.contains("\"posicion\": \"Portero\", \"dorsal\": 1, \"edad\": 26, \"cuotaMensual\": 24.5"));
        assertFalse(contenido.matches("(?s).*,\\s*].*"));
    }

    @Test
    void elJsonEscapaComillasBarrasYCaracteresDeControl() {
        String nombre = "A\"B\\C\nD\rE\tF\b\f" + (char) 1;
        String json = ConversorXml.construirJsonJugadores(List.of(new Jugador(1, nombre, "Defensa", 4, 23, 25.5)));
        assertTrue(json.contains("\"nombre\": \"A\\\"B\\\\C\\nD\\rE\\tF\\b\\f\\u0001\""));
    }

    @Test
    void elJsonRechazaUnaCuotaQueNoEsFinita() {
        assertThrows(IllegalArgumentException.class, new ConstruirJsonInvalido());
    }

    // Los Executable dejan que assertThrows ejecute la conversión y compruebe el tipo de error.
    private final class ExportarCsv implements Executable {
        private final Path xml;
        private final Path destino;

        private ExportarCsv(Path xml, Path destino) {
            this.xml = xml;
            this.destino = destino;
        }

        @Override
        public void execute() throws Exception {
            conversor.transformar(xml, Path.of("xslt", "jugadores-csv.xsl"), destino);
        }
    }

    private static final class ConstruirJsonInvalido implements Executable {
        @Override
        public void execute() {
            ConversorXml.construirJsonJugadores(List.of(new Jugador(1, "Vega", "Defensa", 4, 23, Double.NaN)));
        }
    }
}
