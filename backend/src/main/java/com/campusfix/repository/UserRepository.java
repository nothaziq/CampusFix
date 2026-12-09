package com.campusfix.repository;

import com.campusfix.entity.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Reads and writes users. Spring generates the code from the method names. */
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
}