package com.bank.controller;

import com.bank.dto.request.LoginRequest;
import com.bank.dto.request.RegisterRequest;
import com.bank.dto.response.AuthResponse;
import com.bank.redis.service.TokenBlacklistService;
import com.bank.security.JwtService;
import com.bank.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * AuthController — handles HTTP requests for authentication.
 *
 * @RestController = @Controller + @ResponseBody
 *   Tells Spring: "This class handles HTTP requests and returns JSON"
 *
 * @RequestMapping = all routes in this class start with /api/v1/auth
 *
 * ResponseEntity<T> lets us control both the response body AND the HTTP status code.
 *   HTTP 200 OK          = success (read/update)
 *   HTTP 201 CREATED     = success (new resource created)
 *   HTTP 400 BAD REQUEST = validation error
 *   HTTP 401 UNAUTHORIZED = wrong credentials
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Register and login endpoints")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;                        // Phase 5
    private final TokenBlacklistService tokenBlacklistService;  // Phase 5

    /**
     * POST /api/v1/auth/register
     *
     * @Valid triggers validation of the RegisterRequest object.
     * If any @NotBlank, @Email, @Size rules fail, Spring automatically
     * returns a 400 Bad Request with error details.
     */
    @PostMapping("/register")
    @Operation(summary = "Register a new customer account")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * POST /api/v1/auth/login
     */
    @PostMapping("/login")
    @Operation(summary = "Login with email and password, receive JWT token")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    /**
     * POST /api/v1/auth/logout
     * Phase 5: Blacklists the caller's JWT token in Redis until it expires naturally.
     */
    @PostMapping("/logout")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Logout and revoke the current JWT token (Redis blacklist)")
    public ResponseEntity<Map<String, String>> logout(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            long remainingMs = jwtService.getRemainingExpirationMs(token);
            tokenBlacklistService.blacklistToken(token, remainingMs);
        }
        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }
}
