package com.beautystudio.controller;

import com.beautystudio.dto.Dtos.*;
import com.beautystudio.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {
    private final StatsService stats;

    @GetMapping("/services")
    public List<ServicePerformance> services() { return stats.services(); }

    @GetMapping("/revenue-by-category")
    public List<CategoryRevenue> byCategory() { return stats.revenueByCategory(); }

    @GetMapping("/monthly-revenue")
    public List<MonthlyRevenue> monthly() { return stats.monthlyRevenue(); }

    @GetMapping("/staff-ratings")
    public List<StaffRating> staffRatings() { return stats.staffRatings(); }
}
