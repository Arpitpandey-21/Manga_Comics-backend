package manga.app.comics.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import manga.app.comics.dto.LoginRequest;
import manga.app.comics.dto.LoginResponse;
import manga.app.comics.dto.RegistrationRequest;
import manga.app.comics.dto.RegistrationResponse;
import manga.app.comics.entity.UserEntity;
import manga.app.comics.repository.UserRepository;

@Service
public class UserService {

    private static final String PROTECTED_ADMIN_EMAIL = "arpitpandey8317@gmail.com";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService;
    private final JwtService jwtService;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            OtpService otpService,
            JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.otpService = otpService;
        this.jwtService = jwtService;
    }
    public LoginResponse login(LoginRequest loginRequest) {
        String normalizedEmail = loginRequest.getEmail().trim().toLowerCase();
        UserEntity user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));
        if (!user.isEnabled()) {
            throw new IllegalStateException("Please verify your email OTP before logging in");
        }
        if (!passwordEncoder.matches(loginRequest.getPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Invalid email or password");
        }
        String token = jwtService.generateAccessToken(user);
        LoginResponse response = new LoginResponse();
        response.setAccessToken(token);
        response.setTokenType("Bearer");
        response.setEmail(user.getEmail());
        response.setUsername(user.getUsername());
        response.setRole(user.getRole());
        response.setMessage("Login successful");
        return response;
    }

    @Transactional
    public RegistrationResponse registration(RegistrationRequest registrationRequest) {
        String normalizedEmail = registrationRequest.email().trim().toLowerCase();
        String normalizedUsername = registrationRequest.username().trim();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail) ||
                userRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            throw new IllegalArgumentException("Email or username is already registered");
        }

        UserEntity user = new UserEntity();
        user.setUsername(normalizedUsername);
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(registrationRequest.password()));
        user.setRole("ROLE_USER");
        user.setEnabled(false);
        UserEntity savedUser = userRepository.save(user);
        otpService.saveOtp(savedUser.getEmail());
        return new RegistrationResponse(
                savedUser.getUsername(),
                savedUser.getEmail(),
                savedUser.getRole(),
                "Registration successful. OTP sent to your email."
        );
    }

    @Transactional
    public void resendOtp(String email) {
        String normalizedEmail = email.trim().toLowerCase();
        UserEntity user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException("No account found for this email"));
        if (user.isEnabled()) {
            throw new IllegalStateException("This email address is already verified");
        }
        otpService.saveOtp(normalizedEmail);
    }

    @Transactional
    public LoginResponse activateUserAndGenerateToken(String email) {
        String normalizedEmail = email.trim().toLowerCase();
        UserEntity user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException("No account found for this email"));
        user.setEnabled(true);
        UserEntity savedUser = userRepository.save(user);

        LoginResponse response = new LoginResponse();
        response.setAccessToken(jwtService.generateAccessToken(savedUser));
        response.setTokenType("Bearer");
        response.setEmail(savedUser.getEmail());
        response.setUsername(savedUser.getUsername());
        response.setRole(savedUser.getRole());
        response.setMessage("Email verified successfully");
        return response;
    }

    @Transactional
    public LoginResponse becomeCreator(String email) {
        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        String normalizedEmail = email.trim().toLowerCase();
        UserEntity user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        boolean isProtectedAdmin = "ROLE_ADMIN".equalsIgnoreCase(user.getRole())
                || PROTECTED_ADMIN_EMAIL.equalsIgnoreCase(user.getEmail());

        if (!isProtectedAdmin && !"ROLE_CREATOR".equalsIgnoreCase(user.getRole())) {
            user.setRole("ROLE_CREATOR");
            user = userRepository.save(user);
        }

        LoginResponse response = new LoginResponse();
        response.setAccessToken(jwtService.generateAccessToken(user));
        response.setTokenType("Bearer");
        response.setEmail(user.getEmail());
        response.setUsername(user.getUsername());
        response.setRole(user.getRole());
        response.setMessage(isProtectedAdmin
                ? "Admin role preserved for Creator Studio access"
                : "Creator account activated");
        return response;
    }
}