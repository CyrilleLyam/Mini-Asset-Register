package com.seanglay.miniassetregister.config;

import io.swagger.v3.core.jackson.ModelResolver;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springdoc.core.properties.SpringDocConfigProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

@Configuration(proxyBeanMethods = false)
@SecurityScheme(name = OpenApiConfig.BEARER_AUTH, type = SecuritySchemeType.HTTP, scheme = "bearer",
        bearerFormat = "JWE")
public class OpenApiConfig {

    public static final String BEARER_AUTH = "bearer-auth";

    @Bean
    ModelResolver modelResolver(JsonMapper jsonMapper, SpringDocConfigProperties springDoc) {
        return new ModelResolver(jsonMapper).openapi31(springDoc.isOpenapi31());
    }
}
