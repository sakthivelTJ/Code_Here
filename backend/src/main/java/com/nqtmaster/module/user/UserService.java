package com.nqtmaster.module.user;

import com.nqtmaster.common.exception.ResourceNotFoundException;
import com.nqtmaster.module.user.dto.UpdateProfileRequest;
import com.nqtmaster.module.user.dto.UserResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;

    public UserService(UserRepository userRepository, UserProfileRepository userProfileRepository) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String email) {
        User user = findByEmailOrThrow(email);
        UserProfile profile = userProfileRepository.findByUserId(user.getId()).orElse(null);
        return UserResponse.from(user, profile);
    }

    @Transactional
    public UserResponse updateProfile(String email, UpdateProfileRequest request) {
        User user = findByEmailOrThrow(email);
        if (request.fullName() != null && !request.fullName().isBlank()) {
            user.setFullName(request.fullName().trim());
        }

        UserProfile profile = userProfileRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    UserProfile p = new UserProfile();
                    p.setUser(user);
                    return p;
                });

        if (request.targetRole() != null) {
            profile.setTargetRole(request.targetRole().trim());
        }
        if (request.college() != null) {
            profile.setCollege(request.college().trim());
        }
        if (request.graduationYear() != null) {
            profile.setGraduationYear(request.graduationYear());
        }
        if (request.preferredLanguage() != null && !request.preferredLanguage().isBlank()) {
            profile.setPreferredLanguage(request.preferredLanguage().trim());
        }

        userRepository.save(user);
        UserProfile savedProfile = userProfileRepository.save(profile);
        return UserResponse.from(user, savedProfile);
    }

    private User findByEmailOrThrow(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));
    }
}
