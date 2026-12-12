package com.seanglay.miniassetregister.export;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Sheet {

    private String name;

    private List<String> headers;

    private List<List<Object>> rows;
}
