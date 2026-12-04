package ad.ra1.golea;

import ad.ra1.ficheros.GestorFicheros;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.function.Executable;

import java.io.IOException;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GoleaFicherosTest {

    @TempDir
    Path carpeta;

    private final GestorFicheros gestor = new GestorFicheros();

    @Test
    void copiaElInformeYConservaElOriginal() throws IOException {
        Path origen = Files.writeString(carpeta.resolve("informe.txt"), "Partido de Golea");
        Path destino = carpeta.resolve("copia.txt");
        assertEquals(destino, gestor.copiar(origen, destino, false));
        assertEquals("Partido de Golea", Files.readString(destino));
        assertEquals("Partido de Golea", Files.readString(origen));
    }

    @Test
    void rechazaSobrescribirYConservaElDestino() throws IOException {
        Path origen = Files.writeString(carpeta.resolve("informe.txt"), "Nuevo informe");
        Path destino = Files.writeString(carpeta.resolve("copia.txt"), "Informe previo");
        assertThrows(FileAlreadyExistsException.class, new IntentoDeCopia(origen, destino));
        assertEquals("Informe previo", Files.readString(destino));
        assertEquals("Nuevo informe", Files.readString(origen));
    }

    @Test
    void rechazaUnaRutaFueraDeLaCarpetaDeGolea() {
        assertThrows(IllegalArgumentException.class, new ResolverRutaExterior());
    }

    @Test
    void encuentraInformesYSumaSusBytes() throws IOException {
        Path subcarpeta = gestor.crearDirectorio(carpeta.resolve("temporada"));
        Path informe = Files.writeString(subcarpeta.resolve("partido.txt"), "Golea");
        assertEquals(informe, gestor.resolverSeguro(carpeta, "temporada/partido.txt"));
        assertEquals(List.of(informe), gestor.buscarRecursivo(carpeta, "*.txt"));
        assertEquals(5, gestor.tamanoTotal(carpeta));
    }

    @Test
    void borraUnaTemporadaSoloConElBorradoRecursivo() throws IOException {
        Path temporada = gestor.crearDirectorio(carpeta.resolve("temporada"));
        Files.writeString(temporada.resolve("partido.txt"), "Golea");
        assertThrows(DirectoryNotEmptyException.class, new BorrarCarpeta(temporada));
        gestor.eliminarRecursivo(temporada);
        assertFalse(Files.exists(temporada));
        assertTrue(Files.isDirectory(carpeta));
    }

    // Los objetos Executable guardan la operación para que assertThrows la ejecute y examine el error.
    private final class IntentoDeCopia implements Executable {
        private final Path origen;
        private final Path destino;

        private IntentoDeCopia(Path origen, Path destino) {
            this.origen = origen;
            this.destino = destino;
        }

        @Override
        public void execute() throws IOException {
            gestor.copiar(origen, destino, false);
        }
    }

    private final class ResolverRutaExterior implements Executable {
        @Override
        public void execute() {
            gestor.resolverSeguro(carpeta, "../privado.txt");
        }
    }

    private final class BorrarCarpeta implements Executable {
        private final Path ruta;

        private BorrarCarpeta(Path ruta) {
            this.ruta = ruta;
        }

        @Override
        public void execute() throws IOException {
            gestor.eliminar(ruta);
        }
    }
}
