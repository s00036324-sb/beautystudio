package com.beautystudio.repository;

import com.beautystudio.model.Role;
import com.beautystudio.model.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    List<User> findByRoleOrderByFirstNameAsc(Role role);

    @Query("select distinct u from User u join u.services s where u.role = :role and s.id = :serviceId order by u.firstName")
    List<User> findStaffByService(@Param("role") Role role, @Param("serviceId") Long serviceId);

    /** Row lock on the staff member: serialises concurrent bookings for the same beautician. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") Long id);

    @Modifying
    @Query(value = "delete from staff_services where service_id = :serviceId", nativeQuery = true)
    void removeServiceFromAllStaff(@Param("serviceId") Long serviceId);
}
