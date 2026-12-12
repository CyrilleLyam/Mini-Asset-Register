package com.seanglay.miniassetregister.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.core.io.Resource;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class FileDownload {

    private String fileName;

    private String mediaType;

    private Resource content;
}
