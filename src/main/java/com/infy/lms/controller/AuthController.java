package com.infy.lms.controller;

import com.infy.lms.dto.AuthRequest;
import com.infy.lms.dto.OTPResponse;
import com.infy.lms.dto.OTPVerificationRequest;
import com.infy.lms.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public ResponseEntity<OTPResponse> register(@RequestBody AuthRequest request) {
        String result = userService.register(
                request.getEmail(),
                request.getPassword(),
                request.getRole()
        );
        return ResponseEntity.ok(new OTPResponse(result, result.contains("successfully")));
    }

    @PostMapping("/verify-email")
    public ResponseEntity<OTPResponse> verifyEmail(@RequestBody OTPVerificationRequest request) {
        String result = userService.verifyEmail(request.getEmail(), request.getOtp());
        return ResponseEntity.ok(new OTPResponse(result, result.contains("successfully")));
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<OTPResponse> resendOTP(@RequestParam String email) {
        String result = userService.resendOTP(email);
        return ResponseEntity.ok(new OTPResponse(result, result.contains("successfully")));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthRequest request) {
        try {
            String token = userService.login(
                    request.getEmail(),
                    request.getPassword()
            );

            if (token.startsWith("Please verify")) {
                return ResponseEntity.badRequest().body(new OTPResponse(token, false));
            }

            return ResponseEntity.ok(token);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(new OTPResponse(e.getMessage(), false));
        }
    }
}