package com.beautystudio.repository;

import com.beautystudio.model.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    boolean existsByAppointmentId(Long appointmentId);
    Page<Review> findByAppointment_Staff_Id(Long staffId, Pageable pageable);
    long countByAppointment_Staff_Id(Long staffId);

    @Query("select avg(r.rating) from Review r where r.appointment.staff.id = :staffId")
    Double averageForStaff(@Param("staffId") Long staffId);

    @Query("""
            select s.id, s.firstName, s.lastName, avg(r.rating), count(r)
            from Review r join r.appointment a join a.staff s
            group by s.id, s.firstName, s.lastName
            order by avg(r.rating) desc, count(r) desc
            """)
    List<Object[]> staffRatings();
}
