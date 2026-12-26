package com.beautystudio.repository;

import com.beautystudio.model.BeautyService;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface BeautyServiceRepository extends JpaRepository<BeautyService, Long>, JpaSpecificationExecutor<BeautyService> {
    boolean existsByCategoryId(Long categoryId);
}
