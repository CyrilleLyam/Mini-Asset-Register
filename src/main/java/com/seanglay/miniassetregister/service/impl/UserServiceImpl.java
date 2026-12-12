package com.seanglay.miniassetregister.service.impl;

import com.seanglay.miniassetregister.dto.request.CreateUserRequest;
import com.seanglay.miniassetregister.dto.request.UpdateUserRequest;
import com.seanglay.miniassetregister.dto.response.UserResponse;
import com.seanglay.miniassetregister.exception.ErrorCode;
import com.seanglay.miniassetregister.exception.GenericException;
import com.seanglay.miniassetregister.exception.ResourceNotFoundException;
import com.seanglay.miniassetregister.mapper.UserMapper;
import com.seanglay.miniassetregister.model.AuditAction;
import com.seanglay.miniassetregister.model.Institution;
import com.seanglay.miniassetregister.model.Role;
import com.seanglay.miniassetregister.model.User;
import com.seanglay.miniassetregister.repository.InstitutionRepository;
import com.seanglay.miniassetregister.repository.UserRepository;
import com.seanglay.miniassetregister.service.AuditLogService;
import com.seanglay.miniassetregister.service.UserService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private static final String TABLE = "users";

    private final UserRepository users;
    private final InstitutionRepository institutions;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper mapper;
    private final AuditLogService auditLog;

    @Override
    public UserResponse get(UUID id) {
        return mapper.toResponse(find(id));
    }

    @Override
    public Page<UserResponse> list(Pageable pageable) {
        return users.findAll(pageable).map(mapper::toResponse);
    }

    @Override
    @Transactional
    public UserResponse create(CreateUserRequest request) {
        String email = User.normalizeEmail(request.getEmail());
        if (users.existsByEmail(email)) {
            throw new GenericException(ErrorCode.CONFLICT, "Email is already registered");
        }
        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        assignRole(user, request.getRole(), request.getInstitutionId());
        UserResponse created = mapper.toResponse(users.save(user));
        auditLog.record(AuditAction.CREATE, TABLE, created.getId(), null, created);
        return created;
    }

    @Override
    @Transactional
    public UserResponse update(UUID id, UpdateUserRequest request) {
        User user = find(id);
        boolean staysAdmin = request.getRole() == Role.ADMIN && request.getActive();
        if (user.getRole() == Role.ADMIN && user.isActive() && !staysAdmin
                && users.countByRoleAndActiveTrue(Role.ADMIN) == 1) {
            throw new GenericException(ErrorCode.CONFLICT, "The last active admin can't be disabled or demoted");
        }
        UserResponse before = mapper.toResponse(user);
        user.setName(request.getName().trim());
        user.setActive(request.getActive());
        assignRole(user, request.getRole(), request.getInstitutionId());
        UserResponse after = mapper.toResponse(users.saveAndFlush(user));
        auditLog.record(AuditAction.UPDATE, TABLE, id, before, after);
        return after;
    }

    private void assignRole(User user, Role role, UUID institutionId) {
        if (role.belongsToInstitution() != (institutionId != null)) {
            throw new GenericException(ErrorCode.VALIDATION_FAILED,
                    "institution_id is required for INSTITUTION_OFFICER and must be empty for other roles");
        }
        user.setRole(role);
        user.setInstitution(institutionId == null ? null : findInstitution(institutionId));
    }

    private Institution findInstitution(UUID id) {
        return institutions.findById(id)
                .orElseThrow(() -> new GenericException(ErrorCode.VALIDATION_FAILED, "Institution not found: " + id));
    }

    private User find(UUID id) {
        return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
    }
}
