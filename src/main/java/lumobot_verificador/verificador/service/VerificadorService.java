package lumobot_verificador.verificador.service;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import lumobot_verificador.verificador.dto.Evidencia;
import lumobot_verificador.verificador.dto.StanceResult;
import lumobot_verificador.verificador.dto.VerificacionResponse;

@Service
public class VerificadorService {

    private final SearchClient searchClient;
    private final LLMClient llmClient;

    public VerificadorService(SearchClient searchClient, LLMClient llmClient) {
        this.searchClient = searchClient;
        this.llmClient = llmClient;
    }

    public VerificacionResponse verificar(String claim) {
        List<Evidencia> evidencias = searchClient.buscarEvidencias(claim);

        List<CompletableFuture<StanceResult>> futuros = evidencias.stream()
                .map(ev -> CompletableFuture.supplyAsync(
                        () -> llmClient.clasificar(claim, ev)
                ))
                .toList();

        List<StanceResult> resultados = futuros.stream()
                .map(f -> f.orTimeout(15, TimeUnit.SECONDS))
                .map(f -> {
                    try {
                        return f.join();
                    } catch (Exception e) {
                        return new StanceResult(
                                "desconocida",
                                "NOT_ENOUGH_INFO",
                                0.0,
                                "timeout"
                        );
                    }
                })
                .toList();

        return new VerificacionResponse(
                claim,
                resultados,
                evidencias.size()
        );
    }
}
