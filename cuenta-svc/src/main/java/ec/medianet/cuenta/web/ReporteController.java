package ec.medianet.cuenta.web;

import ec.medianet.cuenta.dto.ReporteRow;
import ec.medianet.cuenta.ia.ResumenResponse;
import ec.medianet.cuenta.ia.ResumenService;
import ec.medianet.cuenta.service.ReporteService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

@RestController
@RequestMapping("/reportes")
public class ReporteController {

    private final ReporteService service;
    private final ResumenService resumenService;

    public ReporteController(ReporteService service, ResumenService resumenService) {
        this.service = service;
        this.resumenService = resumenService;
    }

    // Formato del rango exigido por la prueba: dd/mm/yyyy-dd/mm/yyyy (ej: 10/10/2010-25/10/2010).
    // Lenient (d/M/yyyy) para aceptar también 1 dígito, ej: 8/2/2022.
    private static final DateTimeFormatter FECHA_FMT = DateTimeFormatter.ofPattern("d/M/yyyy");

    @GetMapping
    public List<ReporteRow> reporte(
            @RequestParam String fecha,
            @RequestParam String cliente) {
        LocalDate[] rango = parseRango(fecha);
        return service.reporte(cliente, rango[0], rango[1]);
    }

    /**
     * Resumen narrativo del estado de cuenta. El backend agrega los números (F4);
     * el LLM solo redacta. Si la API key no está configurada o el LLM falla,
     * se usa una plantilla determinística — la API NUNCA rompe por causa de IA.
     */
    @GetMapping("/{clienteId}/resumen-ia")
    public ResumenResponse resumen(
            @PathVariable String clienteId,
            @RequestParam String fecha) {
        LocalDate[] rango = parseRango(fecha);
        return resumenService.generar(clienteId, rango[0], rango[1]);
    }

    /** Parsea el rango "dd/mm/yyyy-dd/mm/yyyy" en [desde, hasta]. Lanza 400 si el formato es inválido. */
    private LocalDate[] parseRango(String fecha) {
        String[] partes = fecha == null ? new String[0] : fecha.split("-");
        if (partes.length != 2) {
            throw new IllegalArgumentException(
                    "El parámetro 'fecha' debe ser un rango 'dd/mm/yyyy-dd/mm/yyyy' (ej: 10/10/2010-25/10/2010)");
        }
        try {
            LocalDate desde = LocalDate.parse(partes[0].trim(), FECHA_FMT);
            LocalDate hasta = LocalDate.parse(partes[1].trim(), FECHA_FMT);
            return new LocalDate[]{desde, hasta};
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "Formato de fecha inválido en 'fecha' (use dd/mm/yyyy-dd/mm/yyyy): " + fecha);
        }
    }
}
