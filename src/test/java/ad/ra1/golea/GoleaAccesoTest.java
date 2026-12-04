package ad.ra1.golea;

import ad.ra1.ficheros.AccesoJugadores;
import ad.ra1.modelo.Jugador;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.function.Executable;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class
GoleaAccesoTest {

    private static final String CABECERA = "id;nombre;posicion;dorsal;edad;cuotaMensual\n";

    @TempDir
    Path carpeta;

    private final AccesoJugadores acceso = new AccesoJugadores();

    @Test
    void leeElCsvUtf8YRecuperaTodosLosCampos() throws IOException {
        Path csv = Files.writeString(carpeta.resolve("plantilla.csv"), CABECERA
                + "1;Vega & Sol;Defensa;4;23;25.50\n\n2;Álex Valle;Portero;1;26;24.50\n");
        List<Jugador> jugadores = acceso.leerCsv(csv);
        assertEquals(2, jugadores.size());
        for (int i = 0; i < jugadores.size(); i++) {
            DatosPrueba.comprobarCampos(DatosPrueba.jugadores().get(i), jugadores.get(i));
        }
    }

    @Test
    void informaDeLaFilaConUnNumeroIncorrecto() throws IOException {
        Path csv = Files.writeString(carpeta.resolve("plantilla.csv"), CABECERA + "1;Vega;Defensa;4;joven;25.50\n");
        IOException fallo = assertThrows(IOException.class, new LeerCsv(csv));
        assertTrue(fallo.getMessage().contains("Línea 2"));
        assertInstanceOf(NumberFormatException.class, fallo.getCause());
    }

    @Test
    void recuperaElBinarioConRegistrosDeCienBytes() throws IOException {
        Path binario = carpeta.resolve("plantilla.dat");
        List<Jugador> originales = DatosPrueba.jugadores();
        acceso.escribirBinario(binario, originales);
        assertEquals(100, AccesoJugadores.TAM_REGISTRO);
        assertEquals(200, Files.size(binario));
        List<Jugador> leidos = acceso.leerBinario(binario);
        assertEquals(2, leidos.size());
        for (int i = 0; i < originales.size(); i++) {
            DatosPrueba.comprobarCampos(originales.get(i), leidos.get(i));
        }
    }

    @Test
    void modificaSoloLosBytesDelDorsalDelSegundoJugador() throws IOException {
        Path binario = carpeta.resolve("plantilla.dat");
        acceso.escribirBinario(binario, DatosPrueba.jugadores());
        assertEquals(1, acceso.leerRegistro(binario, 1).getDorsal());
        byte[] esperado = Files.readAllBytes(binario);
        ByteBuffer.wrap(esperado).putInt(184, 12);
        acceso.actualizarDorsal(binario, 1, 12);
        assertEquals(12, acceso.leerRegistro(binario, 1).getDorsal());
        assertArrayEquals(esperado, Files.readAllBytes(binario));
    }

    @Test
    void rechazaUnIndiceFueraDeRango() throws IOException {
        Path binario = carpeta.resolve("plantilla.dat");
        acceso.escribirBinario(binario, DatosPrueba.jugadores());
        assertThrows(IndexOutOfBoundsException.class, new LeerRegistro(binario, 2));
    }

    @Test
    void rechazaUnRegistroBinarioIncompleto() throws IOException {
        Path binario = Files.write(carpeta.resolve("plantilla.dat"), new byte[101]);
        IOException fallo = assertThrows(IOException.class, new LeerRegistro(binario, 0));
        assertTrue(fallo.getMessage().contains("Registro incompleto"));
    }

    // Executable permite pasar la lectura a assertThrows sin abrir el fichero antes de la comprobación.
    private final class LeerCsv implements Executable {
        private final Path ruta;

        private LeerCsv(Path ruta) {
            this.ruta = ruta;
        }

        @Override
        public void execute() throws IOException {
            acceso.leerCsv(ruta);
        }
    }

    private final class LeerRegistro implements Executable {
        private final Path ruta;
        private final int indice;

        private LeerRegistro(Path ruta, int indice) {
            this.ruta = ruta;
            this.indice = indice;
        }

        @Override
        public void execute() throws IOException {
            acceso.leerRegistro(ruta, indice);
        }
    }
}
