package manga.app.comics.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import manga.app.comics.dto.LoginRequest;
import manga.app.comics.dto.LoginResponse;
import manga.app.comics.dto.OtpResendRequest;
import manga.app.comics.dto.OtpVerifyRequest;
import manga.app.comics.dto.RegistrationRequest;
import manga.app.comics.dto.RegistrationResponse;
import manga.app.comics.service.OtpService;
import manga.app.comics.service.UserService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final OtpService otpService;
    private final UserService userService;

public AuthController(OtpService otpService, UserService userService) {
        this.otpService = otpService;
        this.userService = userService;
    }

    @PostMapping("/v1/login")
    public ResponseEntity<LoginResponse> login(@RequestBody @Valid LoginRequest loginRequest) {
        return ResponseEntity.ok(userService.login(loginRequest));
    }

    @PostMapping("/v1/registration")
    public ResponseEntity<RegistrationResponse> registration(
            @RequestBody @Valid RegistrationRequest registrationRequest) {
        return ResponseEntity.ok(userService.registration(registrationRequest));
    }

    @PostMapping("/v1/verify-otp")
    public ResponseEntity<LoginResponse> verifyOtp(@RequestBody @Valid OtpVerifyRequest request) {
        if (!otpService.verifyOtp(request.email(), request.otp())) {
            throw new IllegalArgumentException("Invalid or expired OTP");
        }
        return ResponseEntity.ok(userService.activateUserAndGenerateToken(request.email()));
    }

    @PostMapping("/v1/resend-otp")
    public ResponseEntity<String> resendOtp(@RequestBody @Valid OtpResendRequest request) {
        userService.resendOtp(request.email());
        return ResponseEntity.ok("A new OTP has been sent to your email");
    }

}