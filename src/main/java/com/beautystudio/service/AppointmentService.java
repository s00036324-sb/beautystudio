package com.beautystudio.service;

import com.beautystudio.client.HolidayClient;
import com.beautystudio.config.CurrentUser;
import com.beautystudio.dto.Dtos.*;
import com.beautystudio.dto.Mappers;
import com.beautystudio.exception.ApiException;
import com.beautystudio.model.*;
import com.beautystudio.repository.*;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class AppointmentService {
    private final AppointmentRepository appointments;
    private final BeautyServiceRepository services;
    private final UserRepository users;
    private final WorkingHoursRepository hoursRepo;
    private final CurrentUser currentUser;
    private final HolidayClient holidayClient;

    public AppointmentResponse book(AppointmentRequest r) {
        User client = currentUser.get();
        BeautyService service = services.findById(r.serviceId())
                .orElseThrow(() -> ApiException.notFound("Service not found"));
        if (!service.isActive()) throw ApiException.badRequest("This service is not available");

        LocalDateTime start = r.startTime();
        if (!start.isAfter(LocalDateTime.now())) throw ApiException.badRequest("startTime must be in the future");
        LocalDateTime end = start.plusMinutes(service.getDurationMinutes());

        // 3rd party API (Nager.Date): the studio is closed on public holidays
        holidayClient.holidayName(start.toLocalDate()).ifPresent(name -> {
            throw ApiException.badRequest("The studio is closed on " + name);
        });

        // row lock on the beautician: two clients cannot book the same slot concurrently
        User staff = users.findByIdForUpdate(r.staffId()).filter(u -> u.getRole() == Role.STAFF)
                .orElseThrow(() -> ApiException.notFound("Staff member not found"));
        if (staff.getId().equals(client.getId())) throw ApiException.badRequest("You cannot book yourself");
        if (staff.getServices().stream().noneMatch(s -> s.getId().equals(service.getId())))
            throw ApiException.badRequest("This staff member does not perform the selected service");

        WorkingHours wh = hoursRepo.findByStaffIdAndDayOfWeek(staff.getId(), start.getDayOfWeek())
                .orElseThrow(() -> ApiException.badRequest("This staff member does not work on that day"));
        if (!end.toLocalDate().equals(start.toLocalDate()) || start.toLocalTime().isBefore(wh.getStartTime())
                || end.toLocalTime().isAfter(wh.getEndTime()))
            throw ApiException.badRequest("Appointment must fit within working hours ("
                    + wh.getStartTime() + "-" + wh.getEndTime() + ")");

        if (!appointments.findStaffOverlapping(staff.getId(), AppointmentStatus.BOOKED, start, end).isEmpty())
            throw ApiException.conflict("This time slot is not available");
        if (!appointments.findClientOverlapping(client.getId(), AppointmentStatus.BOOKED, start, end).isEmpty())
            throw ApiException.conflict("You already have an appointment in this time range");

        Appointment a = new Appointment();
        a.setClient(client);
        a.setStaff(staff);
        a.setService(service);
        a.setStartTime(start);
        a.setEndTime(end);
        a.setStatus(AppointmentStatus.BOOKED);
        a.setPrice(service.getPrice());
        a.setNotes(r.notes());
        return Mappers.appointment(appointments.save(a));
    }

    @Transactional(readOnly = true)
    public PageResponse<AppointmentResponse> mine(AppointmentStatus status, int page, int size) {
        User u = currentUser.get();
        Pageable p = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by("startTime").descending());
        var result = status == null ? appointments.findByClientId(u.getId(), p)
                : appointments.findByClientIdAndStatus(u.getId(), status, p);
        return PageResponse.from(result.map(Mappers::appointment));
    }

    /** Agenda: staff sees only his own appointments, admin can filter by anyone. */
    @Transactional(readOnly = true)
    public PageResponse<AppointmentResponse> list(Long staffId, Long clientId, Long serviceId,
                                                  AppointmentStatus status, LocalDateTime from, LocalDateTime to,
                                                  int page, int size, String direction) {
        User u = currentUser.get();
        Long effectiveStaff = currentUser.isAdmin(u) ? staffId : u.getId();
        Long effectiveClient = currentUser.isAdmin(u) ? clientId : null;
        Specification<Appointment> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (effectiveStaff != null) p.add(cb.equal(root.get("staff").get("id"), effectiveStaff));
            if (effectiveClient != null) p.add(cb.equal(root.get("client").get("id"), effectiveClient));
            if (serviceId != null) p.add(cb.equal(root.get("service").get("id"), serviceId));
            if (status != null) p.add(cb.equal(root.get("status"), status));
            if (from != null) p.add(cb.greaterThanOrEqualTo(root.get("startTime"), from));
            if (to != null) p.add(cb.lessThan(root.get("startTime"), to));
            return cb.and(p.toArray(new Predicate[0]));
        };
        Sort sort = "desc".equalsIgnoreCase(direction) ? Sort.by("startTime").descending() : Sort.by("startTime").ascending();
        Pageable p = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), sort);
        return PageResponse.from(appointments.findAll(spec, p).map(Mappers::appointment));
    }

    @Transactional(readOnly = true)
    public AppointmentResponse get(Long id) {
        User u = currentUser.get();
        Appointment a = find(id);
        if (!isClient(a, u) && !isStaff(a, u) && !currentUser.isAdmin(u))
            throw ApiException.forbidden("You cannot access this appointment");
        return Mappers.appointment(a);
    }

    public AppointmentResponse cancel(Long id) {
        User u = currentUser.get();
        Appointment a = find(id);
        boolean admin = currentUser.isAdmin(u);
        if (!isClient(a, u) && !isStaff(a, u) && !admin) throw ApiException.forbidden("You cannot access this appointment");
        if (a.getStatus() != AppointmentStatus.BOOKED)
            throw ApiException.conflict("Only booked appointments can be cancelled");
        if (!admin && !isStaff(a, u) && a.getStartTime().isBefore(LocalDateTime.now().plusHours(24)))
            throw ApiException.badRequest("Clients can cancel up to 24 hours before the appointment");
        a.setStatus(AppointmentStatus.CANCELLED);
        return Mappers.appointment(appointments.save(a));
    }

    /** Staff/admin close an appointment as COMPLETED or NO_SHOW. */
    public AppointmentResponse updateStatus(Long id, AppointmentStatus status) {
        if (status != AppointmentStatus.COMPLETED && status != AppointmentStatus.NO_SHOW)
            throw ApiException.badRequest("Status can only be set to COMPLETED or NO_SHOW (use /cancel to cancel)");
        User u = currentUser.get();
        Appointment a = find(id);
        boolean admin = currentUser.isAdmin(u);
        if (!admin && !isStaff(a, u)) throw ApiException.forbidden("Only the assigned staff member or an admin can do this");
        if (a.getStatus() != AppointmentStatus.BOOKED) throw ApiException.conflict("Appointment is not in BOOKED status");
        if (!admin && a.getStartTime().isAfter(LocalDateTime.now()))
            throw ApiException.badRequest("The appointment has not started yet");
        a.setStatus(status);
        return Mappers.appointment(appointments.save(a));
    }

    private Appointment find(Long id) {
        return appointments.findById(id).orElseThrow(() -> ApiException.notFound("Appointment not found"));
    }
    private boolean isClient(Appointment a, User u) { return a.getClient().getId().equals(u.getId()); }
    private boolean isStaff(Appointment a, User u) { return a.getStaff().getId().equals(u.getId()); }
}
