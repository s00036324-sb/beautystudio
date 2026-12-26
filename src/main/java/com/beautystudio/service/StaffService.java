package com.beautystudio.service;

import com.beautystudio.client.HolidayClient;
import com.beautystudio.config.CurrentUser;
import com.beautystudio.dto.Dtos.*;
import com.beautystudio.exception.ApiException;
import com.beautystudio.model.*;
import com.beautystudio.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

/** Beauticians: directory, assigned treatments, working hours and availability. */
@Service
@RequiredArgsConstructor
@Transactional
public class StaffService {
    private static final int SLOT_STEP_MINUTES = 30;

    private final UserRepository users;
    private final BeautyServiceRepository services;
    private final WorkingHoursRepository hoursRepo;
    private final AppointmentRepository appointments;
    private final ReviewRepository reviews;
    private final CurrentUser currentUser;
    private final HolidayClient holidayClient;

    @Transactional(readOnly = true)
    public List<StaffResponse> list(Long serviceId) {
        List<User> staff = serviceId == null ? users.findByRoleOrderByFirstNameAsc(Role.STAFF)
                : users.findStaffByService(Role.STAFF, serviceId);
        return staff.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public StaffResponse get(Long id) { return toResponse(findStaff(id)); }

    public StaffResponse setServices(Long staffId, Set<Long> serviceIds) {
        User staff = findStaff(staffId);
        List<BeautyService> found = services.findAllById(serviceIds);
        if (found.size() != serviceIds.size()) throw ApiException.notFound("One or more services not found");
        staff.setServices(new HashSet<>(found));
        return toResponse(users.save(staff));
    }

    @Transactional(readOnly = true)
    public List<WorkingHoursEntry> workingHours(Long staffId) {
        findStaff(staffId);
        return hoursRepo.findByStaffIdOrderByDayOfWeek(staffId).stream()
                .map(w -> new WorkingHoursEntry(w.getDayOfWeek(), w.getStartTime(), w.getEndTime())).toList();
    }

    /** Replaces the whole weekly schedule. Allowed to the staff member himself and to admins. */
    public List<WorkingHoursEntry> setWorkingHours(Long staffId, WorkingHoursRequest r) {
        User me = currentUser.get();
        User staff = findStaff(staffId);
        if (!currentUser.isAdmin(me) && !me.getId().equals(staff.getId()))
            throw ApiException.forbidden("You can edit only your own working hours");
        Set<java.time.DayOfWeek> seen = new HashSet<>();
        for (WorkingHoursEntry e : r.schedule()) {
            if (!seen.add(e.dayOfWeek())) throw ApiException.badRequest("Duplicate day: " + e.dayOfWeek());
            if (!e.endTime().isAfter(e.startTime()))
                throw ApiException.badRequest("endTime must be after startTime for " + e.dayOfWeek());
        }
        hoursRepo.deleteByStaff(staffId);
        User ref = users.getReferenceById(staffId);
        List<WorkingHours> rows = r.schedule().stream().map(e -> {
            WorkingHours w = new WorkingHours();
            w.setStaff(ref);
            w.setDayOfWeek(e.dayOfWeek());
            w.setStartTime(e.startTime());
            w.setEndTime(e.endTime());
            return w;
        }).toList();
        hoursRepo.saveAll(rows);
        return workingHours(staffId);
    }

    /** Free start times (every 30 min) for a beautician, treatment and day. */
    @Transactional(readOnly = true)
    public AvailabilityResponse availability(Long staffId, Long serviceId, LocalDate date) {
        User staff = findStaff(staffId);
        BeautyService service = services.findById(serviceId)
                .orElseThrow(() -> ApiException.notFound("Service not found"));
        if (staff.getServices().stream().noneMatch(s -> s.getId().equals(serviceId)))
            throw ApiException.badRequest("This staff member does not perform the selected service");

        var holiday = holidayClient.holidayName(date);
        if (holiday.isPresent()) return new AvailabilityResponse(date, true, holiday.get(), List.of());

        var wh = hoursRepo.findByStaffIdAndDayOfWeek(staffId, date.getDayOfWeek());
        if (wh.isEmpty()) return new AvailabilityResponse(date, false, null, List.of());

        LocalDateTime open = date.atTime(wh.get().getStartTime());
        LocalDateTime close = date.atTime(wh.get().getEndTime());
        List<Appointment> busy = appointments.findStaffOverlapping(staffId, AppointmentStatus.BOOKED, open, close);
        LocalDateTime now = LocalDateTime.now();
        List<String> slots = new ArrayList<>();
        for (LocalDateTime t = open; !t.plusMinutes(service.getDurationMinutes()).isAfter(close);
             t = t.plusMinutes(SLOT_STEP_MINUTES)) {
            if (!t.isAfter(now)) continue;
            LocalDateTime end = t.plusMinutes(service.getDurationMinutes());
            LocalDateTime start = t;
            boolean free = busy.stream().noneMatch(a -> a.getStartTime().isBefore(end) && a.getEndTime().isAfter(start));
            if (free) slots.add(t.toLocalTime().toString());
        }
        return new AvailabilityResponse(date, false, null, slots);
    }

    private User findStaff(Long id) {
        return users.findById(id).filter(u -> u.getRole() == Role.STAFF)
                .orElseThrow(() -> ApiException.notFound("Staff member not found"));
    }

    private StaffResponse toResponse(User u) {
        Double avg = reviews.averageForStaff(u.getId());
        double rounded = avg == null ? 0.0 : Math.round(avg * 100.0) / 100.0;
        List<ServiceSummary> svc = u.getServices().stream()
                .map(s -> new ServiceSummary(s.getId(), s.getName()))
                .sorted(Comparator.comparing(ServiceSummary::name)).toList();
        return new StaffResponse(u.getId(), u.getFirstName(), u.getLastName(), u.getProfileImageUrl(),
                svc, rounded, reviews.countByAppointment_Staff_Id(u.getId()));
    }
}
