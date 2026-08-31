package lumobot_verificador.verificador.controller;

import jakarta.annotation.PostConstruct;
import jakarta.validation.Valid;
import lumobot_verificador.verificador.dto.ClaimRequest;
import lumobot_verificador.verificador.dto.VerificacionResponse;
import lumobot_verificador.verificador.service.VerificadorService;
import org.springframework.beans.factory.annotation.Value;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/verificar")
public class VerificadorController {

    private final VerificadorService verificadorService;

public VerificadorController(VerificadorService verificadorService) {
    this.verificadorService = verificadorService;
}

   

@PostMapping
public ResponseEntity<VerificacionResponse> verificar(
        @Valid @RequestBody ClaimRequest request) {

    VerificacionResponse resultado =
            verificadorService.verificar(request.claim());
            

    return ResponseEntity.ok(resultado);
}

@GetMapping("/health")
public ResponseEntity<String> health() {
    return ResponseEntity.ok("Verificador activo");
    
}
@Value("${newsapi.api.key}")
   private String newsKey;

   @PostConstruct
   public void debug() {
       log.info("NewsAPI key cargada (primeros 5 chars): {}",
           newsKey != null ? newsKey.substring(0, Math.min(5, newsKey.length())) : "NULL");
   }


}