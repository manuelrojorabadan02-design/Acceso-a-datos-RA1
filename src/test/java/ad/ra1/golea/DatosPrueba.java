package ad.ra1.golea;

import ad.ra1.modelo.Jugador;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Datos ficticios independientes de los ficheros que utiliza el menú. */
final class DatosPrueba {

    private DatosPrueba() {
    }

    static List<Jugador> jugadores() {
        return List.of(new Jugador(1, "Vega & Sol", "Defensa", 4, 23, 25.50),
                new Jugador(2, "Álex Valle", "Portero", 1, 26, 24.50));
    }

    static Path xml(Path directorio) throws IOException {
        return Files.writeString(directorio.resolve("jugadores.xml"), "<jugadores>"
                + "<jugador id=\"1\"><nombre>Vega &amp; Sol</nombre><posicion>Defensa</posicion>"
                + "<dorsal>4</dorsal><edad>23</edad><cuotaMensual>25.50</cuotaMensual></jugador>"
                + "<jugador id=\"2\"><nombre>Álex Valle</nombre><posicion>Portero</posicion>"
                + "<dorsal>1</dorsal><edad>26</edad><cuotaMensual>24.50</cuotaMensual></jugador>"
                + "</jugadores>");
    }

    static void comprobarCampos(Jugador esperado, Jugador leido) {
        assertEquals(esperado.getId(), leido.getId());
        assertEquals(esperado.getNombre(), leido.getNombre());
        assertEquals(esperado.getPosicion(), leido.getPosicion());
        assertEquals(esperado.getDorsal(), leido.getDorsal());
        assertEquals(esperado.getEdad(), leido.getEdad());
        assertEquals(esperado.getCuotaMensual(), leido.getCuotaMensual());
    }
}
