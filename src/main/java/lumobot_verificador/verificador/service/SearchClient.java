package lumobot_verificador.verificador.service;

import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;


import lumobot_verificador.verificador.dto.Evidencia;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class SearchClient {

private final RestClient restClient;
private final String googleKey;
private final String newsKey;
private final ObjectMapper objectMapper;

public SearchClient(
        RestClient restClient,ObjectMapper objectMapper,
        @Value("${google.factcheck.api.key}") String googleKey,
        @Value("${newsapi.api.key}") String newsKey) {

    this.restClient = restClient;
    this.objectMapper = objectMapper;
    this.googleKey = googleKey;
    this.newsKey = newsKey;
}



public List<Evidencia> buscarEvidencias(String claim) {

    String query = extraerPalabrasClave(claim);
    log.info("Query de búsqueda generada: {}", query);

    if (claim == null || claim.isBlank()) {
        return List.of();
    }

    List<Evidencia> evidencias = new ArrayList<>();

    evidencias.addAll(consultarGoogleFactCheck(query));

    

    if (evidencias.isEmpty()) {
        evidencias.addAll(consultarNewsApi(query));
    }

    log.info("Evidencias encontradas: {}", evidencias.size());

    return evidencias.stream().limit(5).toList();
}

private List<Evidencia> consultarGoogleFactCheck(String claim) {

    String url = UriComponentsBuilder
            .fromUriString("https://factchecktools.googleapis.com/v1alpha1/claims:search")
            .queryParam("query", claim)
            .queryParam("languageCode", "es")
            .queryParam("key", googleKey)
            .toUriString();

            URI uri = URI.create(url);

    log.info("URL final Google Fact Check: {}", url);

    try {
        Map<String, Object> respuesta = restClient.get()
                .uri(uri)
    .header("User-Agent", "LumoBot-Verificador/1.0")
    .retrieve()
    .body(Map.class);

                log.info("Respuesta cruda de GOOGLE Fact Check: {}", respuesta);

        return mapearRespuestaGoogle(respuesta);

    } catch (Exception e) {
        // La API externa no debe tumbar el flujo principal
        log.error("Error consultando Google Fact Check: {}", e.getMessage(), e);
        return List.of();
    }
}

private List<Evidencia> consultarNewsApi(String claim) {

    String url = UriComponentsBuilder
            .fromUriString("https://newsapi.org/v2/everything")
            .queryParam("q", claim)
            //.queryParam("language", "es")
            .queryParam("pageSize", 5)
            .queryParam("apiKey", newsKey)
            .toUriString();
            URI uri = URI.create(url); // ← evita el doble encoding

            log.info("URL final NewsAPI: {}", url);

    try {
        ResponseEntity<String> respuestaCompleta = restClient.get()
    .uri(uri)
                .header("User-Agent", "LumoBot-Verificador/1.0")
                .header("Accept", "*/*")
                .retrieve()
                .toEntity(String.class);

            log.info("Status code: {}", respuestaCompleta.getStatusCode());
            log.info("Headers: {}", respuestaCompleta.getHeaders());
            log.info("Body crudo: {}", respuestaCompleta.getBody());

            // Convierte el String a Map para reusar tu método existente
            Map<String, Object> respuesta = objectMapper.readValue(
                respuestaCompleta.getBody(),
                new TypeReference<Map<String, Object>>() {}
            );

            return mapearRespuestaNews(respuesta);

    } catch (Exception e) {
        log.error("Error consultando Google Fact Check: {}", e.getMessage(), e);
        return List.of();
    }
}

@SuppressWarnings("unchecked")
private List<Evidencia> mapearRespuestaGoogle(Map<String, Object> respuesta) {

    if (respuesta == null) {
        return List.of();
    }

    Object claimsObject = respuesta.get("claims");

    if (!(claimsObject instanceof List<?> claims)) {
        return List.of();
    }

    List<Evidencia> evidencias = new ArrayList<>();

    for (Object claimObject : claims) {

        if (!(claimObject instanceof Map<?, ?> claimMap)) {
            continue;
        }

        Object reviewsObject = claimMap.get("claimReview");

        if (!(reviewsObject instanceof List<?> reviews)) {
            continue;
        }

        for (Object reviewObject : reviews) {

            if (!(reviewObject instanceof Map<?, ?> review)) {
                continue;
            }

            String texto = obtenerString(claimMap, "text");

            String url = obtenerString(review, "url");

            String rating = obtenerString(review, "textualRating");

            Map<String, Object> publisher =
                    review.get("publisher") instanceof Map<?, ?>
                            ? (Map<String, Object>) review.get("publisher")
                            : Collections.emptyMap();

            String fuente = obtenerString(publisher, "name");

            String contenido = texto;

            if (!rating.isBlank()) {
                contenido += " — Veredicto: " + rating;
            }

            if (!contenido.isBlank() || !fuente.isBlank() || !url.isBlank()) {
                evidencias.add(
                        new Evidencia(
                                fuente,
                                contenido,
                                url
                        )
                );
            }
        }
    }

    return evidencias;
}

@SuppressWarnings("unchecked")
private List<Evidencia> mapearRespuestaNews(Map<String, Object> respuesta) {

    if (respuesta == null) {
        return List.of();
    }

    Object articlesObject = respuesta.get("articles");

    if (!(articlesObject instanceof List<?> articles)) {
        return List.of();
    }

    List<Evidencia> evidencias = new ArrayList<>();

    for (Object articleObject : articles) {

        if (!(articleObject instanceof Map<?, ?> article)) {
            continue;
        }

        String titulo = obtenerString(article, "title");

        String descripcion = obtenerString(article, "description");

        String url = obtenerString(article, "url");

        Map<String, Object> source =
                article.get("source") instanceof Map<?, ?>
                        ? (Map<String, Object>) article.get("source")
                        : Collections.emptyMap();

        String fuente = obtenerString(source, "name");

        String texto;

        if (!descripcion.isBlank()) {
            texto = titulo + " — " + descripcion;
        } else {
            texto = titulo;
        }

        if (!texto.isBlank() || !fuente.isBlank() || !url.isBlank()) {
            evidencias.add(
                    new Evidencia(
                            fuente,
                            texto,
                            url
                    )
            );
        }
    }

    return evidencias;
    
}

private String obtenerString(Map<?, ?> mapa, String clave) {

    Object valor = mapa.get(clave);

    return valor != null
            ? valor.toString()
            : "";
}

private String extraerPalabrasClave(String claim) {
    // Quita signos de puntuación y comillas especiales
    String limpio = claim.replaceAll("[’‘“”\"']", "")
                          .replaceAll("[^\\p{L}\\p{N}\\s]", " ");

    // Filtra stopwords básicas (puedes ampliar esta lista)
    Set<String> stopwords = Set.of("the", "a", "an", "of", "has", "have", "is", "are",
                                     "one", "also", "el", "la", "de", "que", "y", "un", "una");

    return Arrays.stream(limpio.split("\\s+"))
        .filter(palabra -> !stopwords.contains(palabra.toLowerCase()))
        .filter(palabra -> palabra.length() >= 2)
        .limit(8) // no más de 8 palabras clave
        .collect(Collectors.joining(" "));
}



}