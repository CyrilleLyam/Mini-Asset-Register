package com.seanglay.miniassetregister.dto.request;

import com.seanglay.miniassetregister.model.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UpdateUserRequest {

    @NotBlank
    @Size(max = 255)
    private String name;

    @NotNull
    private Role role;

    private UUID institutionId;

    @NotNull
    private Boolean active;
}
