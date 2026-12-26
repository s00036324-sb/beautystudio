package com.beautystudio.controller;

import com.beautystudio.dto.Dtos.*;
import com.beautystudio.model.ServiceType;
import com.beautystudio.service.CatalogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class CatalogController {
    private final CatalogService catalog;

    // ---- categories ----
    @GetMapping("/api/categories")
    public List<CategoryResponse> categories() { return catalog.listCategories(); }

    @PostMapping("/api/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse createCategory(@Valid @RequestBody CategoryRequest r) { return catalog.createCategory(r); }

    @PutMapping("/api/categories/{id}")
    public CategoryResponse updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest r) {
        return catalog.updateCategory(id, r);
    }

    @DeleteMapping("/api/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable Long id) { catalog.deleteCategory(id); }

    // ---- services ----
    @GetMapping("/api/services")
    public PageResponse<ServiceResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) ServiceType type,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Integer maxDuration,
            @RequestParam(defaultValue = "false") boolean includeInactive,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String direction) {
        return catalog.search(q, type, categoryId, minPrice, maxPrice, maxDuration, includeInactive,
                page, size, sortBy, direction);
    }

    @GetMapping("/api/services/{id}")
    public ServiceResponse get(@PathVariable Long id) { return catalog.get(id); }

    @GetMapping("/api/services/{id}/price")
    public PriceResponse price(@PathVariable Long id, @RequestParam(required = false) String currency) {
        return catalog.price(id, currency);
    }

    @PostMapping("/api/services")
    @ResponseStatus(HttpStatus.CREATED)
    public ServiceResponse create(@Valid @RequestBody ServiceRequest r) { return catalog.create(r); }

    @PutMapping("/api/services/{id}")
    public ServiceResponse update(@PathVariable Long id, @Valid @RequestBody ServiceRequest r) {
        return catalog.update(id, r);
    }

    @DeleteMapping("/api/services/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { catalog.delete(id); }
}
