package com.beautystudio.service;

import com.beautystudio.dto.Dtos.*;
import com.beautystudio.model.AppointmentStatus;
import com.beautystudio.repository.AppointmentRepository;
import com.beautystudio.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StatsService {
    private final AppointmentRepository appointments;
    private final ReviewRepository reviews;

    public List<ServicePerformance> services() {
        return appointments.servicePerformance(AppointmentStatus.COMPLETED).stream()
                .map(r -> new ServicePerformance((Long) r[0], (String) r[1], ((Number) r[2]).longValue(), (BigDecimal) r[3]))
                .toList();
    }

    public List<CategoryRevenue> revenueByCategory() {
        return appointments.revenueByCategory(AppointmentStatus.COMPLETED).stream()
                .map(r -> new CategoryRevenue((String) r[0], ((Number) r[1]).longValue(), (BigDecimal) r[2]))
                .toList();
    }

    public List<MonthlyRevenue> monthlyRevenue() {
        return appointments.monthlyRevenue().stream()
                .map(r -> new MonthlyRevenue((String) r[0], new BigDecimal(r[1].toString())))
                .toList();
    }

    public List<StaffRating> staffRatings() {
        return reviews.staffRatings().stream()
                .map(r -> new StaffRating((Long) r[0], r[1] + " " + r[2],
                        Math.round(((Number) r[3]).doubleValue() * 100.0) / 100.0, ((Number) r[4]).longValue()))
                .toList();
    }
}
