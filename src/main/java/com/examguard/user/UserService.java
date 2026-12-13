
package com.examguard.user;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.examguard.user.dto.CreateUserRequest;
import com.examguard.user.dto.UpdateUserRequest;
import com.examguard.user.dto.UserResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public UserResponse createUser(CreateUserRequest request) {

        String username = request.username().trim();
        String email = request.email().trim().toLowerCase();

        if (userRepository.existsByUsername(username)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Username is already registered."
            );
        }

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Email is already registered."
            );
        }

        User user = new User();

        user.setFirstName(request.firstName().trim());
        user.setLastName(
            request.lastName() == null ? null : request.lastName().trim()
        );
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setPhone(
            request.phone() == null ? null : request.phone().trim()
        );
        user.setActive(true);
        user.setEmailVerified(false);
        user.setRoles(resolveRoles(request.roles()));

        User savedUser = userRepository.save(user);

        return toResponse(savedUser);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {

        return userRepository.findAll()
            .stream()
            .sorted(Comparator.comparing(User::getId).reversed())
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {

        User user = findUser(id);

        return toResponse(user);
    }

    public UserResponse updateUser(Long id, UpdateUserRequest request) {

        User user = findUser(id);

        String username = request.username().trim();
        String email = request.email().trim().toLowerCase();

        userRepository.findByUsername(username)
            .filter(existing -> !existing.getId().equals(id))
            .ifPresent(existing -> {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Username is already registered."
                );
            });

        userRepository.findByEmail(email)
            .filter(existing -> !existing.getId().equals(id))
            .ifPresent(existing -> {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email is already registered."
                );
            });

        user.setFirstName(request.firstName().trim());
        user.setLastName(
            request.lastName() == null ? null : request.lastName().trim()
        );
        user.setUsername(username);
        user.setEmail(email);
        user.setPhone(
            request.phone() == null ? null : request.phone().trim()
        );

        if (request.password() != null && !request.password().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(request.password()));
        }

        Set<Role> newRoles = resolveRoles(request.roles());

        ensureLastAdminIsPreserved(user, newRoles);

        user.setRoles(newRoles);

        return toResponse(userRepository.save(user));
    }

    public UserResponse updateUserStatus(Long id, boolean active) {

        User user = findUser(id);

        if (!active && user.isActive()) {
            ensureLastAdminIsPreserved(user, Set.of());
        }

        user.setActive(active);

        return toResponse(userRepository.save(user));
    }

    private User findUser(Long id) {

        return userRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "User not found."
            ));
    }

    private Set<Role> resolveRoles(Set<RoleName> roleNames) {

        if (roleNames == null || roleNames.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "At least one role must be assigned."
            );
        }

        return roleNames.stream()
            .map(roleName -> roleRepository.findByName(roleName)
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Role not found: " + roleName
                )))
            .collect(Collectors.toSet());
    }

    private void ensureLastAdminIsPreserved(
        User user,
        Set<Role> newRoles
    ) {

        boolean currentlyAdmin = user.getRoles().stream()
            .anyMatch(role -> role.getName() == RoleName.ADMIN);

        boolean willRemainAdmin = newRoles.stream()
            .anyMatch(role -> role.getName() == RoleName.ADMIN);

        if (!currentlyAdmin || willRemainAdmin) {
            return;
        }

        long activeAdminCount = userRepository.findAll()
            .stream()
            .filter(User::isActive)
            .filter(existing -> existing.getRoles().stream()
                .anyMatch(role -> role.getName() == RoleName.ADMIN))
            .count();

        if (activeAdminCount <= 1) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "The last active administrator cannot be removed or deactivated."
            );
        }
    }

    private UserResponse toResponse(User user) {

        Set<RoleName> roles = user.getRoles().stream()
            .map(Role::getName)
            .collect(Collectors.toSet());

        return new UserResponse(
            user.getId(),
            user.getFirstName(),
            user.getLastName(),
            user.getUsername(),
            user.getEmail(),
            user.getPhone(),
            user.isActive(),
            user.isEmailVerified(),
            roles,
            user.getLastLoginAt(),
            user.getCreatedAt(),
            user.getUpdatedAt()
        );
    }
}
