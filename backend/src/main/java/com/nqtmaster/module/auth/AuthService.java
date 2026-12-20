package com.nqtmaster.module.auth;

import com.nqtmaster.common.exception.ApiException;
import com.nqtmaster.common.exception.DuplicateResourceException;
import com.nqtmaster.module.auth.dto.AuthResponse;
import com.nqtmaster.module.auth.dto.LoginRequest;
import com.nqtmaster.module.auth.dto.RefreshTokenRequest;
import com.nqtmaster.module.auth.dto.RegisterRequest;
import com.nqtmaster.module.user.*;
import com.nqtmaster.module.user.dto.UserResponse;
import com.nqtmaster.security.CustomUserDetailsService;
import com.nqtmaster.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserProfileRepository userProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final CustomUserDetailsService userDetailsService;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            UserProfileRepository userProfileRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            CustomUserDetailsService userDetailsService,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userProfileRepository = userProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email already exists.");
        }

        Role candidateRole = roleRepository.findByName(RoleName.ROLE_CANDIDATE)
                .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Default role not initialized."));

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(candidateRole);
        user.setEnabled(true);

        UserProfile profile = new UserProfile();
        profile.setTargetRole("TCS NQT Candidate");
        if (request.college() != null && !request.college().isBlank()) {
            profile.setCollege(request.college().trim());
        }
        profile.setGraduationYear(request.graduationYear());
        profile.setPreferredLanguage("JAVA_21");
        user.setProfile(profile);

        User savedUser = userRepository.save(user);
        UserDetails userDetails = userDetailsService.loadUserByUsername(savedUser.getEmail());

        String accessToken = jwtService.generateAccessToken(userDetails, savedUser.getRole().getName().name());
        String refreshToken = jwtService.generateRefreshToken(userDetails);

        return new AuthResponse(
                accessToken,
                refreshToken,
                "Bearer",
                jwtService.getAccessExpirationSeconds(),
                UserResponse.from(savedUser, savedUser.getProfile())
        );
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
        );

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password."));
        UserProfile profile = userProfileRepository.findByUserId(user.getId()).orElse(null);
        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());

        String accessToken = jwtService.generateAccessToken(userDetails, user.getRole().getName().name());
        String refreshToken = jwtService.generateRefreshToken(userDetails);

        return new AuthResponse(
                accessToken,
                refreshToken,
                "Bearer",
                jwtService.getAccessExpirationSeconds(),
                UserResponse.from(user, profile)
        );
    }

    @Transactional(readOnly = true)
    public AuthResponse refresh(RefreshTokenRequest request) {
        String token = request.refreshToken().trim();
        String email;
        try {
            if (!"refresh".equals(jwtService.extractTokenType(token))) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid refresh token.");
            }
            email = jwtService.extractUsername(token);
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid or expired refresh token.");
        }

        UserDetails userDetails = userDetailsService.loadUserByUsername(email);
        if (!jwtService.isTokenValid(token, userDetails)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token has expired.");
        }

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found."));
        UserProfile profile = userProfileRepository.findByUserId(user.getId()).orElse(null);

        String newAccessToken = jwtService.generateAccessToken(userDetails, user.getRole().getName().name());
        String newRefreshToken = jwtService.generateRefreshToken(userDetails);

        return new AuthResponse(
                newAccessToken,
                newRefreshToken,
                "Bearer",
                jwtService.getAccessExpirationSeconds(),
                UserResponse.from(user, profile)
        );
    }
}
