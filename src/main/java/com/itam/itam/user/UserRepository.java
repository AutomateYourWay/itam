package com.itam.itam.user;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Persistence access for tenant-scoped users. */
public interface UserRepository extends JpaRepository<User, UUID> {

  /** Lists users in the current tenant scope. */
  @Query(
      """
      select appUser
      from AppUser appUser
      where appUser.tenantId = ?#{@currentTenantProvider.requireTenantId()}
      order by appUser.lastName asc, appUser.firstName asc
      """)
  List<User> findAllScoped();

  /** Finds a user by UUID in the current tenant scope. */
  @Query(
      """
      select appUser
      from AppUser appUser
      where appUser.id = :id
        and appUser.tenantId = ?#{@currentTenantProvider.requireTenantId()}
      """)
  Optional<User> findScopedById(@Param("id") UUID id);

  /** Checks whether an email already exists in the current tenant scope. */
  @Query(
      """
      select count(appUser) > 0
      from AppUser appUser
      where appUser.tenantId = ?#{@currentTenantProvider.requireTenantId()}
        and lower(appUser.email) = lower(:email)
      """)
  boolean existsScopedByEmailIgnoreCase(@Param("email") String email);

  /** Checks whether an email exists on another user in the current tenant scope. */
  @Query(
      """
      select count(appUser) > 0
      from AppUser appUser
      where appUser.tenantId = ?#{@currentTenantProvider.requireTenantId()}
        and lower(appUser.email) = lower(:email)
        and appUser.id <> :id
      """)
  boolean existsScopedByEmailIgnoreCaseAndIdNot(@Param("email") String email, @Param("id") UUID id);
}
