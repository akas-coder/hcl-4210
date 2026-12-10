package com.akash.splitify.group_service.repository;

import com.akash.splitify.group_service.entity.SplitGroup;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GroupRepository extends JpaRepository<SplitGroup, Long> {
}