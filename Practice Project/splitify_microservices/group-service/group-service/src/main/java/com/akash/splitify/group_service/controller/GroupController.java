package com.akash.splitify.group_service.controller;

import com.akash.splitify.group_service.dto.GroupRequest;
import com.akash.splitify.group_service.dto.GroupResponse;
import com.akash.splitify.group_service.dto.InviteRequest;
import com.akash.splitify.group_service.dto.InviteResponse;
import com.akash.splitify.group_service.dto.MemberRequest;
import com.akash.splitify.group_service.service.GroupService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/groups")
public class GroupController {

    @Autowired
    private GroupService groupService;

    @PostMapping
    public GroupResponse createGroup(
            @Valid @RequestBody GroupRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        return groupService.createGroup(request, currentUserId);
    }

    @GetMapping
    public List<GroupResponse> getAllGroups(
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        return groupService.getAllGroups(currentUserId);
    }

    @GetMapping("/{id}")
    public GroupResponse getGroupById(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        return groupService.getGroupById(id, currentUserId);
    }

    @PostMapping("/{id}/members")
    public GroupResponse addMember(
            @PathVariable Long id,
            @Valid @RequestBody MemberRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        return groupService.addMember(id, request, currentUserId);
    }

    @GetMapping("/{id}/members")
    public List<Long> getMembers(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        return groupService.getMembers(id, currentUserId);
    }

    @DeleteMapping("/{id}/members/{userId}")
    public String removeMember(
            @PathVariable Long id,
            @PathVariable Long userId,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        groupService.removeMember(id, userId, currentUserId);
        return "Member removed";
    }

    // used by expense-service and settlement-service
    @GetMapping("/{groupId}/members/{userId}")
    public Boolean isMember(@PathVariable Long groupId, @PathVariable Long userId) {
        return groupService.isMember(groupId, userId);
    }

    @DeleteMapping("/{id}")
    public String deleteGroup(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        groupService.deleteGroup(id, currentUserId);
        return "Group deleted";
    }

    @PostMapping("/{id}/invites")
    public InviteResponse createInvite(
            @PathVariable Long id,
            @Valid @RequestBody InviteRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        return groupService.createInvite(id, request, currentUserId);
    }

    @GetMapping("/{id}/invites")
    public List<InviteResponse> listGroupInvites(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        return groupService.listGroupInvites(id, currentUserId);
    }

    @PostMapping("/{id}/invites/{token}/resend")
    public InviteResponse resendInvite(
            @PathVariable Long id,
            @PathVariable String token,
            @RequestBody(required = false) InviteRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        String requestedFrontendUrl = request != null ? request.getFrontendUrl() : null;
        return groupService.resendInvite(id, token, requestedFrontendUrl, currentUserId);
    }

    @GetMapping("/invites/{token}")
    public InviteResponse getInvite(@PathVariable String token) {
        return groupService.getInvite(token);
    }

    @PostMapping("/invites/{token}/accept")
    public GroupResponse acceptInvite(
            @PathVariable String token,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId,
            @RequestParam(value = "userId", required = false) Long paramUserId) {
        Long resolvedUserId = headerUserId != null ? headerUserId : paramUserId;
        return groupService.acceptInvite(token, resolvedUserId);
    }
}
