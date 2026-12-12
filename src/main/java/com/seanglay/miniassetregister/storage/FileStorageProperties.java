package com.seanglay.miniassetregister.storage;

import java.nio.file.Path;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties("app.files")
public class FileStorageProperties {

    private Path directory;
}
