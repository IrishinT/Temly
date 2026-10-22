package com.gitlab.tirishin.temly.workspace.service;

import com.gitlab.tirishin.temly.common.exception.LimitExceededException;
import com.gitlab.tirishin.temly.limits.LimitsService;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.workspace.dto.CreateWorkspaceRequest;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceMemberRepository;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.TEAM_WORKSPACE_LIMIT_REACHED;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.WORKSPACE_LIMIT_REACHED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class WorkspaceServiceCreateTest {

    @Mock
    private LimitsService limitsService;

    @Mock
    private WorkspaceRepository workspaceRepository;

    @Mock
    private WorkspaceMemberRepository workspaceMemberRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private WorkspaceService workspaceService;

    @Test
    void shouldRejectBeforeAnyWorkWhenTeamWorkspaceLimitIsReached() {
        doThrow(new LimitExceededException(WORKSPACE_LIMIT_REACHED, "limit"))
                .when(limitsService).requireTeamWorkspaceLimitNotReached(any());

        LimitExceededException ex = assertThrows(LimitExceededException.class, () ->
                workspaceService.createWorkspace(1L, new CreateWorkspaceRequest("Agency")));

        assertEquals(WORKSPACE_LIMIT_REACHED, ex.getErrorCode());
        verifyNoInteractions(workspaceRepository, workspaceMemberRepository, userRepository);
    }

    @Test
    void shouldRejectBeforeAnyWorkWhenServerTeamWorkspaceLimitIsReached() {
        doThrow(new LimitExceededException(TEAM_WORKSPACE_LIMIT_REACHED, "server limit"))
                .when(limitsService).requireTeamWorkspacesLimitNotReached(any());

        LimitExceededException ex = assertThrows(LimitExceededException.class, () ->
                workspaceService.createWorkspace(1L, new CreateWorkspaceRequest("Agency")));

        assertEquals(TEAM_WORKSPACE_LIMIT_REACHED, ex.getErrorCode());
        verifyNoInteractions(workspaceRepository, workspaceMemberRepository, userRepository);
    }
}
