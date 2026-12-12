package com.seanglay.miniassetregister.seed;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties("app.seed")
public class SeedProperties {

    private String password;

    private int assets;
}
