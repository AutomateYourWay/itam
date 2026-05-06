package com.itam.itam.user;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, UUID> {

  List<User> findAllByTenantIdOrderByLastNameAscFirstNameAsc(UUID tenantId);

  Optional<User> findByIdAndTenantId(UUID id, UUID tenantId);

  boolean existsByTenantIdAndEmailIgnoreCase(UUID tenantId, String email);

  boolean existsByTenantIdAndEmailIgnoreCaseAndIdNot(UUID tenantId, String email, UUID id);
}
