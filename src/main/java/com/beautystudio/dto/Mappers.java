package com.beautystudio.dto;

import com.beautystudio.dto.Dtos.*;
import com.beautystudio.model.*;
import org.hibernate.Hibernate;

public final class Mappers {
    private Mappers() {}

    public static UserResponse user(User u) {
        return new UserResponse(u.getId(), u.getEmail(), u.getFirstName(), u.getLastName(), u.getPhone(),
                u.getProfileImageUrl(), u.getRegisteredAt(), u.getRole());
    }

    public static CategoryResponse category(Category c) {
        return new CategoryResponse(c.getId(), c.getName());
    }

    public static ServiceResponse service(BeautyService raw) {
        BeautyService s = (BeautyService) Hibernate.unproxy(raw);
        ServiceType type = null;
        NailTechnique technique = null; Boolean art = null;
        LashStyle style = null; Boolean refill = null; String curl = null;
        if (s instanceof NailService n) {
            type = ServiceType.NAIL; technique = n.getTechnique(); art = n.isNailArtIncluded();
        } else if (s instanceof LashService l) {
            type = ServiceType.LASH; style = l.getStyle(); refill = l.isRefill(); curl = l.getCurl();
        }
        return new ServiceResponse(s.getId(), type, s.getName(), s.getDescription(), s.getPrice(),
                s.getDurationMinutes(), s.isActive(), category(s.getCategory()),
                technique, art, style, refill, curl);
    }

    public static AppointmentResponse appointment(Appointment a) {
        User c = a.getClient();
        User st = a.getStaff();
        return new AppointmentResponse(a.getId(), a.getService().getId(), a.getService().getName(),
                c.getId(), c.getFirstName() + " " + c.getLastName(), c.getPhone(),
                st.getId(), st.getFirstName() + " " + st.getLastName(),
                a.getStartTime(), a.getEndTime(), a.getStatus(), a.getPrice(), a.getNotes(), a.getCreatedAt());
    }

    public static ReviewResponse review(Review r) {
        Appointment a = r.getAppointment();
        return new ReviewResponse(r.getId(), a.getId(), a.getStaff().getId(), a.getService().getName(),
                a.getClient().getFirstName() + " " + a.getClient().getLastName(),
                r.getRating(), r.getContent(), r.getCreatedAt());
    }
}
