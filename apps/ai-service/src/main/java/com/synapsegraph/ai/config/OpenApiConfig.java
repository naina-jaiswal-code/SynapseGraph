package com.synapsegraph.ai.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI customOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("SynapseGraph AI Service")
                        .description("AI-powered recommendation engine for engineering talent intelligence")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("SynapseGraph")
                                .url("https://synapsegraph.com"))
                        .license(new License()
                                .name("Proprietary")
                                .url("https://synapsegraph.com/license")));
    }
}
