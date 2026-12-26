package com.akash.splitify.core_service.repository;

import com.akash.splitify.core_service.entity.SplitGroup;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GroupRepository extends JpaRepository<SplitGroup, Long> {
}