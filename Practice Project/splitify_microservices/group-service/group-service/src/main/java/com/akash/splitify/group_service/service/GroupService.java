 package com.akash.splitify.group_service.service;

import com.akash.splitify.group_service.client.BalanceClient;
import com.akash.splitify.group_service.client.NotificationClient;
import com.akash.splitify.group_service.client.UserClient;
import com.akash.splitify.group_service.dto.GroupRequest;
import com.akash.splitify.group_service.dto.GroupResponse;
import com.akash.splitify.group_service.dto.InviteRequest;
import com.akash.splitify.group_service.dto.InviteResponse;
import com.akash.splitify.group_service.dto.MemberRequest;
import com.akash.splitify.group_service.dto.SendNotificationRequest;
import com.akash.splitify.group_service.dto.UserBalanceDto;
import com.akash.splitify.group_service.dto.UserResponse;
import com.akash.splitify.group_service.entity.GroupInvite;
import com.akash.splitify.group_service.entity.GroupMember;
import com.akash.splitify.group_service.entity.SplitGroup;
import com.akash.splitify.group_service.exception.ResourceNotFoundException;
import com.akash.splitify.group_service.repository.GroupInviteRepository;
import com.akash.splitify.group_service.repository.GroupMemberRepository;
import com.akash.splitify.group_service.repository.GroupRepository;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class GroupService {

    private static final Logger log = LoggerFactory.getLogger(GroupService.class);

    @Autowired
    private GroupRepository groupRepository;

    @Autowired
    private GroupMemberRepository groupMemberRepository;

    @Autowired
    private GroupInviteRepository groupInviteRepository;

    @Autowired
    private UserClient userClient;

    @Autowired
    private BalanceClient balanceClient;

    @Autowired
    private NotificationClient notificationClient;

    @Value("${splitify.frontend.url:http://localhost:5173}")
    private String frontendUrl;

    @Transactional
    public GroupResponse createGroup(GroupRequest request, Long authenticatedUserId) {
        Long creatorId = authenticatedUserId != null ? authenticatedUserId : request.getCreatedBy();
        if (creatorId == null) {
            throw new RuntimeException("Creator user is required");
        }
        checkUserExists(creatorId);

        SplitGroup group = new SplitGroup();
        group.setName(request.getName());
        group.setDescription(request.getDescription());
        group.setCreatedBy(creatorId);
        group.setCreatedAt(LocalDateTime.now());

        SplitGroup saved = groupRepository.save(group);
        saveMember(saved.getId(), creatorId);

        return toResponse(saved);
    }

    public GroupResponse getGroupById(Long id, Long authenticatedUserId) {
        SplitGroup group = findGroup(id);
        if (authenticatedUserId != null && !groupMemberRepository.existsByGroupIdAndUserId(id, authenticatedUserId)) {
            throw new RuntimeException("You are not authorized to access this group");
        }
        return toResponse(group);
    }

    public List<GroupResponse> getAllGroups(Long authenticatedUserId) {
        List<SplitGroup> groups = groupRepository.findAll();
        List<GroupResponse> result = new ArrayList<>();

        for (SplitGroup group : groups) {
            if (authenticatedUserId == null || groupMemberRepository.existsByGroupIdAndUserId(group.getId(), authenticatedUserId)) {
                result.add(toResponse(group));
            }
        }
        return result;
    }

    @Transactional
    public GroupResponse addMember(Long groupId, MemberRequest request, Long authenticatedUserId) {
        SplitGroup group = findGroup(groupId);
        ensureMember(groupId, authenticatedUserId);

        UserResponse addedUser = getUserOrThrow(request.getUserId());

        if (groupMemberRepository.existsByGroupIdAndUserId(groupId, request.getUserId())) {
            throw new RuntimeException("User is already a member of this group");
        }

        saveMember(groupId, request.getUserId());
        notifyMemberJoined(group, addedUser);
        return toResponse(group);
    }

    public List<Long> getMembers(Long groupId, Long authenticatedUserId) {
        findGroup(groupId);
        ensureMember(groupId, authenticatedUserId);
        return getMemberIds(groupId);
    }

    @Transactional
    public void removeMember(Long groupId, Long userId, Long authenticatedUserId) {
        SplitGroup group = findGroup(groupId);
        ensureMember(groupId, authenticatedUserId);

        if (authenticatedUserId != null
                && !group.getCreatedBy().equals(authenticatedUserId)
                && !authenticatedUserId.equals(userId)) {
            throw new RuntimeException("Only the group creator or the member themselves can remove this member");
        }

        GroupMember member = groupMemberRepository.findByGroupIdAndUserId(groupId, userId);
        if (member == null) {
            throw new ResourceNotFoundException("User " + userId + " is not a member of group " + groupId);
        }

        // Prevent removal when outstanding balances exist
        try {
            UserBalanceDto balance = balanceClient.getUserBalance(groupId, userId);
            if (balance != null && balance.getNetAmount() != null
                    && balance.getNetAmount().compareTo(BigDecimal.ZERO) != 0) {
                throw new RuntimeException("Cannot remove member with unsettled balance (" + balance.getNetAmount() + "). Settle all balances first.");
            }
        } catch (FeignException ex) {
            log.warn("Could not verify member balance with balance-service for group {}: {}", groupId, ex.getMessage());
        }

        groupMemberRepository.delete(member);
    }

    public boolean isMember(Long groupId, Long userId) {
        findGroup(groupId);
        return groupMemberRepository.existsByGroupIdAndUserId(groupId, userId);
    }

    @Transactional
    public void deleteGroup(Long groupId, Long authenticatedUserId) {
        SplitGroup group = findGroup(groupId);
        if (authenticatedUserId != null && !group.getCreatedBy().equals(authenticatedUserId)) {
            throw new RuntimeException("Only the group creator can delete this group");
        }
        List<GroupMember> members = groupMemberRepository.findByGroupId(groupId);
        groupMemberRepository.deleteAll(members);
        List<GroupInvite> invites = groupInviteRepository.findByGroupId(groupId);
        groupInviteRepository.deleteAll(invites);
        groupRepository.delete(group);
    }

    @Transactional
    public InviteResponse createInvite(Long groupId, InviteRequest request, Long authenticatedUserId) {
        SplitGroup group = findGroup(groupId);
        ensureMember(groupId, authenticatedUserId);

        String email = request.getEmail().trim().toLowerCase();
        LocalDateTime now = LocalDateTime.now();

        if (groupInviteRepository.existsByGroupIdAndEmailIgnoreCaseAndAcceptedFalseAndExpiresAtAfter(groupId, email, now)) {
            throw new RuntimeException("An active invitation already exists for " + email);
        }

        Long inviterId = authenticatedUserId != null ? authenticatedUserId : request.getInvitedBy();
        UserResponse inviter = inviterId != null ? safeGetUser(inviterId) : null;

        GroupInvite invite = new GroupInvite();
        invite.setToken(UUID.randomUUID().toString());
        invite.setGroupId(groupId);
        invite.setEmail(email);
        invite.setInvitedBy(inviterId);
        invite.setAccepted(false);
        invite.setCreatedAt(now);
        invite.setExpiresAt(now.plusDays(7));

        GroupInvite saved = groupInviteRepository.save(invite);

        String baseFrontendUrl = resolveFrontendUrl(request.getFrontendUrl());
        String inviteLink = baseFrontendUrl + "/invite/" + saved.getToken();
        String inviterName = inviter != null ? inviter.getName() : "A Splitify member";
        sendInviteNotification(saved, group, inviterName, inviteLink, false);

        return toInviteResponse(saved, group);
    }

    public List<InviteResponse> listGroupInvites(Long groupId, Long authenticatedUserId) {
        SplitGroup group = findGroup(groupId);
        ensureMember(groupId, authenticatedUserId);
        List<GroupInvite> invites = groupInviteRepository.findByGroupIdAndAcceptedFalseOrderByCreatedAtDesc(groupId);
        List<InviteResponse> responses = new ArrayList<>();
        for (GroupInvite invite : invites) {
            responses.add(toInviteResponse(invite, group));
        }
        return responses;
    }

    @Transactional
    public InviteResponse resendInvite(Long groupId, String token, String requestedFrontendUrl, Long authenticatedUserId) {
        SplitGroup group = findGroup(groupId);
        ensureMember(groupId, authenticatedUserId);

        GroupInvite invite = groupInviteRepository.findByToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Invite not found"));
        if (!groupId.equals(invite.getGroupId())) {
            throw new RuntimeException("Invitation does not belong to this group");
        }
        if (invite.isAccepted()) {
            throw new RuntimeException("This invitation has already been accepted");
        }

        LocalDateTime now = LocalDateTime.now();
        invite.setExpiresAt(now.plusDays(7));
        GroupInvite saved = groupInviteRepository.save(invite);

        Long inviterId = authenticatedUserId != null ? authenticatedUserId : saved.getInvitedBy();
        UserResponse inviter = inviterId != null ? safeGetUser(inviterId) : null;
        String inviterName = inviter != null ? inviter.getName() : "A Splitify member";
        String baseFrontendUrl = resolveFrontendUrl(requestedFrontendUrl);
        String inviteLink = baseFrontendUrl + "/invite/" + saved.getToken();

        sendInviteNotification(saved, group, inviterName, inviteLink, true);

        return toInviteResponse(saved, group);
    }

    public InviteResponse getInvite(String token) {
        GroupInvite invite = groupInviteRepository.findByToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Invite not found"));
        if (invite.getExpiresAt() != null && invite.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("This invitation link has expired");
        }
        SplitGroup group = findGroup(invite.getGroupId());
        return toInviteResponse(invite, group);
    }

    @Transactional
    public GroupResponse acceptInvite(String token, Long userId) {
        if (userId == null) {
            throw new RuntimeException("Authentication is required to accept an invite");
        }
        GroupInvite invite = groupInviteRepository.findByToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Invite not found"));
        if (invite.isAccepted()) {
            throw new RuntimeException("This invitation has already been accepted");
        }
        if (invite.getExpiresAt() != null && invite.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("This invitation link has expired");
        }

        SplitGroup group = findGroup(invite.getGroupId());
        UserResponse joiningUser = getUserOrThrow(userId);

        if (groupMemberRepository.existsByGroupIdAndUserId(group.getId(), userId)) {
            throw new RuntimeException("You are already a member of this group");
        }

        saveMember(group.getId(), userId);
        invite.setAccepted(true);
        groupInviteRepository.save(invite);

        notifyMemberJoined(group, joiningUser);
        return toResponse(group);
    }

    private void ensureMember(Long groupId, Long authenticatedUserId) {
        if (authenticatedUserId != null && !groupMemberRepository.existsByGroupIdAndUserId(groupId, authenticatedUserId)) {
            throw new RuntimeException("You are not a member of this group");
        }
    }

    private String resolveFrontendUrl(String requestedFrontendUrl) {
        if (requestedFrontendUrl != null && !requestedFrontendUrl.isBlank()) {
            String trimmed = requestedFrontendUrl.trim();
            if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                return trimmed.replaceAll("/+$", "");
            }
        }
        if (frontendUrl != null && !frontendUrl.isBlank()) {
            return frontendUrl.trim().replaceAll("/+$", "");
        }
        return "http://localhost:5173";
    }

    private void sendInviteNotification(GroupInvite invite, SplitGroup group, String inviterName, String inviteLink, boolean isResend) {
        try {
            SendNotificationRequest req = new SendNotificationRequest();
            req.setRecipientEmail(invite.getEmail());
            req.setType("GROUP_INVITE");
            req.setTitle("Group Invitation: " + group.getName());
            req.setMessage(inviterName + " invited you to join \"" + group.getName() + "\" on Splitify.");
            req.setEmailSubject("You're invited to join " + group.getName() + " on Splitify");
            req.setEmailBody(
                    "Hello,\n\n" +
                    inviterName + " invited you to join the group \"" + group.getName() + "\" on Splitify.\n\n" +
                    "Accept your invitation using this link (valid for 7 days):\n" + inviteLink + "\n\n" +
                    "If you don't have a Splitify account yet, you can register using the link above and join automatically."
            );
            req.setGroupId(group.getId());
            req.setSendEmail(true);
            String dedupeKey = isResend
                    ? "INVITE-" + invite.getToken() + "-RESEND-" + System.currentTimeMillis()
                    : "INVITE-" + invite.getToken();
            req.setDedupeKey(dedupeKey);
            notificationClient.send(req);
        } catch (Exception ex) {
            log.warn("Failed to send invite notification for {}: {}", invite.getEmail(), ex.getMessage());
        }
    }

    private void notifyMemberJoined(SplitGroup group, UserResponse joiningUser) {
        List<Long> memberIds = getMemberIds(group.getId());
        for (Long memberId : memberIds) {
            if (memberId.equals(joiningUser.getId())) {
                continue;
            }
            UserResponse member = safeGetUser(memberId);
            if (member == null) continue;
            try {
                SendNotificationRequest req = new SendNotificationRequest();
                req.setUserId(member.getId());
                req.setRecipientEmail(member.getEmail());
                req.setType("MEMBER_JOINED");
                req.setTitle("New member in " + group.getName());
                req.setMessage(joiningUser.getName() + " joined \"" + group.getName() + "\".");
                req.setEmailSubject(joiningUser.getName() + " joined " + group.getName());
                req.setEmailBody("Hello " + member.getName() + ",\n\n" + joiningUser.getName() + " joined your group \"" + group.getName() + "\" on Splitify.");
                req.setGroupId(group.getId());
                req.setSendEmail(true);
                req.setDedupeKey("JOIN-" + group.getId() + "-" + joiningUser.getId() + "-" + member.getId());
                notificationClient.send(req);
            } catch (Exception ex) {
                log.warn("Failed to notify member {} about join: {}", memberId, ex.getMessage());
            }
        }
    }

    private InviteResponse toInviteResponse(GroupInvite invite, SplitGroup group) {
        InviteResponse response = new InviteResponse();
        response.setToken(invite.getToken());
        response.setGroupId(group.getId());
        response.setGroupName(group.getName());
        response.setEmail(invite.getEmail());
        response.setInvitedBy(invite.getInvitedBy());
        response.setAccepted(invite.isAccepted());
        response.setCreatedAt(invite.getCreatedAt());
        response.setExpiresAt(invite.getExpiresAt());
        return response;
    }
