package com.user.User.service;
import com.user.User.entity.User;
import com.user.User.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import java.util.Optional;
import java.io.IOException;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProfileService {
    private final UserRepository userRepository;
    
    public User getProfileByUserId(Long userId) {
        log.info("Fetching profile for user ID: {}", userId);
        Optional<User> userOptional = userRepository.findById(userId);
        
        if (userOptional.isPresent()) {
            log.info("Profile found for user ID: {}", userId);
            return userOptional.get();
        } else {
            log.warn("Profile not found for user ID: {}", userId);
            return null;
        }
    }
    
    @Transactional
    public User updateProfile(Long userId, User profileData, 
                             MultipartFile profilePhoto, 
                             MultipartFile signature,
                             List<MultipartFile> certificates) {
        log.info("Updating profile for user ID: {}", userId);
        
        // Fetch existing user
        User existingUser = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with ID: " + userId));
        
        // Update profile fields
        existingUser.setDob(profileData.getDob());
        existingUser.setGender(profileData.getGender());
        existingUser.setAddress(profileData.getAddress());
        existingUser.setFatherName(profileData.getFatherName());
        existingUser.setMotherName(profileData.getMotherName());
        existingUser.setLinkedinUrl(profileData.getLinkedinUrl());
        existingUser.setGithubUrl(profileData.getGithubUrl());
        existingUser.setPortfolioUrl(profileData.getPortfolioUrl());
        existingUser.setObjective(profileData.getObjective());
        
        // Handle profile photo upload
        if (profilePhoto != null && !profilePhoto.isEmpty()) {
            try {
                byte[] photoBytes = profilePhoto.getBytes();
                existingUser.setProfilePhoto(photoBytes);
            } catch (IOException e) {
                throw new RuntimeException("Failed to process profile photo", e);
            }
        }
        
        // Handle signature upload
        if (signature != null && !signature.isEmpty()) {
            try {
                byte[] signatureBytes = signature.getBytes();
                existingUser.setSignature(signatureBytes);
            } catch (IOException e) {
                throw new RuntimeException("Failed to process signature", e);
            }
        }
        
        // Handle certificate uploads
        if (certificates != null && !certificates.isEmpty() && profileData.getCertifications() != null) {
            for (int i = 0; i < certificates.size() && i < profileData.getCertifications().size(); i++) {
                MultipartFile certificateFile = certificates.get(i);
                if (certificateFile != null && !certificateFile.isEmpty()) {
                    User.Certification certification = profileData.getCertifications().get(i);
                    try {
                        byte[] certBytes = certificateFile.getBytes();
                        certification.setCertificateFile(certBytes);
                        certification.setCertificateFileName(certificateFile.getOriginalFilename());
                    } catch (IOException e) {
                        throw new RuntimeException("Failed to process certificate file", e);
                    }
                }
            }
        }
        
        // Update collections
        existingUser.setEducation(profileData.getEducation());
        existingUser.setSkills(profileData.getSkills());
        existingUser.setExperience(profileData.getExperience());
        existingUser.setProjects(profileData.getProjects());
        existingUser.setCertifications(profileData.getCertifications());
        existingUser.setAchievements(profileData.getAchievements());
        existingUser.setLanguages(profileData.getLanguages());
        existingUser.setHobbies(profileData.getHobbies());
        existingUser.setReferences(profileData.getReferences());
        
        // Save updated user
        User savedUser = userRepository.save(existingUser);
        log.info("Profile updated successfully for user ID: {}", userId);
        
        return savedUser;
    }
    
    public Optional<User> findById(Long id) {
        return userRepository.findById(id);
    }
}