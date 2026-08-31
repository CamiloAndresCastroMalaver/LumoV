package lumobot_verificador.verificador.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.http.HttpClient;
import java.time.Duration;


@Configuration
public class RestClientConfig {

    @Bean
    public RestClient restClient() {
        HttpClient httpClient = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(10))
            .build();

        ClientHttpRequestFactory factory =
            new JdkClientHttpRequestFactory(httpClient);

        return RestClient.builder()
            .requestFactory(factory)
            .requestInterceptor((request, body, execution) -> {
                System.out.println(">>> URI REAL enviada a la red: " + request.getURI());
                return execution.execute(request, body);
            })
            .build();
    }
    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }
}
