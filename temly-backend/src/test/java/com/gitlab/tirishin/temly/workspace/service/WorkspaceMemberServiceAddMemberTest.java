package com.gitlab.tirishin.temly.workspace.service;

import com.gitlab.tirishin.temly.common.exception.LimitExceededException;
import com.gitlab.tirishin.temly.limits.LimitsService;
import com.gitlab.tirishin.temly.security.WorkspaceContext;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.workspace.dto.AddMemberRequest;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceRole;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceMemberRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.MEMBER_LIMIT_REACHED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkspaceMemberServiceAddMemberTest {

    private static final Long WORKSPACE_ID = 1L;
    private static final Long OWNER_ID = 10L;
    private static final Long TARGET_ID = 20L;
    private static final String TARGET_EMAIL = "member@example.com";

    @Mock
    private LimitsService limitsService;

    @Mock
    private WorkspaceMemberRepository workspaceMemberRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private WorkspaceMemberService workspaceMemberService;

    @BeforeEach
    void setUp() {
        WorkspaceContextHolder.setContext(new WorkspaceContext(WORKSPACE_ID, WorkspaceRole.OWNER, false));
    }

    @AfterEach
    void tearDown() {
        WorkspaceContextHolder.clear();
    }

    @Test
    void shouldRejectBeforeSavingWhenMemberLimitIsReached() {
        stubOwnerAndNewUser();
        doThrow(new LimitExceededException(MEMBER_LIMIT_REACHED, "limit"))
                .when(limitsService).requireMemberLimitNotReached(any());

        LimitExceededException ex = assertThrows(LimitExceededException.class, () ->
                workspaceMemberService.addMember(OWNER_ID, WORKSPACE_ID,
                        new AddMemberRequest(TARGET_EMAIL, WorkspaceRole.MEMBER)));

        assertEquals(MEMBER_LIMIT_REACHED, ex.getErrorCode());
        verify(workspaceMemberRepository, never()).save(any());
    }

    @Test
    void shouldSaveMemberWhenLimitIsNotReached() {
        stubOwnerAndNewUser();
        when(workspaceMemberRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertNotNull(workspaceMemberService.addMember(OWNER_ID, WORKSPACE_ID,
                new AddMemberRequest(TARGET_EMAIL, WorkspaceRole.MEMBER)));
    }

    private void stubOwnerAndNewUser() {
        WorkspaceEntity workspace = WorkspaceEntity.builder().id(WORKSPACE_ID).name("Agency").build();
        UserEntity owner = UserEntity.builder().id(OWNER_ID).email("owner@example.com").build();
        UserEntity target = UserEntity.builder().id(TARGET_ID).email(TARGET_EMAIL).build();
        WorkspaceMemberEntity caller = WorkspaceMemberEntity.builder()
                .workspace(workspace)
                .user(owner)
                .role(WorkspaceRole.OWNER)
                .build();

        when(workspaceMemberRepository.findByWorkspaceIdAndUserId(WORKSPACE_ID, OWNER_ID))
                .thenReturn(Optional.of(caller));
        when(userRepository.findByEmail(TARGET_EMAIL)).thenReturn(Optional.of(target));
        when(workspaceMemberRepository.existsByWorkspaceIdAndUserId(WORKSPACE_ID, TARGET_ID)).thenReturn(false);
    }
}
