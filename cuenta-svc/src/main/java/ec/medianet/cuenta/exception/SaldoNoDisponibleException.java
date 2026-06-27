package ec.medianet.cuenta.exception;

public class SaldoNoDisponibleException extends RuntimeException {
    public SaldoNoDisponibleException() { super("Saldo no disponible"); }
}
