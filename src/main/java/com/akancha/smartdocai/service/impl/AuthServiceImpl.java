package com.akancha.smartdocai.service.impl;

import com.akancha.smartdocai.dto.LoginRequest;
import com.akancha.smartdocai.dto.LoginResponse;
import com.akancha.smartdocai.entity.User;
import com.akancha.smartdocai.exception.InvalidCredentialsException;
import com.akancha.smartdocai.repository.UserRepository;
import com.akancha.smartdocai.service.AuthService;
import com.akancha.smartdocai.service.PasswordStorage;
import com.akancha.smartdocai.service.WorkspaceAccess;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository users;
    private final WorkspaceAccess access;
    private final PasswordStorage passwords;
    private final String dummyHash;

    public AuthServiceImpl(UserRepository users, WorkspaceAccess access, PasswordStorage passwords) {
        this.users = users;
        this.access = access;
        this.passwords = passwords;
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        User user = users.findByEmail(request.getEmail())
                .filter(candidate -> Boolean.TRUE.equals(candidate.getPasswordHashed()) && candidate.getPassword() != null)
                .orElse(null);

        String password = request.getPassword();
        String stored = user == null ? dummyHash : user.getPassword();
        boolean matches = passwords.matches(password, stored);
        if (user == null || !matches) {
            throw new InvalidCredentialsException("Invalid email or password");
        }
        return profile(user);
    }

    @Override
    public LoginResponse currentUser() {
        return users.findById(access.userId()).map(this::profile)
                .orElseThrow(() -> new InvalidCredentialsException("Session expired"));
    }

    private LoginResponse profile(User user) {
        return new LoginResponse(user.getId(), user.getName(), user.getEmail(), "USER");
    }
}
