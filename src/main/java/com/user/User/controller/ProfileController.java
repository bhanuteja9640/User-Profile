package com.user.User.controller;
import com.user.User.entity.User;
import com.user.User.service.ProfileService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;

@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
@Slf4j
public class ProfileController {
    private final ProfileService profileService;
    private final ObjectMapper objectMapper;
    
    @GetMapping("/{userId}")
    public ResponseEntity<Map<String, Object>> getProfile(@PathVariable Long userId) {
        try {
            log.info("Fetching profile for user ID: {}", userId);
            User user = profileService.getProfileByUserId(userId);
            
            if (user == null) {
                log.warn("Profile not found for user ID: {}", userId);
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("success", false, "message", "Profile not found"));
            }
            
            // Create a response map that will hold the profile data
            Map<String, Object> responseMap = new HashMap<>();
            
            // Copy all basic fields
            responseMap.put("id", user.getId());
            responseMap.put("firstName", user.getFirstName());
            responseMap.put("lastName", user.getLastName());
            responseMap.put("email", user.getEmail());
            responseMap.put("countryCode", user.getCountryCode());
            responseMap.put("mobile", user.getMobile());
            responseMap.put("dob", user.getDob());
            responseMap.put("gender", user.getGender());
            responseMap.put("address", user.getAddress());
            responseMap.put("fatherName", user.getFatherName());
            responseMap.put("motherName", user.getMotherName());
            responseMap.put("linkedinUrl", user.getLinkedinUrl());
            responseMap.put("githubUrl", user.getGithubUrl());
            responseMap.put("portfolioUrl", user.getPortfolioUrl());
            responseMap.put("objective", user.getObjective());
            
            // Set profile photo as binary data (will be converted to blob URL in frontend)
            responseMap.put("profilePhoto", user.getProfilePhoto() != null ? "has_photo" : null);
            
            // Set signature as binary data (will be converted to blob URL in frontend)
            responseMap.put("signature", user.getSignature() != null ? "has_signature" : null);
            
            // Convert collections
            responseMap.put("education", user.getEducation());
            responseMap.put("skills", user.getSkills());
            responseMap.put("experience", user.getExperience());
            responseMap.put("projects", user.getProjects());
            responseMap.put("achievements", user.getAchievements());
            responseMap.put("languages", user.getLanguages());
            responseMap.put("hobbies", user.getHobbies());
            responseMap.put("references", user.getReferences());
            
            // Process certifications with binary files
            if (user.getCertifications() != null) {
                List<Map<String, Object>> certList = new ArrayList<>();
                for (User.Certification cert : user.getCertifications()) {
                    Map<String, Object> certMap = new HashMap<>();
                    certMap.put("certificateName", cert.getCertificateName());
                    certMap.put("issuingOrganization", cert.getIssuingOrganization());
                    certMap.put("issueDate", cert.getIssueDate());
                    certMap.put("certificateLink", cert.getCertificateLink());
                    certMap.put("certificateFileName", cert.getCertificateFileName());
                    
                    // Mark certificate file as binary data
                    certMap.put("certificateFile", cert.getCertificateFile() != null ? "has_file" : null);
                    certList.add(certMap);
                }
                responseMap.put("certifications", certList);
            } else {
                responseMap.put("certifications", new ArrayList<>());
            }
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Profile retrieved successfully");
            response.put("profile", responseMap);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error fetching profile for user ID: {}", userId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", "Error retrieving profile: " + e.getMessage()));
        }
    }
    
    @PutMapping(value = "/{userId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> updateProfile(
            @PathVariable Long userId,
            @RequestPart("profile") String profileJson,
            @RequestPart(value = "profilePhoto", required = false) MultipartFile profilePhoto,
            @RequestPart(value = "signature", required = false) MultipartFile signature,
            @RequestPart(value = "certificates", required = false) List<MultipartFile> certificates) {
        try {
            log.info("Updating profile for user ID: {}", userId);
            
            // Parse the profile JSON
            JsonNode profileNode = objectMapper.readTree(profileJson);
            
            // Remove file fields from JSON to avoid deserialization issues
            if (profileNode.has("profilePhoto")) {
                ((ObjectNode) profileNode).remove("profilePhoto");
            }
            
            if (profileNode.has("signature")) {
                ((ObjectNode) profileNode).remove("signature");
            }
            
            // Remove certificate files from JSON
            if (profileNode.has("certifications")) {
                ArrayNode certificationsNode = (ArrayNode) profileNode.get("certifications");
                for (JsonNode certNode : certificationsNode) {
                    if (certNode.has("certificate_file")) {
                        ((ObjectNode) certNode).remove("certificate_file");
                    }
                }
            }
            
            // Convert back to User object
            User profileData = objectMapper.treeToValue(profileNode, User.class);
            
            User updatedUser = profileService.updateProfile(userId, profileData, profilePhoto, signature, certificates);
            
            log.info("Profile updated successfully for user ID: {}", userId);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Profile updated successfully",
                "profile", updatedUser
            ));
        } catch (Exception e) {
            log.error("Error updating profile for user ID: {}", userId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", "Error updating profile: " + e.getMessage()));
        }
    }
    
    @GetMapping("/photo/{userId}")
    public ResponseEntity<byte[]> getProfilePhoto(@PathVariable Long userId) {
        try {
            User user = profileService.getProfileByUserId(userId);
            if (user == null || user.getProfilePhoto() == null) {
                return ResponseEntity.notFound().build();
            }
            
            return ResponseEntity.ok()
                    .contentType(MediaType.IMAGE_JPEG)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"profile-photo.jpg\"")
                    .body(user.getProfilePhoto());
        } catch (Exception e) {
            log.error("Error loading profile photo for user ID: {}", userId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    @GetMapping("/signature/{userId}")
    public ResponseEntity<byte[]> getSignature(@PathVariable Long userId) {
        try {
            User user = profileService.getProfileByUserId(userId);
            if (user == null || user.getSignature() == null) {
                return ResponseEntity.notFound().build();
            }
            
            return ResponseEntity.ok()
                    .contentType(MediaType.IMAGE_JPEG)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"signature.jpg\"")
                    .body(user.getSignature());
        } catch (Exception e) {
            log.error("Error loading signature for user ID: {}", userId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    @GetMapping("/certificate/{userId}/{certificationIndex}")
    public ResponseEntity<byte[]> getCertificate(@PathVariable Long userId, @PathVariable int certificationIndex) {
        try {
            User user = profileService.getProfileByUserId(userId);
            if (user == null || user.getCertifications() == null || 
                certificationIndex < 0 || certificationIndex >= user.getCertifications().size()) {
                return ResponseEntity.notFound().build();
            }
            
            User.Certification certification = user.getCertifications().get(certificationIndex);
            if (certification.getCertificateFile() == null) {
                return ResponseEntity.notFound().build();
            }
            
            // Determine content type based on file name
            String fileName = certification.getCertificateFileName();
            String contentType = determineContentType(fileName);
            
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION, 
                            "attachment; filename=\"" + fileName + "\"")
                    .body(certification.getCertificateFile());
        } catch (Exception e) {
            log.error("Error loading certificate for user ID: {}, certification index: {}", userId, certificationIndex, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    private String determineContentType(String fileName) {
        if (fileName == null) return "application/octet-stream";
        
        String extension = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
        switch (extension) {
            case "pdf":
                return "application/pdf";
            case "jpg":
            case "jpeg":
                return "image/jpeg";
            case "png":
                return "image/png";
            case "gif":
                return "image/gif";
            case "doc":
                return "application/msword";
            case "docx":
                return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            default:
                return "application/octet-stream";
        }
    }
}