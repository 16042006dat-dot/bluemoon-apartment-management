package com.bluemoon.backend.repository;

import com.bluemoon.backend.entity.User;
import com.bluemoon.backend.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    @Query("SELECT u FROM User u LEFT JOIN FETCH u.apartment WHERE u.username = :username")
    Optional<User> findByUsername(@Param("username") String username);

    Optional<User> findByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByRole(Role role);

    boolean existsByApartmentId(Long apartmentId);

    @Query("SELECT u FROM User u WHERE u.enabled = true AND u.apartment.id IN :apartmentIds")
    List<User> findActiveByApartmentIds(@Param("apartmentIds") List<Long> apartmentIds);

    @Query("SELECT u FROM User u WHERE u.apartment IS NOT NULL AND u.avatarUrl IS NOT NULL")
    List<User> findWithApartmentAndAvatar();

    @Query("SELECT u FROM User u LEFT JOIN FETCH u.apartment a WHERE (:role IS NULL OR u.role = :role) "
            + "AND (:enabled IS NULL OR u.enabled = :enabled) "
            + "AND (:keyword IS NULL OR LOWER(u.username) LIKE :keyword OR LOWER(u.fullName) LIKE :keyword "
            + "OR LOWER(u.email) LIKE :keyword OR LOWER(a.apartmentCode) LIKE :keyword) ORDER BY u.id")
    List<User> search(@Param("role") Role role, @Param("enabled") Boolean enabled, @Param("keyword") String keyword);
}
