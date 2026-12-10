package com.akash.splitify.group_service.repository;

import com.akash.splitify.group_service.entity.GroupMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GroupMemberRepository extends JpaRepository<GroupMember, Long> {

    boolean existsByGroupIdAndUserId(Long groupId, Long userId);

    List<GroupMember> findByGroupId(Long groupId);

    GroupMember findByGroupIdAndUserId(Long groupId, Long userId);
}