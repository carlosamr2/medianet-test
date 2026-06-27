package ec.medianet.cuenta.ia;

/**
 * Estrategia de generación de resumen narrativo. El backend agrega los
 * números (auditables) y delega SOLO la redacción.
 */
public interface ResumenGenerator {

    /**
     * @param contexto datos numéricos pre-agregados
     * @return resumen narrativo en español, dirigido al cliente final
     */
    String resumir(ResumenContexto contexto);

    /** Nombre del proveedor — útil para devolverlo en la respuesta HTTP y diagnosticar. */
    String proveedor();
}
