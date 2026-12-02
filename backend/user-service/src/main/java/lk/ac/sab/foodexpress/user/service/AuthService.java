package lk.ac.sab.foodexpress.user.service;

import lk.ac.sab.foodexpress.common.security.UserRole;
import lk.ac.sab.foodexpress.common.web.AccessDeniedException;
import lk.ac.sab.foodexpress.common.web.BusinessRuleException;
import lk.ac.sab.foodexpress.user.domain.User;
import lk.ac.sab.foodexpress.user.domain.UserRepository;
import lk.ac.sab.foodexpress.user.dto.AuthResponse;
import lk.ac.sab.foodexpress.user.dto.LoginRequest;
import lk.ac.sab.foodexpress.user.dto.RegisterRequest;
import lk.ac.sab.foodexpress.user.dto.UserResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registration and login. */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // An administrator account can only be created by seeding, never by self-registration.
        if (request.role() == UserRole.ADMIN) {
            throw new AccessDeniedException("Administrator accounts cannot be created through registration");
        }

        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new BusinessRuleException("An account already exists for " + email);
        }

        User user = new User(
                request.fullName().trim(),
                email,
                passwordEncoder.encode(request.password()),
                request.phone(),
                request.address(),
                request.role());

        User saved = users.save(user);
        log.info("Registered new {} account: {} (id={})", saved.getRole(), saved.getEmail(), saved.getId());

        return AuthResponse.bearer(
                jwtService.issueToken(saved), jwtService.getValiditySeconds(), UserResponse.from(saved));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        // The same message is returned for an unknown email and for a wrong password, so
        // the endpoint cannot be used to discover which addresses are registered.
        User user = users.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new AccessDeniedException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            log.warn("Failed login attempt for {}", request.email());
            throw new AccessDeniedException("Invalid email or password");
        }

        if (!user.isActive()) {
            throw new AccessDeniedException("This account has been deactivated. Please contact support.");
        }

        log.info("Login successful for {} ({})", user.getEmail(), user.getRole());
        return AuthResponse.bearer(
                jwtService.issueToken(user), jwtService.getValiditySeconds(), UserResponse.from(user));
    }
}
