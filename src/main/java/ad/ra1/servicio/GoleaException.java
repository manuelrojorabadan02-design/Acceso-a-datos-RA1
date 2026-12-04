package ad.ra1.servicio;

/**
 * Excepción comprobada de Golea con un mensaje para el usuario.
 * Quien llama debe capturarla o declarar que la propaga con {@code throws}.
 */
public class GoleaException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Crea un error de la aplicación sin una excepción técnica previa.
     *
     * @param mensaje mensaje público
     */
    public GoleaException(String mensaje) {
        super(mensaje);
    }

    /**
     * Crea un mensaje público y conserva el error técnico que lo originó.
     *
     * @param mensaje mensaje público
     * @param causa excepción técnica original
     */
    public GoleaException(String mensaje, Throwable causa) {
        // super guarda el mensaje y encadena la causa. getCause() recupera la excepción original.
        super(mensaje, causa);
    }
}
