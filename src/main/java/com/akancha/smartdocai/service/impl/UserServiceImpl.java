package com.akancha.smartdocai.service.impl;

import com.akancha.smartdocai.dto.UserRequest;
import com.akancha.smartdocai.dto.UserResponse;
import com.akancha.smartdocai.entity.User;
import com.akancha.smartdocai.exception.ResourceNotFoundException;
import com.akancha.smartdocai.repository.UserRepository;
import com.akancha.smartdocai.service.UserService;
import com.akancha.smartdocai.service.WorkspaceAccess;
import com.akancha.smartdocai.service.PasswordStorage;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Transactional
public class UserServiceImpl implements UserService {

    private final WorkspaceAccess access;
    private final PasswordStorage passwords;
    private final UserRepository userRepository;

    public UserServiceImpl(UserRepository userRepository, PasswordStorage passwords, WorkspaceAccess access) {
        this.passwords = passwords;
        this.access = access;
        this.userRepository = userRepository;
    }

    // Save User
    @Override
    public UserResponse saveUser(UserRequest request) {

        User user = new User();

        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPassword(passwords.encode(request.getPassword()));
        user.setPasswordHashed(true);
        user.setRole("USER");

        User savedUser = userRepository.save(user);

        return new UserResponse(
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getEmail(),
                "USER"
        );
    }

    // Get All Users
    @Override
    public List<UserResponse> getAllUsers() {

        return List.of(getUserById(access.userId()));
    }

    // Get User By Id
    @Override
    public UserResponse getUserById(Long id) {

        access.requireUser(id);
        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                "USER"
        );
    }

    // Update User
    @Override
    public UserResponse updateUser(Long id, UserRequest request) {

        access.requireUser(id);
        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPassword(passwords.encode(request.getPassword()));
        user.setPasswordHashed(true);

        User updatedUser = userRepository.save(user);

        return new UserResponse(
                updatedUser.getId(),
                updatedUser.getName(),
                updatedUser.getEmail(),
                "USER"
        );
    }

    // Delete User
    @Override
    public void deleteUser(Long id) {

        access.requireUser(id);
        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        userRepository.delete(user);
    }
}
