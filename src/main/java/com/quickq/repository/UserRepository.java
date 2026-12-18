package com.quickq.repository;

import com.quickq.entity.User;
import com.quickq.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByRole(Role role);
    List<User> findByRoleOrderByIdAsc(Role role);
    List<User> findAllByOrderByIdAsc();
}
