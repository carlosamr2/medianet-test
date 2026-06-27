package ec.medianet.cuenta.exception;

public class ClienteNoDisponibleException extends RuntimeException {
    public ClienteNoDisponibleException(String message) { super(message); }
    public ClienteNoDisponibleException(String message, Throwable cause) { super(message, cause); }
}
