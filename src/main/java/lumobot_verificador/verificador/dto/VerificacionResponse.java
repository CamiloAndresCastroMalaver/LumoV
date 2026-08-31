package lumobot_verificador.verificador.dto;

import java.util.List;

// VerificacionResponse.java — lo que responde el microservicio completo
public record VerificacionResponse(
    String claim,
    List<StanceResult> evidencias,
    int totalEvidenciasEncontradas
) {}