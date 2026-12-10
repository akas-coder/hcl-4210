package com.akash.splitify.group_service.service;

import com.akash.splitify.group_service.client.UserClient;
import com.akash.splitify.group_service.dto.GroupRequest;
import com.akash.splitify.group_service.dto.GroupResponse;
import com.akash.splitify.group_service.dto.MemberRequest;
import com.akash.splitify.group_service.entity.GroupMember;
import com.akash.splitify.group_service.entity.SplitGroup;
import com.akash.splitify.group_service.exception.ResourceNotFoundException;
import com.akash.splitify.group_service.repository.GroupMemberRepository;
import com.akash.splitify.group_service.repository.GroupRepository;
import feign.FeignException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class GroupService {

    @Autowired
    private GroupRepository groupRepository;

    @Autowired
    private GroupMemberRepository groupMemberRepository;

    @Autowired
    private UserClient userClient;

    public GroupResponse createGroup(GroupRequest request) {
        checkUserExists(request.getCreatedBy());

        SplitGroup group = new SplitGroup();
        group.setName(request.getName());
        group.setDescription(request.getDescription());
        group.setCreatedBy(request.getCreatedBy());
        group.setCreatedAt(LocalDateTime.now());

        SplitGroup saved = groupRepository.save(group);

        // the creator becomes the first member
        saveMember(saved.getId(), request.getCreatedBy());

        return toResponse(saved);
    }

    public GroupResponse getGroupById(Long id) {
        SplitGroup group = findGroup(id);
        return toResponse(group);
    }

    public List<GroupResponse> getAllGroups() {
        List<SplitGroup> groups = groupRepository.findAll();
        List<GroupResponse> result = new ArrayList<>();

        for (SplitGroup group : groups) {
            result.add(toResponse(group));
        }
        return result;
    }

    public GroupResponse addMember(Long groupId, MemberRequest request) {
        SplitGroup group = findGroup(groupId);
        checkUserExists(request.getUserId());

        if (groupMemberRepository.existsByGroupIdAndUserId(groupId, request.getUserId())) {
            throw new RuntimeException("User is already a member of this group");
        }

        saveMember(groupId, request.getUserId());
        return toResponse(group);
    }

    public List<Long> getMembers(Long groupId) {
        findGroup(groupId);
        return getMemberIds(groupId);
    }

    public void removeMember(Long groupId, Long userId) {
        findGroup(groupId);

        GroupMember member = groupMemberRepository.findByGroupIdAndUserId(groupId, userId);
        if (member == null) {
            throw new ResourceNotFoundException("User " + userId + " is not a member of group " + groupId);
        }
        groupMemberRepository.delete(member);
    }

    // other services (expense, settlement) call this through Feign
    public boolean isMember(Long groupId, Long userId) {
        findGroup(groupId);
        return groupMemberRepository.existsByGroupIdAndUserId(groupId, userId);
    }

    private SplitGroup findGroup(Long id) {
        SplitGroup group = groupRepository.findById(id).orElse(null);
        if (group == null) {
            throw new ResourceNotFoundException("Group not found with id " + id);
        }
        return group;
    }

    // calls user-service; a 404 from it means the user does not exist
    private void checkUserExists(Long userId) {
        try {
            userClient.getUserById(userId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("User not found with id " + userId);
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