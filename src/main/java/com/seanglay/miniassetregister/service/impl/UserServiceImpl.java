package com.seanglay.miniassetregister.service.impl;

import com.seanglay.miniassetregister.dto.request.CreateUserRequest;
import com.seanglay.miniassetregister.dto.request.UpdateUserRequest;
import com.seanglay.miniassetregister.dto.response.UserResponse;
import com.seanglay.miniassetregister.exception.ErrorCode;
import com.seanglay.miniassetregister.exception.GenericException;
import com.seanglay.miniassetregister.exception.ResourceNotFoundException;
import com.seanglay.miniassetregister.mapper.UserMapper;
import com.seanglay.miniassetregister.model.Institution;
import com.seanglay.miniassetregister.model.Role;
import com.seanglay.miniassetregister.model.User;
import com.seanglay.miniassetregister.repository.InstitutionRepository;
import com.seanglay.miniassetregister.repository.UserRepository;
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

    private final UserRepository users;
    private final InstitutionRepository institutions;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper mapper;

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
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        assignRole(user, request.getRole(), request.getInstitutionId());
        return mapper.toResponse(users.save(user));
    }

    @Override
    @Transactional
    public UserResponse update(UUID id, UpdateUserRequest request) {
        User user = find(id);
        if (user.getRole() == Role.ADMIN && request.getRole() != Role.ADMIN && users.countByRole(Role.ADMIN) == 1) {
            throw new GenericException(ErrorCode.CONFLICT, "The last admin can't be given another role");
        }
        assignRole(user, request.getRole(), request.getInstitutionId());
        return mapper.toResponse(users.saveAndFlush(user));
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
