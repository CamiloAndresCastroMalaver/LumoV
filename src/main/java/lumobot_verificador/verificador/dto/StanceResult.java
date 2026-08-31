package lumobot_verificador.verificador.dto;



    // StanceResult.java — resultado por cada evidencia
public record StanceResult(
    String fuente,
    String stance,        // SUPPORTS | REFUTES | NOT_ENOUGH_INFO
    double confianza,
    String justificacion
) {}
    
