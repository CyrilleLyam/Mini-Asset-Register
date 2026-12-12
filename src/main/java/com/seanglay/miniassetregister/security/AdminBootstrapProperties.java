package com.seanglay.miniassetregister.security;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties("bootstrap.admin")
public class AdminBootstrapProperties {

    private String email;

    private String password;
}
