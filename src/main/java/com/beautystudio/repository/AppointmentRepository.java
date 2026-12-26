package com.beautystudio.repository;

import com.beautystudio.model.Appointment;
import com.beautystudio.model.AppointmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long>, JpaSpecificationExecutor<Appointment> {

    boolean existsByServiceId(Long serviceId);

    Page<Appointment> findByClientId(Long clientId, Pageable pageable);
    Page<Appointment> findByClientIdAndStatus(Long clientId, AppointmentStatus status, Pageable pageable);

    /** Appointments of a beautician that overlap [rangeStart, rangeEnd). */
    @Query("""
            select a from Appointment a
            where a.staff.id = :staffId and a.status = :status
              and a.startTime < :rangeEnd and a.endTime > :rangeStart
            order by a.startTime
            """)
    List<Appointment> findStaffOverlapping(@Param("staffId") Long staffId, @Param("status") AppointmentStatus status,
                                           @Param("rangeStart") LocalDateTime rangeStart,
                                           @Param("rangeEnd") LocalDateTime rangeEnd);

    @Query("""
            select a from Appointment a
            where a.client.id = :clientId and a.status = :status
              and a.startTime < :rangeEnd and a.endTime > :rangeStart
            """)
    List<Appointment> findClientOverlapping(@Param("clientId") Long clientId, @Param("status") AppointmentStatus status,
                                            @Param("rangeStart") LocalDateTime rangeStart,
                                            @Param("rangeEnd") LocalDateTime rangeEnd);

    // ---- aggregations ----
    @Query("""
            select s.id, s.name, count(a), sum(a.price) from Appointment a join a.service s
            where a.status = :status
            group by s.id, s.name
            order by sum(a.price) desc
            """)
    List<Object[]> servicePerformance(@Param("status") AppointmentStatus status);

    @Query("""
            select c.name, count(a), sum(a.price) from Appointment a join a.service s join s.category c
            where a.status = :status
            group by c.name
            order by sum(a.price) desc
            """)
    List<Object[]> revenueByCategory(@Param("status") AppointmentStatus status);

    /** Native SQL: monthly revenue of completed appointments. */
    @Query(value = """
            select to_char(start_time, 'YYYY-MM') as month, sum(price) as revenue
            from appointments
            where status = 'COMPLETED'
            group by to_char(start_time, 'YYYY-MM')
            order by month
            """, nativeQuery = true)
    List<Object[]> monthlyRevenue();
}
