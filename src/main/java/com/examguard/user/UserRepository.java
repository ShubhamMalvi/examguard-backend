
package com.examguard.user;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByRoles_Name(RoleName name);

    List<User> findDistinctByActiveTrueAndRoles_NameOrderByFirstNameAsc(
        RoleName name
    );

    List<User> findDistinctByIdInAndActiveTrueAndRoles_Name(
        Collection<Long> ids,
        RoleName name
    );
}
