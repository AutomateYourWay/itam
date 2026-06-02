package com.itam.itam.user;

import com.itam.itam.auth.AuthenticatedUser;
import com.itam.itam.audit.AuditAction;
import com.itam.itam.audit.AuditLogService;
import com.itam.itam.audit.AuditResourceType;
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
    private final AuditLogService auditLogService;

    public UserServiceImpl(
            final UserRepository userRepository,
            final PasswordEncoder passwordEncoder,
            final AuditLogService auditLogService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    @Override
    /** Lists users for the current tenant. */
    public List<UserResponse> list() {
        return userRepository.findAllByOrderByLastNameAscFirstNameAsc().stream()
                .map(UserResponse::from).toList();
    }

    @Override
    /** Returns a user from the current tenant or fails when it does not exist. */
    public UserResponse get(final UUID id) {
        return UserResponse.from(findUser(id));
    }

    @Override
    @Transactional
    /** Creates a user for the current tenant and hashes the submitted password. */
    public UserResponse create(final UserRequest request, final AuthenticatedUser actor) {
        ensureCanManageRequestedRole(request.role(), actor);
        ensureEmailAvailable(request.email(), null);
        final User user = new User(
                request.firstName(),
                request.lastName(),
                request.email(),
                request.role(),
                request.password(),
                request.status()
        );
        apply(user, request);
        final UserResponse response = UserResponse.from(userRepository.save(user));
        auditLogService.log(
                AuditAction.CREATE,
                AuditResourceType.USER,
                response.id(),
                response.email(),
                null,
                response
        );
        return response;
    }

    @Override
    @Transactional
    /** Updates a user after enforcing tenant-scoped email uniqueness. */
    public UserResponse update(
            final UUID id,
            final UserRequest request,
            final AuthenticatedUser actor
    ) {
        final User user = findUser(id);
        final UserResponse oldValues = UserResponse.from(user);
        ensureCanModifyUser(user, actor);
        ensureCanManageRequestedRole(request.role(), actor);
        ensureEmailAvailable(request.email(), id);
        apply(user, request);
        final UserResponse response = UserResponse.from(user);
        auditLogService.log(
                AuditAction.UPDATE,
                AuditResourceType.USER,
                response.id(),
                response.email(),
                oldValues,
                response
        );
        return response;
    }

    @Override
    @Transactional
    /** Deletes a user from the current tenant scope. */
    public void delete(final UUID id, final AuthenticatedUser actor) {
        final User user = findUser(id);
        ensureCanModifyUser(user, actor);
        if (user.getRole() == UserRole.OWNER) {
            throw new ConflictException("Tenant owners cannot be removed");
        }
        final UserResponse oldValues = UserResponse.from(user);
        userRepository.delete(user);
        auditLogService.log(
                AuditAction.DELETE,
                AuditResourceType.USER,
                oldValues.id(),
                oldValues.email(),
                oldValues,
                null
        );
    }

    /** Loads a tenant-scoped user or throws a consistent not-found exception. */
    private User findUser(final UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }

    /** Enforces case-insensitive email uniqueness within the current tenant. */
    private void ensureEmailAvailable(final String email, final UUID currentUserId) {
        final boolean taken = currentUserId == null
                ? userRepository.existsByEmailIgnoreCase(email)
                : userRepository.existsByEmailIgnoreCaseAndIdNot(email, currentUserId);
        if (taken) {
            throw new ConflictException("User email is already in use for this tenant");
        }
    }

    private void ensureCanModifyUser(final User user, final AuthenticatedUser actor) {
        if (actor.role() == UserRole.OWNER) {
            return;
        }
        if (user.getRole() == UserRole.OWNER) {
            throw new ConflictException("Only an owner can manage another owner");
        }
    }

    private void ensureCanManageRequestedRole(
            final UserRole requestedRole,
            final AuthenticatedUser actor
    ) {
        if (requestedRole != UserRole.OWNER || actor.role() == UserRole.OWNER) {
            return;
        }
        throw new ConflictException("Only an owner can grant the owner role");
    }

    /** Copies request fields into the user aggregate and hashes the password. */
    private void apply(final User user, final UserRequest request) {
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
