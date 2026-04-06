package org.socai.blog.service;

import org.socai.blog.dto.mapper.UserMapper;
import org.socai.blog.dto.request.UserLoginRequest;
import org.socai.blog.dto.request.UserRegistrationRequest;
import org.socai.blog.dto.response.AuthResponse;
import org.socai.blog.dto.response.UserResponse;
import org.socai.blog.entity.User;
import org.socai.blog.exception.BadRequestException;
import org.socai.blog.exception.DuplicateResourceException;
import org.socai.blog.repository.UserRepository;
import org.socai.blog.security.JwtUtil;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AuthService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;

    public AuthService(UserRepository userRepository, UserMapper userMapper,
                       PasswordEncoder passwordEncoder, JwtUtil jwtUtil,
                       AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.authenticationManager = authenticationManager;
    }

    public AuthResponse register(UserRegistrationRequest request) {
        // Check if username already exists
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new DuplicateResourceException("User", "username", request.getUsername());
        }

        // Check if email already exists
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("User", "email", request.getEmail());
        }

        // Create new user
        User user = User.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .email(request.getEmail())
                .build();

        User savedUser = userRepository.save(user);

        // Generate JWT token
        String token = jwtUtil.generateToken(savedUser.getUsername());
        UserResponse userResponse = userMapper.toResponse(savedUser);

        return AuthResponse.of(token, jwtUtil.getExpiration(), userResponse);
    }

    public AuthResponse login(UserLoginRequest request) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getUsername(),
                            request.getPassword()
                    )
            );

            User user = userRepository.findByUsername(request.getUsername())
                    .orElseThrow(() -> new BadRequestException("Invalid username or password"));

            // Generate JWT token
            String token = jwtUtil.generateToken(user.getUsername());
            UserResponse userResponse = userMapper.toResponse(user);

            return AuthResponse.of(token, jwtUtil.getExpiration(), userResponse);
        } catch (BadCredentialsException e) {
            throw new BadRequestException("Invalid username or password");
        }
    }
}

