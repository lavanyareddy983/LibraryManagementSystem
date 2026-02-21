package com.infy.lms.repository;

import com.infy.lms.entity.EmailOTP;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface EmailOTPRepository extends JpaRepository<EmailOTP, Long> {
    Optional<EmailOTP> findByEmailAndOtpAndIsUsedFalse(String email, String otp);
    Optional<EmailOTP> findByEmailOrderByCreatedAtDesc(String email);
}

