package lumobot_verificador.verificador.config;

public class PromptBuilder {

    public static final String SYSTEM_PROMPT = """
        Eres un clasificador de evidencia para verificación de afirmaciones. 
        Compara el CLAIM con la EVIDENCIA. Clasifica la evidencia como: 
        SUPPORTED = la evidencia apoya directamente el claim. REFUTED = 
        la evidencia contradice directamente el claim. NOT_ENOUGH_INFO = 
        la evidencia no permite confirmar ni refutar el claim. Responde 
        SOLO con JSON válido, sin Markdown ni explicaciones adicionales. 
        Formato obligatorio: { "stance": "SUPPORTED", "confianza": 0.0, 
        "justificacion": "Explicación breve de máximo 20 palabras." } 
        La confianza debe estar entre 0.0 y 1.0. 
        No inventes información que no aparezca en la evidencia.

        """;

    public static String promptUsuario(String claim, String evidencia) {
        return "CLAIM: %s\n\nEVIDENCIA: %s".formatted(claim, evidencia);
    }
}