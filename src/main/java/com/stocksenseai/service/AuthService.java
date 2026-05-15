package com.stocksenseai.service;

import com.stocksenseai.dto.AuthResponse;
import com.stocksenseai.dto.LoginRequest;
import com.stocksenseai.dto.RegisterRequest;
import com.stocksenseai.dto.UserResponse;
import com.stocksenseai.exception.AuthException;
import com.stocksenseai.model.AppUser;
import com.stocksenseai.repository.UserRepository;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private static final Pattern BASIC_EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthResponse register(RegisterRequest request) {
        if (request == null) {
            throw new AuthException("Name, email, and password are required.", HttpStatus.BAD_REQUEST);
        }

        String name = clean(request.getName());
        String email = normalizeEmail(request.getEmail());
        String password = request.getPassword();

        validateName(name);
        validateEmail(email);
        validatePassword(password);

        if (userRepository.existsByEmail(email)) {
            throw new AuthException("Email is already registered.", HttpStatus.CONFLICT);
        }

        AppUser user = new AppUser(name, email, passwordEncoder.encode(password));
        AppUser savedUser = userRepository.save(user);
        String token = jwtService.generateToken(savedUser.getEmail());

        return new AuthResponse(token, toUserResponse(savedUser), "Registration successful");
    }

    public AuthResponse login(LoginRequest request) {
        if (request == null) {
            throw new AuthException("Email and password are required.", HttpStatus.BAD_REQUEST);
        }

        String email = normalizeEmail(request.getEmail());
        String password = request.getPassword();

        validateEmail(email);
        if (isBlank(password)) {
            throw new AuthException("Password is required.", HttpStatus.BAD_REQUEST);
        }

        AppUser user = userRepository.findByEmail(email)
                .orElseThrow(() -> new AuthException("Invalid email or password.", HttpStatus.UNAUTHORIZED));

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new AuthException("Invalid email or password.", HttpStatus.UNAUTHORIZED);
        }

        String token = jwtService.generateToken(user.getEmail());
        return new AuthResponse(token, toUserResponse(user), "Login successful");
    }

    public UserResponse getCurrentUser(String email) {
        String normalizedEmail = normalizeEmail(email);
        AppUser user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new AuthException("User not found.", HttpStatus.NOT_FOUND));

        return toUserResponse(user);
    }

    public UserResponse toUserResponse(AppUser user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getCreatedAt());
    }

    private void validateName(String name) {
        if (isBlank(name)) {
            throw new AuthException("Name is required.", HttpStatus.BAD_REQUEST);
        }
    }

    private void validateEmail(String email) {
        if (isBlank(email)) {
            throw new AuthException("Email is required.", HttpStatus.BAD_REQUEST);
        }
        if (!BASIC_EMAIL_PATTERN.matcher(email).matches()) {
            throw new AuthException("Please enter a valid email address.", HttpStatus.BAD_REQUEST);
        }
    }

    private void validatePassword(String password) {
        if (isBlank(password)) {
            throw new AuthException("Password is required.", HttpStatus.BAD_REQUEST);
        }
        if (password.length() < 6) {
            throw new AuthException("Password must be at least 6 characters long.", HttpStatus.BAD_REQUEST);
        }
    }

    private String normalizeEmail(String email) {
        return clean(email).toLowerCase();
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
