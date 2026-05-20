package com.itam.itam.user;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence access for tenant-scoped users. */
public interface UserRepository extends JpaRepository<User, UUID> {

    /**
     * Lists users in the current tenant scope. Tenant filtering is applied by
     * Hibernate.
     */
    List<User> findAllByOrderByLastNameAscFirstNameAsc();

    /** Checks whether an email already exists in the current tenant scope. */
    boolean existsByEmailIgnoreCase(String email);

    /** Finds a user by email in the current tenant scope for authentication. */
    Optional<User> findByEmailIgnoreCase(String email);

    /**
     * Checks whether an email exists on another user in the current tenant scope.
     */
    boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);
}
