package com.beautystudio.controller;

import com.beautystudio.dto.Dtos.*;
import com.beautystudio.model.AppointmentStatus;
import com.beautystudio.service.AppointmentService;
import com.beautystudio.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AppointmentController {
    private final AppointmentService appointments;
    private final ReviewService reviews;

    @PostMapping("/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentResponse book(@Valid @RequestBody AppointmentRequest r) { return appointments.book(r); }

    @GetMapping("/appointments/mine")
    public PageResponse<AppointmentResponse> mine(@RequestParam(required = false) AppointmentStatus status,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "10") int size) {
        return appointments.mine(status, page, size);
    }

    /** Agenda for staff (own) and admin (all, filterable). */
    @GetMapping("/appointments")
    public PageResponse<AppointmentResponse> list(
            @RequestParam(required = false) Long staffId,
            @RequestParam(required = false) Long clientId,
            @RequestParam(required = false) Long serviceId,
            @RequestParam(required = false) AppointmentStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "asc") String direction) {
        return appointments.list(staffId, clientId, serviceId, status, from, to, page, size, direction);
    }

    @GetMapping("/appointments/{id}")
    public AppointmentResponse get(@PathVariable Long id) { return appointments.get(id); }

    @PatchMapping("/appointments/{id}/cancel")
    public AppointmentResponse cancel(@PathVariable Long id) { return appointments.cancel(id); }

    @PatchMapping("/appointments/{id}/status")
    public AppointmentResponse status(@PathVariable Long id, @Valid @RequestBody StatusUpdateRequest r) {
        return appointments.updateStatus(id, r.status());
    }

    @PostMapping("/appointments/{id}/review")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewResponse review(@PathVariable Long id, @Valid @RequestBody ReviewRequest r) {
        return reviews.create(id, r);
    }

    @DeleteMapping("/reviews/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteReview(@PathVariable Long id) { reviews.delete(id); }
}
