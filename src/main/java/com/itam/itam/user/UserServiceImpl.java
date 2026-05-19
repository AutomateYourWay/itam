package com.itam.itam.user;

import com.itam.itam.common.error.ConflictException;
import com.itam.itam.common.error.ResourceNotFoundException;
import com.itam.itam.user.dto.UserRequest;
import com.itam.itam.user.dto.UserResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Default user service implementation with tenant-scoped repository access. */
@Service
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    /** Lists users for the current tenant. */
    public List<UserResponse> list() {
        return userRepository.findAllByOrderByLastNameAscFirstNameAsc().stream()
                .map(UserResponse::from).toList();
    }

    @Override
    /** Returns a user from the current tenant or fails when it does not exist. */
    public UserResponse get(UUID id) {
        return UserResponse.from(findUser(id));
    }

    @Override
    @Transactional
    /** Creates a user for the current tenant and hashes the submitted password. */
    public UserResponse create(UserRequest request) {
        ensureEmailAvailable(request.email(), null);
        User user = new User(
                request.firstName(),
                request.lastName(),
                request.email(),
                request.role(),
                passwordEncoder.encode(request.password()),
                request.status()
        );
        apply(user, request);
        return UserResponse.from(userRepository.save(user));
    }

    @Override
    @Transactional
    /** Updates a user after enforcing tenant-scoped email uniqueness. */
    public UserResponse update(UUID id, UserRequest request) {
        User user = findUser(id);
        ensureEmailAvailable(request.email(), id);
        apply(user, request);
        return UserResponse.from(user);
    }

    @Override
    @Transactional
    /** Deletes a user from the current tenant scope. */
    public void delete(UUID id) {
        userRepository.delete(findUser(id));
    }

    /** Loads a tenant-scoped user or throws a consistent not-found exception. */
    private User findUser(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }

    /** Enforces case-insensitive email uniqueness within the current tenant. */
    private void ensureEmailAvailable(String email, UUID currentUserId) {
        boolean taken = currentUserId == null
                ? userRepository.existsByEmailIgnoreCase(email)
                : userRepository.existsByEmailIgnoreCaseAndIdNot(email, currentUserId);
        if (taken) {
            throw new ConflictException("User email is already in use for this tenant");
        }
    }

    /** Copies request fields into the user aggregate and hashes the password. */
    private void apply(User user, UserRequest request) {
        user.update(
                request.firstName(),
                request.lastName(),
                request.identificationNumber(),
                request.email(),
                request.role(),
                request.location(),
                request.phoneNumber(),
                passwordEncoder.encode(request.password()),
                request.city(),
                request.state(),
                request.zipcode(),
                request.country(),
                request.status(),
                request.department(),
                request.teamId(),
                request.managerId(),
                request.timeZone(),
                request.offboardingDate(),
                request.description()
        );
    }
}
