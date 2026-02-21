package com.infy.lms.service;

import com.infy.lms.dto.RoleName;
import com.infy.lms.entity.*;
import com.infy.lms.repository.*;
import com.infy.lms.security.JwtUtil;
import lombok.extern.log4j.Log4j2;
import org.springframework.security.authentication.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.Collections;

@Service
@Log4j2
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final EmailService emailService;

    public UserService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtUtil jwtUtil,
                       EmailService emailService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
        this.emailService = emailService;
    }

    /**
     * Register user and send OTP for email verification
     */
    public String register(String email, String password, String role) {

        if (userRepository.existsByEmail(email)) {
            return "Email already exists";
        }

        User user = new User();
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setIsEmailVerified(false);

        RoleName roleEnum = RoleName.valueOf(role.toUpperCase());
        Role roleEntity = roleRepository.findByName(roleEnum);

        user.setRoles(Collections.singleton(roleEntity));

        userRepository.save(user);

        // Send OTP for email verification
        try {
            emailService.sendOTP(email);
            log.info("OTP sent to email: {}", email);
            return "User registered successfully. Please verify your email with the OTP sent to " + email;
        } catch (Exception e) {
            log.error("Failed to send OTP during registration for email: {}", email, e);
            // Return success but notify user to resend OTP
            return "User registered but failed to send OTP. Please try to resend OTP.";
        }
    }

    /**
     * Verify OTP and activate user account
     */
    public String verifyEmail(String email, String otp) {
        try {
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            if (user.getIsEmailVerified()) {
                return "Email is already verified";
            }

            // Verify OTP
            boolean isValidOTP = emailService.verifyOTP(email, otp);

            if (!isValidOTP) {
                emailService.incrementAttemptCount(email);
                log.warn("Invalid OTP attempt for email: {}", email);
                return "Invalid or expired OTP";
            }

            // Mark email as verified
            user.setIsEmailVerified(true);
            userRepository.save(user);

            log.info("Email verified successfully for: {}", email);
            return "Email verified successfully. You can now login.";
        } catch (Exception e) {
            log.error("Error verifying email for: {}", email, e);
            return "Error during email verification: " + e.getMessage();
        }
    }

    /**
     * Resend OTP
     */
    public String resendOTP(String email) {
        try {
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            if (user.getIsEmailVerified()) {
                return "Email is already verified";
            }

            emailService.sendOTP(email);
            log.info("OTP resent to email: {}", email);
            return "OTP resent successfully to " + email;
        } catch (Exception e) {
            log.error("Failed to resend OTP for email: {}", email, e);
            return "Failed to resend OTP: " + e.getMessage();
        }
    }

    public String login(String email, String password) {

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, password)
        );

        User user = userRepository.findByEmail(email).get();

        // Check if email is verified
        if (!user.getIsEmailVerified()) {
            log.warn("Login attempt with unverified email: {}", email);
            return "Please verify your email first before logging in";
        }

        String role = user.getRoles()
                .iterator()
                .next()
                .getName()
                .name();

        return jwtUtil.generateToken(email, role);
    }
}