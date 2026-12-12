package com.seanglay.miniassetregister.repository;

import com.seanglay.miniassetregister.model.Role;
import com.seanglay.miniassetregister.model.User;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.history.RevisionRepository;

public interface UserRepository extends JpaRepository<User, UUID>, RevisionRepository<User, UUID, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByRole(Role role);

    long countByRoleAndActiveTrue(Role role);
}
