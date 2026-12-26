package com.beautystudio.dto;

import com.beautystudio.model.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

public final class Dtos {
    private Dtos() {}

    private static final String PWD_REGEX = "^(?=.*[A-Za-z])(?=.*\\d).+$";
    private static final String PWD_MSG = "must contain at least one letter and one digit";
    private static final String PHONE_REGEX = "^\\+?[0-9 ]{6,20}$";

    // ---- auth / users ----
    public record RegisterRequest(
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(min = 8, max = 72) @Pattern(regexp = PWD_REGEX, message = PWD_MSG) String password,
            @NotBlank @Size(max = 100) String firstName,
            @NotBlank @Size(max = 100) String lastName,
            @Pattern(regexp = PHONE_REGEX, message = "invalid phone number") String phone) {}

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}

    public record AuthResponse(String token, String tokenType, long expiresInMs, UserResponse user) {}

    public record UserResponse(Long id, String email, String firstName, String lastName, String phone,
                               String profileImageUrl, Instant registeredAt, Role role) {}

    public record UpdateProfileRequest(@NotBlank @Size(max = 100) String firstName,
                                       @NotBlank @Size(max = 100) String lastName,
                                       @Pattern(regexp = PHONE_REGEX, message = "invalid phone number") String phone) {}

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8, max = 72) @Pattern(regexp = PWD_REGEX, message = PWD_MSG) String newPassword) {}

    public record RoleUpdateRequest(@NotNull Role role) {}

    // ---- catalog ----
    public record CategoryRequest(@NotBlank @Size(max = 80) String name) {}
    public record CategoryResponse(Long id, String name) {}

    public record ServiceRequest(
            @NotNull ServiceType type,
            @NotBlank @Size(max = 150) String name,
            @Size(max = 1000) String description,
            @NotNull Long categoryId,
            @NotNull @DecimalMin("0.01") @Digits(integer = 8, fraction = 2) BigDecimal price,
            @Min(15) @Max(480) int durationMinutes,
            Boolean active,
            NailTechnique nailTechnique, Boolean nailArtIncluded,
            LashStyle lashStyle, Boolean refill, @Size(max = 20) String curl) {}

    public record ServiceResponse(Long id, ServiceType type, String name, String description, BigDecimal price,
                                  int durationMinutes, boolean active, CategoryResponse category,
                                  NailTechnique nailTechnique, Boolean nailArtIncluded,
                                  LashStyle lashStyle, Boolean refill, String curl) {}

    public record ServiceSummary(Long id, String name) {}

    public record PriceResponse(Long serviceId, String serviceName, BigDecimal basePrice, String baseCurrency,
                                String currency, BigDecimal convertedPrice, BigDecimal rate, LocalDate rateDate,
                                String source) {}

    // ---- staff ----
    public record StaffResponse(Long id, String firstName, String lastName, String profileImageUrl,
                                List<ServiceSummary> services, double averageRating, long reviews) {}

    public record StaffServicesRequest(@NotNull Set<Long> serviceIds) {}

    public record WorkingHoursEntry(@NotNull DayOfWeek dayOfWeek, @NotNull LocalTime startTime,
                                    @NotNull LocalTime endTime) {}

    public record WorkingHoursRequest(@NotNull @Size(max = 7) List<@Valid WorkingHoursEntry> schedule) {}

    public record AvailabilityResponse(LocalDate date, boolean publicHoliday, String holidayName,
                                       List<String> slots) {}

    // ---- appointments ----
    public record AppointmentRequest(@NotNull Long serviceId, @NotNull Long staffId,
                                     @NotNull LocalDateTime startTime, @Size(max = 500) String notes) {}

    public record StatusUpdateRequest(@NotNull AppointmentStatus status) {}

    public record AppointmentResponse(Long id, Long serviceId, String serviceName, Long clientId,
                                      String clientName, String clientPhone, Long staffId, String staffName,
                                      LocalDateTime startTime, LocalDateTime endTime, AppointmentStatus status,
                                      BigDecimal price, String notes, Instant createdAt) {}

    // ---- reviews ----
    public record ReviewRequest(@Min(1) @Max(5) int rating, @Size(max = 1000) String content) {}

    public record ReviewResponse(Long id, Long appointmentId, Long staffId, String serviceName, String clientName,
                                 int rating, String content, Instant createdAt) {}

    public record RatingSummary(double average, long count) {}

    // ---- stats ----
    public record ServicePerformance(Long serviceId, String name, long completed, BigDecimal revenue) {}
    public record CategoryRevenue(String category, long appointments, BigDecimal revenue) {}
    public record MonthlyRevenue(String month, BigDecimal revenue) {}
    public record StaffRating(Long staffId, String name, double averageRating, long reviews) {}

    // ---- pagination ----
    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
        public static <T> PageResponse<T> from(Page<T> p) {
            return new PageResponse<>(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
        }
    }
}
