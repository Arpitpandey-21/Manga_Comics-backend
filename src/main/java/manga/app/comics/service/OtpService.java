package manga.app.comics.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import manga.app.comics.entity.EmailOtpEntity;
import manga.app.comics.repository.EmailOtpRepository;

@Service
public class OtpService {

    private final EmailService emailService;
    private final EmailOtpRepository emailOtpRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public OtpService(EmailService emailService, EmailOtpRepository emailOtpRepository) {
        this.emailService = emailService;
        this.emailOtpRepository = emailOtpRepository;
    }

    // SHA-256 hashing
    public String hashOtp(String otp) {
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            byte[] otpBytes = otp.getBytes(StandardCharsets.UTF_8);
            byte[] hashBytes = messageDigest.digest(otpBytes);
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }

    // Generate 6-digit OTP (100000 to 999999)
    public String generateOtp() {
        int randomNumber = 100000 + secureRandom.nextInt(900000);
        return String.valueOf(randomNumber);
    }

    // Generate, hash, save and email OTP
    @Transactional
    public void saveOtp(String email) {
        String normalizedEmail = email.trim().toLowerCase();
        String otp = generateOtp();
        String hashedOtp = hashOtp(otp);

        EmailOtpEntity emailOtp = new EmailOtpEntity();
        emailOtp.setEmail(normalizedEmail);
        emailOtp.setOtpHash(hashedOtp);
        emailOtp.setExpiryDate(LocalDateTime.now().plusMinutes(5));
        emailOtp.setVerified(false);
        emailOtp.setAttempts(0);

        emailOtpRepository.save(emailOtp);

        emailService.sendSimpleMail(
                normalizedEmail,
                "MangaX Email Verification OTP",
                "Your OTP is: " + otp + ". It is valid for 5 minutes."
        );
    }

    // Verify OTP
    @Transactional
    public boolean verifyOtp(String email, String otp) {
        if (email == null || otp == null) {
            return false;
        }

        Optional<EmailOtpEntity> optionalOtp =
                emailOtpRepository.findTopByEmailOrderByIdDesc(email.trim().toLowerCase());

        if (optionalOtp.isEmpty()) {
            return false;
        }

        EmailOtpEntity emailOtp = optionalOtp.get();

        // Already verified
        if (Boolean.TRUE.equals(emailOtp.getVerified())) {
            return false;
        }

        // Check expiry
        if (emailOtp.getExpiryDate() == null ||
                emailOtp.getExpiryDate().isBefore(LocalDateTime.now())) {
            return false;
        }

        // Maximum five attempts
        if (emailOtp.getAttempts() != null && emailOtp.getAttempts() >= 5) {
            return false;
        }

        String hashedInputOtp = hashOtp(otp);

        // Check OTP
        if (!hashedInputOtp.equals(emailOtp.getOtpHash())) {
            int currentAttempts = emailOtp.getAttempts() == null ? 0 : emailOtp.getAttempts();
            emailOtp.setAttempts(currentAttempts + 1);
            emailOtpRepository.save(emailOtp);
            return false;
        }

        // Mark OTP as verified
        emailOtp.setVerified(true);
        emailOtpRepository.save(emailOtp);

        return true;
    }
}