package com.campusfix.repository;

import com.campusfix.entity.Department;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Reads and writes departments. Spring generates the code from the method names. */
public interface DepartmentRepository extends JpaRepository<Department, Long> {

    /** The department with this name, ignoring upper and lower case. */
    Optional<Department> findByNameIgnoreCase(String name);
}
