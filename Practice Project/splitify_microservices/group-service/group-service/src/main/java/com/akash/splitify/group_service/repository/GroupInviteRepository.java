package com.akash.splitify.group_service.repository;

import com.akash.splitify.group_service.entity.GroupInvite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface GroupInviteRepository extends JpaRepository<GroupInvite, Long> {

    Optional<GroupInvite> findByToken(String token);

    List<GroupInvite> findByGroupId(Long groupId);

    List<GroupInvite> findByGroupIdAndAcceptedFalseOrderByCreatedAtDesc(Long groupId);

    boolean existsByGroupIdAndEmailIgnoreCaseAndAcceptedFalseAndExpiresAtAfter(
            Long groupId, String email, LocalDateTime now);
}
