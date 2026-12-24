package com.crystal_global.longevity.user;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.crystal_global.longevity.common.exception.ConflictException;
import com.crystal_global.longevity.common.exception.NotFoundException;
import com.crystal_global.longevity.user.dto.CreateUserRequest;
import com.crystal_global.longevity.user.dto.UserResponse;

@Service
public class UserService {

    private final UserRepository userRepository;

    // Constructor injection: Spring sees this constructor and passes in the
    // repository.
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        if (userRepository.existsByPhoneNumber(request.phoneNumber())) {
            throw new ConflictException("A user with this phone number already exists");
        }
        User user = new User(
                request.phoneNumber(),
                request.fullName(),
                request.email(),
                request.dateOfBirth(),
                Role.PATIENT // people who sign up are always patients
        );
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public UserResponse getById(UUID id) {
        return userRepository.findById(id)
                .map(UserResponse::from)
                .orElseThrow(() -> new NotFoundException("User not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> list() {
        return userRepository.findAll().stream()
                .map(UserResponse::from)
                .toList();
    }
}
