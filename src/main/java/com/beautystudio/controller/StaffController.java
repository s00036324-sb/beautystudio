package com.beautystudio.controller;

import com.beautystudio.dto.Dtos.*;
import com.beautystudio.service.ReviewService;
import com.beautystudio.service.StaffService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/staff")
@RequiredArgsConstructor
public class StaffController {
    private final StaffService staff;
    private final ReviewService reviews;

    @GetMapping
    public List<StaffResponse> list(@RequestParam(required = false) Long serviceId) { return staff.list(serviceId); }

    @GetMapping("/{id}")
    public StaffResponse get(@PathVariable Long id) { return staff.get(id); }

    @PutMapping("/{id}/services")
    public StaffResponse setServices(@PathVariable Long id, @Valid @RequestBody StaffServicesRequest r) {
        return staff.setServices(id, r.serviceIds());
    }

    @GetMapping("/{id}/working-hours")
    public List<WorkingHoursEntry> workingHours(@PathVariable Long id) { return staff.workingHours(id); }

    @PutMapping("/{id}/working-hours")
    public List<WorkingHoursEntry> setWorkingHours(@PathVariable Long id, @Valid @RequestBody WorkingHoursRequest r) {
        return staff.setWorkingHours(id, r);
    }

    @GetMapping("/{id}/availability")
    public AvailabilityResponse availability(@PathVariable Long id, @RequestParam Long serviceId,
                                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return staff.availability(id, serviceId, date);
    }

    @GetMapping("/{id}/reviews")
    public PageResponse<ReviewResponse> reviews(@PathVariable Long id, @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "10") int size) {
        return reviews.listForStaff(id, page, size);
    }

    @GetMapping("/{id}/rating")
    public RatingSummary rating(@PathVariable Long id) { return reviews.summary(id); }
}
