package com.babala.backend.repository;
import com.babala.backend.entity.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
public interface UserRoleRepository extends JpaRepository<UserRole,com.babala.backend.entity.embedded.UserRoleId> {
    @EntityGraph(attributePaths="role") List<UserRole> findByUserId(Long userId);
}
