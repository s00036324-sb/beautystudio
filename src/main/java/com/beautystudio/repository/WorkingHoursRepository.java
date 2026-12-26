package com.beautystudio.repository;

import com.beautystudio.model.WorkingHours;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;

public interface WorkingHoursRepository extends JpaRepository<WorkingHours, Long> {
    List<WorkingHours> findByStaffIdOrderByDayOfWeek(Long staffId);
    Optional<WorkingHours> findByStaffIdAndDayOfWeek(Long staffId, DayOfWeek day);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from WorkingHours w where w.staff.id = :staffId")
    void deleteByStaff(@Param("staffId") Long staffId);
}
