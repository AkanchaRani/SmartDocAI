package com.akancha.smartdocai.controller;

import com.akancha.smartdocai.dto.LoginRequest;
import com.akancha.smartdocai.dto.LoginResponse;
import com.akancha.smartdocai.response.ApiResponse;
import com.akancha.smartdocai.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final HttpSessionSecurityContextRepository sessions;
    private final CsrfAuthenticationStrategy csrfStrategy;
    private final ChangeSessionIdAuthenticationStrategy sessionStrategy = new ChangeSessionIdAuthenticationStrategy();

    public AuthController(AuthService authService, HttpSessionSecurityContextRepository sessions,
                          HttpSessionCsrfTokenRepository csrfTokens) {
        this.authService = authService;
        this.sessions = sessions;
        this.csrfStrategy = new CsrfAuthenticationStrategy(csrfTokens);
    }

    @GetMapping("/csrf")
    public CsrfToken csrf(CsrfToken token) {
        return token;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request,
                                            HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        LoginResponse user = authService.login(request);
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                user.getId(), null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
        sessionStrategy.onAuthentication(authentication, httpRequest, httpResponse);
        csrfStrategy.onAuthentication(authentication, httpRequest, httpResponse);

        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        sessions.saveContext(context, httpRequest, httpResponse);
        return new ApiResponse<>(true, "Login successful", user);
    }

    @GetMapping("/session")
    public ApiResponse<LoginResponse> session() {
        return new ApiResponse<>(true, "Session active", authService.currentUser());
    }
}
