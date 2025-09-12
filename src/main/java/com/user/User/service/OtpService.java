package com.user.User.service;

import com.user.User.entity.Otp;
import com.user.User.repository.OtpRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Slf4j
public class OtpService {
    private final OtpRepository otpRepository;
    private final EmailService emailService;
    
    @Transactional
    public String generateAndSendOtp(String email) throws Exception {
        // Delete any existing OTP for this email
        otpRepository.deleteByEmail(email);
        
        // Generate new OTP
        String otp = String.format("%06d", new Random().nextInt(1000000));
        
        // Save OTP to database
        Otp otpEntity = new Otp();
        otpEntity.setEmail(email);
        otpEntity.setOtp(otp);
        otpEntity.setExpiresAt(LocalDateTime.now().plusMinutes(10));
        otpEntity.setVerified(false);
        otpRepository.save(otpEntity);
        
        // Send OTP via email
        emailService.sendOtpEmail(email, otp);
        
        return "OTP sent successfully";
    }
    
    @Transactional
    public boolean verifyOtp(String email, String otp) {
        Otp otpEntity = otpRepository.findByEmail(email).orElse(null);
        
        if (otpEntity == null) {
            return false;
        }
        
        // Check if OTP matches and is not expired
        if (otpEntity.getOtp().equals(otp) && 
            otpEntity.getExpiresAt().isAfter(LocalDateTime.now()) && 
            !otpEntity.isVerified()) {
            
            // Mark OTP as verified
            otpRepository.markAsVerified(email);
            return true;
        }
        
        return false;
    }
}
