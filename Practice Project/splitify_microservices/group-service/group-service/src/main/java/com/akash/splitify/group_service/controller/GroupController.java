package com.akash.splitify.group_service.controller;

import com.akash.splitify.group_service.dto.GroupRequest;
import com.akash.splitify.group_service.dto.GroupResponse;
import com.akash.splitify.group_service.dto.MemberRequest;
import com.akash.splitify.group_service.service.GroupService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/groups")
public class GroupController {

    @Autowired
    private GroupService groupService;

    @PostMapping
    public GroupResponse createGroup(@Valid @RequestBody GroupRequest request) {
        return groupService.createGroup(request);
    }

    @GetMapping
    public List<GroupResponse> getAllGroups() {
        return groupService.getAllGroups();
    }

    @GetMapping("/{id}")
    public GroupResponse getGroupById(@PathVariable Long id) {
        return groupService.getGroupById(id);
    }

    @PostMapping("/{id}/members")
    public GroupResponse addMember(@PathVariable Long id, @Valid @RequestBody MemberRequest request) {
        return groupService.addMember(id, request);
    }

    @GetMapping("/{id}/members")
    public List<Long> getMembers(@PathVariable Long id) {
        return groupService.getMembers(id);
    }

    @DeleteMapping("/{id}/members/{userId}")
    public String removeMember(@PathVariable Long id, @PathVariable Long userId) {
        groupService.removeMember(id, userId);
        return "Member removed";
    }

    // used by expense-service and settlement-service
    @GetMapping("/{groupId}/members/{userId}")
    public Boolean isMember(@PathVariable Long groupId, @PathVariable Long userId) {
        return groupService.isMember(groupId, userId);
    }
}