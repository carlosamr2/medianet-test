package ec.medianet.cuenta.ia;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Generador LLM-backed. Se activa solo cuando hay una API key configurada
 * (resumen-ia.api-key). Es @Primary, así que desplaza al PlantillaResumenGenerator
 * cuando está disponible. Si la llamada al LLM falla (red/timeout/safety),
 * lanza RuntimeException y el ResumenService cae al fallback.
 *
 * Protocolo: Google Gemini REST (generateContent). Configurable por env:
 * RESUMEN_IA_BASE_URL, RESUMEN_IA_MODEL, RESUMEN_IA_API_KEY (key de Google AI Studio).
 */
@Component
@Primary
@ConditionalOnExpression("'${resumen-ia.api-key:}'.length() > 0")
public class LlmResumenGenerator implements ResumenGenerator {

    private static final Logger log = LoggerFactory.getLogger(LlmResumenGenerator.class);

    private final RestClient http;
    private final ObjectMapper json = new ObjectMapper();
    private final String model;
    private final String apiKey;

    public LlmResumenGenerator(
            @Value("${resumen-ia.base-url:https://generativelanguage.googleapis.com/v1beta}") String baseUrl,
            @Value("${resumen-ia.model:gemini-2.0-flash}") String model,
            @Value("${resumen-ia.api-key:}") String apiKey
    ) {
        this.model = model;
        this.apiKey = apiKey;
        this.http = RestClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    @Override
    public String resumir(ResumenContexto c) {
        log.info("Generando resumen via Gemini ({}) para cliente={}", model, c.clienteId());

        String systemPrompt = """
                Eres un asistente bancario. Redacta en español, en pocas oraciones, un resumen
                amable y profesional del estado de cuenta usando EXACTAMENTE los números
                que recibes y NO suenes como robot. No inventes cifras, fechas ni cuentas. Si no hay movimientos,
                dilo claramente.
                """;

        String userPrompt = String.format("""
                Cliente: %s (%s)
                Periodo: %s a %s
                Total movimientos: %d (depósitos=%d, retiros=%d)
                Suma depósitos: %s
                Suma retiros: %s
                Saldo neto del periodo: %s
                Saldo actual agregado: %s
                """,
                c.nombreCliente(), c.clienteId(), c.desde(), c.hasta(),
                c.totalMovimientos(), c.cantidadDepositos(), c.cantidadRetiros(),
                c.sumaDepositos(), c.sumaRetiros().abs(),
                c.saldoNeto(), c.saldoActual());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("system_instruction", Map.of(
                "parts", List.of(Map.of("text", systemPrompt))
        ));
        body.put("contents", List.of(
                Map.of("parts", List.of(Map.of("text", userPrompt)))
        ));
        body.put("generationConfig", Map.of("temperature", 0.4));

        try {
            String raw = http.post()
                    .uri("/models/{model}:generateContent", model)
                    .header("x-goog-api-key", apiKey)
                    .header("Content-Type", "application/json")
                    .body(body)
                    .retrieve()
                    .body(String.class);

            JsonNode root = json.readTree(raw);
            JsonNode candidates = root.path("candidates");
            if (!candidates.isArray() || candidates.isEmpty()) {
                throw new RuntimeException("Gemini sin candidates (bloqueado o vacío)");
            }
            JsonNode parts = candidates.get(0).path("content").path("parts");
            if (!parts.isArray() || parts.isEmpty()) {
                throw new RuntimeException("Gemini sin parts en la respuesta");
            }
            String texto = parts.get(0).path("text").asText("").trim();
            if (texto.isEmpty()) {
                throw new RuntimeException("Gemini devolvió texto vacío");
            }
            return texto;
        } catch (RuntimeException e) {
            log.warn("Llamada Gemini falló: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.warn("Llamada Gemini falló: {}", e.getMessage());
            throw new RuntimeException("LLM no disponible", e);
        }
    }

    @Override
    public String proveedor() {
        return "llm:" + model;
    }
}
