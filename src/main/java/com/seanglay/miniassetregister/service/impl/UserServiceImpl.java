package com.seanglay.miniassetregister.service.impl;

import com.seanglay.miniassetregister.dto.response.UserResponse;
import com.seanglay.miniassetregister.exception.ResourceNotFoundException;
import com.seanglay.miniassetregister.mapper.UserMapper;
import com.seanglay.miniassetregister.repository.UserRepository;
import com.seanglay.miniassetregister.service.UserService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private final UserRepository repository;
    private final UserMapper mapper;

    @Override
    public UserResponse get(UUID id) {
        return repository.findById(id)
                .map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }
}
