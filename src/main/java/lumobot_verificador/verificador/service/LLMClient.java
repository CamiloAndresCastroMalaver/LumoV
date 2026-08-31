package lumobot_verificador.verificador.service;

import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lumobot_verificador.verificador.dto.StanceResult;
import lumobot_verificador.verificador.dto.Evidencia;
import lumobot_verificador.verificador.config.PromptBuilder;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class LLMClient {

    private final RestClient restClient;
    private final String gatewayUrl;
    private final String apiKey;
    private final String modelo;
    private final ObjectMapper objectMapper;

    public LLMClient(
            RestClient restClient,
            @Value("${llm.gateway.url}") String gatewayUrl,
            @Value("${llm.gateway.api.key}") String apiKey,
            @Value("${llm.model}") String modelo,
            ObjectMapper objectMapper) {

        this.restClient = restClient;
        this.gatewayUrl = gatewayUrl;   
        this.apiKey = apiKey;
        this.modelo = modelo;
        this.objectMapper = objectMapper;
    }

    public StanceResult clasificar(String claim, Evidencia evidencia) {

        Map<String, Object> body = Map.of(
            "model", modelo,
            "max_tokens", 800,
            "temperature", 0,
            "response_format", Map.of("type", "json_object"),
            "messages", List.of(
                Map.of(
                    "role", "system",
                    "content", PromptBuilder.SYSTEM_PROMPT
                ),
                Map.of(
                    "role", "user",
                    "content", PromptBuilder.promptUsuario(
                        claim,
                        evidencia.texto()
                    )
                )
            )
        );

        try {
            String respuesta = restClient.post()
                .uri(URI.create(gatewayUrl + "/chat/completions"))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .body(body)
                .retrieve()
                .body(String.class);

                log.info("Respuesta cruda de OpenAI: {}", respuesta);

            return parsear(respuesta, evidencia.fuente());

        } catch (Exception e) {
            return new StanceResult(
                evidencia.fuente(),
                "NOT_ENOUGH_INFO",
                0.0,
                "Error al consultar el modelo: " + e.getMessage()
            );
        }
    }

    private StanceResult parsear(String respuestaJson, String fuente) {

    try {

        log.info("========== RESPUESTA COMPLETA =========="); 
        log.info("{}", respuestaJson); 
        log.info("========================================");
        JsonNode root = objectMapper.readTree(respuestaJson);

        JsonNode contentNode = root
            .path("choices")
            .path(0)
            .path("message")
            .path("content");
        
            log.info("contentNode: {}", contentNode);
        if (contentNode.isMissingNode() || contentNode.isNull()) {
            throw new IllegalStateException(
                "La respuesta del modelo no contiene message.content"
            );
        }

        String contenido = contentNode.asText();
        log.info("CONTENIDO DEL MODELO: [{}]", contenido);

        String jsonLimpio = extraerJson(contenido);
        log.info("JSON EXTRAÍDO: [{}]", jsonLimpio);
        
        JsonNode resultado = objectMapper.readTree(jsonLimpio);

        String stance = resultado.path("stance").asText("NOT_ENOUGH_INFO");
        double confianza = resultado.path("confianza").asDouble(0.0);
        String justificacion = resultado.path("justificacion").asText("");

        return new StanceResult(fuente, stance, confianza, justificacion);

    } catch (Exception e) {
        return new StanceResult(
            fuente, "NOT_ENOUGH_INFO", 0.0,
            "No se pudo interpretar la respuesta del modelo: " + e.getMessage()
        );
    }
}
private String extraerJson(String respuestaCruda) {
    int inicio = respuestaCruda.indexOf('{');
    int fin = respuestaCruda.lastIndexOf('}');
    if (inicio == -1 || fin == -1 || fin < inicio) {
        throw new IllegalArgumentException("No se encontró un objeto JSON en la respuesta");
    }
    return respuestaCruda.substring(inicio, fin + 1);
}
}
