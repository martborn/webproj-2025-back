package ee.taltech.iti0302.backend.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Online Banking LVT API")
                        .description("Online Banking LVT API")
                        .version("1.0")
                        .contact(new Contact()
                                .name("2M1P Dev team")
                                .email("dev-team@example.com")))
                .servers(List.of(
                        new Server().url("https://localhost:8080").description("Local"),
                        new Server().url("https://api.lht.banking.ee").description("Prod")
                ));
    }
}
