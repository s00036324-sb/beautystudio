package com.beautystudio.service;

import com.beautystudio.config.CurrentUser;
import com.beautystudio.dto.Dtos.*;
import com.beautystudio.dto.Mappers;
import com.beautystudio.exception.ApiException;
import com.beautystudio.model.*;
import com.beautystudio.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ReviewService {
    private final ReviewRepository reviews;
    private final AppointmentRepository appointments;
    private final UserRepository users;
    private final CurrentUser currentUser;

    public ReviewResponse create(Long appointmentId, ReviewRequest r) {
        User u = currentUser.get();
        Appointment a = appointments.findById(appointmentId)
                .orElseThrow(() -> ApiException.notFound("Appointment not found"));
        if (!a.getClient().getId().equals(u.getId()))
            throw ApiException.forbidden("Only the client of this appointment can review it");
        if (a.getStatus() != AppointmentStatus.COMPLETED)
            throw ApiException.badRequest("Only completed appointments can be reviewed");
        if (reviews.existsByAppointmentId(appointmentId))
            throw ApiException.conflict("This appointment was already reviewed");
        Review rev = new Review();
        rev.setAppointment(a);
        rev.setRating(r.rating());
        rev.setContent(r.content());
        return Mappers.review(reviews.save(rev));
    }

    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> listForStaff(Long staffId, int page, int size) {
        checkStaff(staffId);
        var p = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by("createdAt").descending());
        return PageResponse.from(reviews.findByAppointment_Staff_Id(staffId, p).map(Mappers::review));
    }

    @Transactional(readOnly = true)
    public RatingSummary summary(Long staffId) {
        checkStaff(staffId);
        Double avg = reviews.averageForStaff(staffId);
        double rounded = avg == null ? 0.0 : Math.round(avg * 100.0) / 100.0;
        return new RatingSummary(rounded, reviews.countByAppointment_Staff_Id(staffId));
    }

    public void delete(Long reviewId) {
        User u = currentUser.get();
        Review r = reviews.findById(reviewId).orElseThrow(() -> ApiException.notFound("Review not found"));
        if (!r.getAppointment().getClient().getId().equals(u.getId()) && !currentUser.isAdmin(u))
            throw ApiException.forbidden("You can delete only your own reviews");
        reviews.delete(r);
    }

    private void checkStaff(Long staffId) {
        users.findById(staffId).filter(x -> x.getRole() == Role.STAFF)
                .orElseThrow(() -> ApiException.notFound("Staff member not found"));
    }
}
