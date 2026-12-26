package com.beautystudio.service;

import com.beautystudio.client.CurrencyClient;
import com.beautystudio.config.CurrentUser;
import com.beautystudio.dto.Dtos.*;
import com.beautystudio.dto.Mappers;
import com.beautystudio.exception.ApiException;
import com.beautystudio.model.*;
import com.beautystudio.repository.*;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Categories and treatments (nail / lash services). */
@Service
@RequiredArgsConstructor
@Transactional
public class CatalogService {
    private static final Set<String> SORTABLE = Set.of("name", "price", "durationMinutes", "createdAt");

    private final CategoryRepository categories;
    private final BeautyServiceRepository services;
    private final AppointmentRepository appointments;
    private final UserRepository users;
    private final CurrencyClient currencyClient;
    private final CurrentUser currentUser;

    @Value("${app.studio.currency}")
    private String baseCurrency;

    // ---------- categories ----------
    @Transactional(readOnly = true)
    public List<CategoryResponse> listCategories() {
        return categories.findAll(Sort.by("name")).stream().map(Mappers::category).toList();
    }

    public CategoryResponse createCategory(CategoryRequest r) {
        String name = r.name().trim();
        if (categories.existsByNameIgnoreCase(name)) throw ApiException.conflict("Category already exists");
        Category c = new Category();
        c.setName(name);
        return Mappers.category(categories.save(c));
    }

    public CategoryResponse updateCategory(Long id, CategoryRequest r) {
        Category c = categories.findById(id).orElseThrow(() -> ApiException.notFound("Category not found"));
        String name = r.name().trim();
        if (!c.getName().equalsIgnoreCase(name) && categories.existsByNameIgnoreCase(name))
            throw ApiException.conflict("Category already exists");
        c.setName(name);
        return Mappers.category(categories.save(c));
    }

    public void deleteCategory(Long id) {
        Category c = categories.findById(id).orElseThrow(() -> ApiException.notFound("Category not found"));
        if (services.existsByCategoryId(id)) throw ApiException.conflict("Category is used by existing services");
        categories.delete(c);
    }

    // ---------- services ----------
    @Transactional(readOnly = true)
    public PageResponse<ServiceResponse> search(String q, ServiceType type, Long categoryId, BigDecimal minPrice,
                                                BigDecimal maxPrice, Integer maxDuration, boolean includeInactive,
                                                int page, int size, String sortBy, String direction) {
        boolean withInactive = includeInactive && currentUser.callerIsAdmin();
        Specification<BeautyService> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (!withInactive) p.add(cb.isTrue(root.get("active")));
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                p.add(cb.or(cb.like(cb.lower(root.get("name")), like),
                        cb.like(cb.lower(root.get("description")), like)));
            }
            if (type != null)
                p.add(root.type().in(type == ServiceType.NAIL ? NailService.class : LashService.class));
            if (categoryId != null) p.add(cb.equal(root.get("category").get("id"), categoryId));
            if (minPrice != null) p.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
            if (maxPrice != null) p.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
            if (maxDuration != null) p.add(cb.lessThanOrEqualTo(root.get("durationMinutes"), maxDuration));
            return cb.and(p.toArray(new Predicate[0]));
        };
        String field = SORTABLE.contains(sortBy) ? sortBy : "name";
        Sort sort = "desc".equalsIgnoreCase(direction) ? Sort.by(field).descending() : Sort.by(field).ascending();
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), sort);
        return PageResponse.from(services.findAll(spec, pageable).map(Mappers::service));
    }

    @Transactional(readOnly = true)
    public ServiceResponse get(Long id) { return Mappers.service(find(id)); }

    public ServiceResponse create(ServiceRequest r) {
        BeautyService s;
        if (r.type() == ServiceType.NAIL) {
            if (r.nailTechnique() == null) throw ApiException.badRequest("nailTechnique is required for nail services");
            NailService n = new NailService();
            n.setTechnique(r.nailTechnique());
            n.setNailArtIncluded(Boolean.TRUE.equals(r.nailArtIncluded()));
            s = n;
        } else {
            if (r.lashStyle() == null) throw ApiException.badRequest("lashStyle is required for lash services");
            LashService l = new LashService();
            l.setStyle(r.lashStyle());
            l.setRefill(Boolean.TRUE.equals(r.refill()));
            l.setCurl(r.curl());
            s = l;
        }
        apply(s, r);
        return Mappers.service(services.save(s));
    }

    public ServiceResponse update(Long id, ServiceRequest r) {
        BeautyService s = (BeautyService) org.hibernate.Hibernate.unproxy(find(id));
        if (s instanceof NailService n) {
            if (r.type() != ServiceType.NAIL) throw ApiException.badRequest("Service type cannot be changed");
            if (r.nailTechnique() == null) throw ApiException.badRequest("nailTechnique is required for nail services");
            n.setTechnique(r.nailTechnique());
            n.setNailArtIncluded(Boolean.TRUE.equals(r.nailArtIncluded()));
        } else if (s instanceof LashService l) {
            if (r.type() != ServiceType.LASH) throw ApiException.badRequest("Service type cannot be changed");
            if (r.lashStyle() == null) throw ApiException.badRequest("lashStyle is required for lash services");
            l.setStyle(r.lashStyle());
            l.setRefill(Boolean.TRUE.equals(r.refill()));
            l.setCurl(r.curl());
        }
        apply(s, r);
        return Mappers.service(services.save(s));
    }

    public void delete(Long id) {
        BeautyService s = find(id);
        if (appointments.existsByServiceId(id))
            throw ApiException.conflict("Service has appointments: deactivate it instead (active=false)");
        users.removeServiceFromAllStaff(id);
        services.delete(s);
    }

    private void apply(BeautyService s, ServiceRequest r) {
        Category c = categories.findById(r.categoryId()).orElseThrow(() -> ApiException.notFound("Category not found"));
        s.setName(r.name().trim());
        s.setDescription(r.description());
        s.setPrice(r.price());
        s.setDurationMinutes(r.durationMinutes());
        s.setActive(r.active() == null || r.active());
        s.setCategory(c);
    }

    private BeautyService find(Long id) {
        return services.findById(id).orElseThrow(() -> ApiException.notFound("Service not found"));
    }

    // ---------- price conversion (Frankfurter API) ----------
    @Transactional(readOnly = true)
    public PriceResponse price(Long id, String currency) {
        String target = currency == null ? baseCurrency : currency.trim().toUpperCase();
        if (!target.matches("^[A-Z]{3}$")) throw ApiException.badRequest("currency must be a 3-letter ISO code");
        BeautyService s = find(id);
        if (target.equals(baseCurrency))
            return new PriceResponse(s.getId(), s.getName(), s.getPrice(), baseCurrency, target, s.getPrice(),
                    BigDecimal.ONE, null, "base currency");
        var rate = currencyClient.rate(baseCurrency, target)
                .orElseThrow(() -> ApiException.unavailable("Exchange rate service temporarily unavailable"));
        BigDecimal converted = s.getPrice().multiply(rate.rate()).setScale(2, RoundingMode.HALF_UP);
        return new PriceResponse(s.getId(), s.getName(), s.getPrice(), baseCurrency, target, converted,
                rate.rate(), rate.date(), "Frankfurter (ECB)");
    }
}
