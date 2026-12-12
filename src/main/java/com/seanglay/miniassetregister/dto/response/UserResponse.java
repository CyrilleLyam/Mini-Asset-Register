package com.seanglay.miniassetregister.dto.response;

import com.seanglay.miniassetregister.model.Role;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {

    private UUID id;

    private String name;

    private String email;

    private Role role;

    private UUID institutionId;

    private boolean active;

    private Instant createdAt;

    private Instant updatedAt;
}
