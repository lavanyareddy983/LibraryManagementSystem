package com.infy.lms.service;

import com.infy.lms.entity.EmailOTP;
import com.infy.lms.repository.EmailOTPRepository;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.Random;

@Service
@Log4j2
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private EmailOTPRepository emailOTPRepository;

    private static final int OTP_LENGTH = 6;
    private static final int OTP_VALIDITY_MINUTES = 10;
    private static final int MAX_ATTEMPTS = 5;

    /**
     * Generate and send OTP to email
     */
    public void sendOTP(String email) {
        try {
            // Generate OTP
            String otp = generateOTP();

            // Create OTP record
            EmailOTP emailOTP = new EmailOTP();
            emailOTP.setEmail(email);
            emailOTP.setOtp(otp);
            emailOTP.setCreatedAt(LocalDateTime.now());
            emailOTP.setExpiresAt(LocalDateTime.now().plusMinutes(OTP_VALIDITY_MINUTES));
            emailOTP.setIsUsed(false);
            emailOTP.setAttemptCount(0);

            emailOTPRepository.save(emailOTP);
            log.info("OTP generated and saved for email: {}", email);

            // Send email
            sendEmailWithOTP(email, otp);

            log.info("OTP sent successfully to email: {}", email);
        } catch (Exception e) {
            log.error("Failed to send OTP to email: {}", email, e);
            throw new RuntimeException("Failed to send OTP: " + e.getMessage());
        }
    }

    /**
     * Verify OTP
     */
    public boolean verifyOTP(String email, String otp) {
        try {
            var emailOTPOptional = emailOTPRepository.findByEmailAndOtpAndIsUsedFalse(email, otp);

            if (emailOTPOptional.isEmpty()) {
                log.warn("Invalid OTP attempt for email: {}", email);
                return false;
            }

            EmailOTP emailOTP = emailOTPOptional.get();

            // Check if expired
            if (emailOTP.isExpired()) {
                log.warn("Expired OTP attempt for email: {}", email);
                return false;
            }

            // Check attempts
            if (emailOTP.getAttemptCount() >= MAX_ATTEMPTS) {
                log.warn("Max OTP attempts exceeded for email: {}", email);
                return false;
            }

            // Mark as used
            emailOTP.setIsUsed(true);
            emailOTPRepository.save(emailOTP);

            log.info("OTP verified successfully for email: {}", email);
            return true;
        } catch (Exception e) {
            log.error("Error verifying OTP for email: {}", email, e);
            return false;
        }
    }

    /**
     * Generate random 6-digit OTP
     */
    private String generateOTP() {
        Random random = new Random();
        int otp = 100000 + random.nextInt(900000);
        return String.valueOf(otp);
    }

    /**
     * Send email with OTP
     */
    private void sendEmailWithOTP(String email, String otp) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(email);
            message.setSubject("Email Verification - OTP");
            message.setText(buildEmailBody(otp));
            message.setFrom("lavanyareddygade25@gmail.com");

            // Send email
            mailSender.send(message);
            log.info("✅ Email sent successfully to: {}", email);

        } catch (Exception e) {
            log.error("❌ Failed to send email to: {}. Error: {}", email, e.getMessage());
            log.error("Exception Type: {}", e.getClass().getName());

            // Print full stack trace for debugging
            log.debug("Full error details:", e);

            // Log the OTP anyway for development/testing
            String savedOTP = getLastOTPForEmail(email);
            log.info("📧 OTP saved to database for {}: {}", email, savedOTP);
            log.info("⚠️ Email delivery failed, but OTP is available in database");
            log.info("💡 For testing: Use OTP {} to verify email", savedOTP);

            // Re-throw to let calling code know it failed
            throw new RuntimeException("Email sending failed: " + e.getMessage());
        }
    }

    /**
     * Get last OTP for email (for development/debugging)
     */
    private String getLastOTPForEmail(String email) {
        try {
            var otp = emailOTPRepository.findByEmailOrderByCreatedAtDesc(email);
            return otp.map(EmailOTP::getOtp).orElse("NOT FOUND");
        } catch (Exception e) {
            return "ERROR";
        }
    }

    /**
     * Build email body with OTP
     */
    private String buildEmailBody(String otp) {
        return "Hello,\n\n" +
                "Your OTP for email verification is: " + otp + "\n\n" +
                "This OTP is valid for 10 minutes.\n" +
                "Do not share this OTP with anyone.\n\n" +
                "If you didn't request this OTP, please ignore this email.\n\n" +
                "Best regards,\n" +
                "Library Management System Team";
    }

    /**
     * Increment attempt count
     */
    public void incrementAttemptCount(String email) {
        var emailOTPOptional = emailOTPRepository.findByEmailOrderByCreatedAtDesc(email);
        if (emailOTPOptional.isPresent()) {
            EmailOTP emailOTP = emailOTPOptional.get();
            emailOTP.setAttemptCount(emailOTP.getAttemptCount() + 1);
            emailOTPRepository.save(emailOTP);
        }
    }
}

