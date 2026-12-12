package com.seanglay.miniassetregister.dto.request;

import com.seanglay.miniassetregister.model.Role;
import jakarta.validation.constraints.NotNull;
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

    @NotNull
    private Role role;

    private UUID institutionId;
}