//Service layer
    private SplitGroup findGroup(Long id) {
        SplitGroup group = groupRepository.findById(id).orElse(null);
        if (group == null) {
            throw new ResourceNotFoundException("Group not found with id " + id);
        }
        return group;
    }

    private void checkUserExists(Long userId) {
        getUserOrThrow(userId);
    }

    private UserResponse getUserOrThrow(Long userId) {
        try {
            return userClient.getUserById(userId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("User not found with id " + userId);
        }
    }

    private UserResponse safeGetUser(Long userId) {
        try {
            return userClient.getUserById(userId);
        } catch (Exception e) {
            return null;
        }
    }

    private void saveMember(Long groupId, Long userId) {
        GroupMember member = new GroupMember();
        member.setGroupId(groupId);
        member.setUserId(userId);
        member.setJoinedAt(LocalDateTime.now());
        groupMemberRepository.save(member);
    }

    private List<Long> getMemberIds(Long groupId) {
        List<GroupMember> members = groupMemberRepository.findByGroupId(groupId);
        List<Long> ids = new ArrayList<>();
        for (GroupMember member : members) {
            ids.add(member.getUserId());
        }
        return ids;
    }

    private GroupResponse toResponse(SplitGroup group) {
        GroupResponse response = new GroupResponse();
        response.setId(group.getId());
        response.setName(group.getName());
        response.setDescription(group.getDescription());
        response.setCreatedBy(group.getCreatedBy());
        response.setMemberIds(getMemberIds(group.getId()));
        return response;
    }
}
