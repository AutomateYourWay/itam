package com.itam.itam.user;

import com.itam.itam.common.error.ConflictException;
import com.itam.itam.common.error.ResourceNotFoundException;
import com.itam.itam.common.tenant.CurrentTenantProvider;
import com.itam.itam.user.dto.UserRequest;
import com.itam.itam.user.dto.UserResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

  private final UserRepository userRepository;
  private final CurrentTenantProvider currentTenantProvider;
  private final PasswordEncoder passwordEncoder;

  public UserServiceImpl(
      UserRepository userRepository,
      CurrentTenantProvider currentTenantProvider,
      PasswordEncoder passwordEncoder) {
    this.userRepository = userRepository;
    this.currentTenantProvider = currentTenantProvider;
    this.passwordEncoder = passwordEncoder;
  }

  @Override
  public List<UserResponse> list() {
    return userRepository.findAllScoped().stream().map(UserResponse::from).toList();
  }

  @Override
  public UserResponse get(UUID id) {
    return UserResponse.from(findUser(id));
  }

  @Override
  @Transactional
  public UserResponse create(UserRequest request) {
    ensureEmailAvailable(request.email(), null);
    User user =
        new User(
            currentTenantProvider.requireTenantId(),
            request.firstName(),
            request.lastName(),
            request.email(),
            request.role(),
            passwordEncoder.encode(request.password()),
            request.status());
    apply(user, request);
    return UserResponse.from(userRepository.save(user));
  }

  @Override
  @Transactional
  public UserResponse update(UUID id, UserRequest request) {
    User user = findUser(id);
    ensureEmailAvailable(request.email(), id);
    apply(user, request);
    return UserResponse.from(user);
  }

  @Override
  @Transactional
  public void delete(UUID id) {
    userRepository.delete(findUser(id));
  }

  private User findUser(UUID id) {
    return userRepository
        .findScopedById(id)
        .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
  }

  private void ensureEmailAvailable(String email, UUID currentUserId) {
    boolean taken =
        currentUserId == null
            ? userRepository.existsScopedByEmailIgnoreCase(email)
            : userRepository.existsScopedByEmailIgnoreCaseAndIdNot(email, currentUserId);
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
