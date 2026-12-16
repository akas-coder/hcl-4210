package com.akash.splitify.group_service;

import com.akash.splitify.group_service.client.BalanceClient;
import com.akash.splitify.group_service.client.NotificationClient;
import com.akash.splitify.group_service.client.UserClient;
import com.akash.splitify.group_service.dto.InviteRequest;
import com.akash.splitify.group_service.dto.MemberRequest;
import com.akash.splitify.group_service.dto.UserBalanceDto;
import com.akash.splitify.group_service.dto.UserResponse;
import com.akash.splitify.group_service.entity.GroupInvite;
import com.akash.splitify.group_service.entity.GroupMember;
import com.akash.splitify.group_service.entity.SplitGroup;
import com.akash.splitify.group_service.repository.GroupInviteRepository;
import com.akash.splitify.group_service.repository.GroupMemberRepository;
import com.akash.splitify.group_service.repository.GroupRepository;
import com.akash.splitify.group_service.service.GroupService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GroupServiceTest {

    @Mock
    private GroupRepository groupRepository;
    @Mock
    private GroupMemberRepository groupMemberRepository;
    @Mock
    private GroupInviteRepository groupInviteRepository;
    @Mock
    private UserClient userClient;
    @Mock
    private BalanceClient balanceClient;
    @Mock
    private NotificationClient notificationClient;

    @InjectMocks
    private GroupService groupService;

    @Test
    void preventDuplicateMembership() {
        SplitGroup group = new SplitGroup();
        group.setId(1L);
        group.setName("Goa Trip");
        group.setCreatedBy(1L);

        UserResponse user = new UserResponse();
        user.setId(2L);
        user.setName("Rahul");

        when(groupRepository.findById(1L)).thenReturn(Optional.of(group));
        when(groupMemberRepository.existsByGroupIdAndUserId(1L, 1L)).thenReturn(true);
        when(groupMemberRepository.existsByGroupIdAndUserId(1L, 2L)).thenReturn(true);
        when(userClient.getUserById(2L)).thenReturn(user);

        MemberRequest req = new MemberRequest();
        req.setUserId(2L);

        assertThrows(RuntimeException.class, () -> groupService.addMember(1L, req, 1L));
    }

    @Test
    void rejectExpiredInviteToken() {
        GroupInvite invite = new GroupInvite();
        invite.setToken("expired-token");
        invite.setGroupId(1L);
        invite.setAccepted(false);
        invite.setExpiresAt(LocalDateTime.now().minusHours(1));

        when(groupInviteRepository.findByToken("expired-token")).thenReturn(Optional.of(invite));

        assertThrows(RuntimeException.class, () -> groupService.acceptInvite("expired-token", 2L));
    }

    @Test
    void preventDuplicateActiveInvite() {
        SplitGroup group = new SplitGroup();
        group.setId(1L);
        group.setName("Goa Trip");

        when(groupRepository.findById(1L)).thenReturn(Optional.of(group));
        when(groupMemberRepository.existsByGroupIdAndUserId(1L, 1L)).thenReturn(true);
        when(groupInviteRepository.existsByGroupIdAndEmailIgnoreCaseAndAcceptedFalseAndExpiresAtAfter(
                eq(1L), eq("rahul@example.com"), any(LocalDateTime.class))).thenReturn(true);

        InviteRequest req = new InviteRequest();
        req.setEmail("rahul@example.com");

        assertThrows(RuntimeException.class, () -> groupService.createInvite(1L, req, 1L));
    }

    @Test
    void preventRemovingMemberWithUnsettledBalance() {
        SplitGroup group = new SplitGroup();
        group.setId(1L);
        group.setCreatedBy(1L);

        GroupMember gm = new GroupMember();
        gm.setGroupId(1L);
        gm.setUserId(2L);

        UserBalanceDto bal = new UserBalanceDto();
        bal.setUserId(2L);
        bal.setNetAmount(new BigDecimal("-500.00"));

        when(groupRepository.findById(1L)).thenReturn(Optional.of(group));
        when(groupMemberRepository.existsByGroupIdAndUserId(1L, 1L)).thenReturn(true);
        when(groupMemberRepository.findByGroupIdAndUserId(1L, 2L)).thenReturn(gm);
        when(balanceClient.getUserBalance(1L, 2L)).thenReturn(bal);

        assertThrows(RuntimeException.class, () -> groupService.removeMember(1L, 2L, 1L));
        verify(groupMemberRepository, never()).delete(any());
    }

    @Test
    void resendInviteUsesRequestedFrontendUrlAndNewDedupeKey() {
        SplitGroup group = new SplitGroup();
        group.setId(1L);
        group.setName("Goa Trip");

        GroupInvite invite = new GroupInvite();
        invite.setToken("tok-123");
        invite.setGroupId(1L);
        invite.setEmail("rahul@example.com");
        invite.setAccepted(false);
        invite.setExpiresAt(LocalDateTime.now().minusDays(1));

        UserResponse inviter = new UserResponse();
        inviter.setId(1L);
        inviter.setName("Akash");

        when(groupRepository.findById(1L)).thenReturn(Optional.of(group));
        when(groupMemberRepository.existsByGroupIdAndUserId(1L, 1L)).thenReturn(true);
        when(groupInviteRepository.findByToken("tok-123")).thenReturn(Optional.of(invite));
        when(groupInviteRepository.save(any(GroupInvite.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userClient.getUserById(1L)).thenReturn(inviter);

        var res = groupService.resendInvite(1L, "tok-123", "http://192.168.1.50:5173/", 1L);

        assertEquals("tok-123", res.getToken());
        assertTrue(res.getExpiresAt().isAfter(LocalDateTime.now().plusDays(6)));
        verify(notificationClient).send(argThat(req ->
                req.getEmailBody().contains("http://192.168.1.50:5173/invite/tok-123")
                        && req.getDedupeKey().startsWith("INVITE-tok-123-RESEND-")
        ));
    }

    @Test
    void resendInviteRejectsAcceptedInvite() {
        SplitGroup group = new SplitGroup();
        group.setId(1L);

        GroupInvite invite = new GroupInvite();
        invite.setToken("tok-accepted");
        invite.setGroupId(1L);
        invite.setAccepted(true);

        when(groupRepository.findById(1L)).thenReturn(Optional.of(group));
        when(groupMemberRepository.existsByGroupIdAndUserId(1L, 1L)).thenReturn(true);
        when(groupInviteRepository.findByToken("tok-accepted")).thenReturn(Optional.of(invite));

        assertThrows(RuntimeException.class, () -> groupService.resendInvite(1L, "tok-accepted", null, 1L));
        verify(notificationClient, never()).send(any());
    }
}
