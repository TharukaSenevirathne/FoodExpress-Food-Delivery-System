package lk.ac.sab.foodexpress.user.service;

import lk.ac.sab.foodexpress.common.security.CallerContext;
import lk.ac.sab.foodexpress.common.security.UserRole;
import lk.ac.sab.foodexpress.common.web.AccessDeniedException;
import lk.ac.sab.foodexpress.common.web.ResourceNotFoundException;
import lk.ac.sab.foodexpress.user.domain.User;
import lk.ac.sab.foodexpress.user.domain.UserRepository;
import lk.ac.sab.foodexpress.user.dto.ChangePasswordRequest;
import lk.ac.sab.foodexpress.user.dto.UpdateProfileRequest;
import lk.ac.sab.foodexpress.user.dto.UserResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Profile reads and updates, plus the user list used by the admin dashboard. */
@Service
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAll(UserRole role) {
        List<User> found = (role == null) ? users.findAll() : users.findByRole(role);
        return found.stream().map(UserResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        return UserResponse.from(require(id));
    }

    @Transactional
    public UserResponse updateProfile(Long id, UpdateProfileRequest request, CallerContext caller) {
        caller.requireSelfOrAdmin(id);

        User user = require(id);
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone());
        user.setAddress(request.address());
        return UserResponse.from(users.save(user));
    }

    @Transactional
    public void changePassword(Long id, ChangePasswordRequest request, CallerContext caller) {
        // Even an administrator must supply the current password to change it.
        if (!caller.userId().equals(id)) {
            throw new AccessDeniedException("You may only change your own password");
        }

        User user = require(id);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new AccessDeniedException("The current password is incorrect");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        users.save(user);
    }

    @Transactional
    public UserResponse setActive(Long id, boolean active, CallerContext caller) {
        caller.requireRole(UserRole.ADMIN);

        if (caller.userId().equals(id) && !active) {
            throw new AccessDeniedException("You cannot deactivate your own administrator account");
        }

        User user = require(id);
        user.setActive(active);
        return UserResponse.from(users.save(user));
    }

    private User require(Long id) {
        return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
    }
}
