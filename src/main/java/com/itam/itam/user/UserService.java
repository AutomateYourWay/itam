package com.itam.itam.user;

import com.itam.itam.common.error.ConflictException;
import com.itam.itam.common.error.ResourceNotFoundException;
import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.user.dto.UserRequest;
import com.itam.itam.user.dto.UserResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserService {

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;

  public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
  }

  public List<UserResponse> list() {
    UUID tenantId = TenantContext.requireTenantId();
    return userRepository.findAllByTenantIdOrderByLastNameAscFirstNameAsc(tenantId).stream()
        .map(UserResponse::from)
        .toList();
  }

  public UserResponse get(UUID id) {
    return UserResponse.from(findUser(id, TenantContext.requireTenantId()));
  }

  @Transactional
  public UserResponse create(UserRequest request) {
    UUID tenantId = TenantContext.requireTenantId();
    ensureEmailAvailable(tenantId, request.email(), null);
    User user =
        new User(
            tenantId,
            request.firstName(),
            request.lastName(),
            request.email(),
            request.role(),
            passwordEncoder.encode(request.password()),
            request.status());
    apply(user, request);
    return UserResponse.from(userRepository.save(user));
  }

  @Transactional
  public UserResponse update(UUID id, UserRequest request) {
    UUID tenantId = TenantContext.requireTenantId();
    User user = findUser(id, tenantId);
    ensureEmailAvailable(tenantId, request.email(), id);
    apply(user, request);
    return UserResponse.from(user);
  }

  @Transactional
  public void delete(UUID id) {
    userRepository.delete(findUser(id, TenantContext.requireTenantId()));
  }

  private User findUser(UUID id, UUID tenantId) {
    return userRepository
        .findByIdAndTenantId(id, tenantId)
        .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
  }

  private void ensureEmailAvailable(UUID tenantId, String email, UUID currentUserId) {
    boolean taken =
        currentUserId == null
            ? userRepository.existsByTenantIdAndEmailIgnoreCase(tenantId, email)
            : userRepository.existsByTenantIdAndEmailIgnoreCaseAndIdNot(
                tenantId, email, currentUserId);
    if (taken) {
      throw new ConflictException("User email is already in use for this tenant");
    }
  }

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
        request.description());
  }
}
