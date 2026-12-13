package com.gitlab.tirishin.temly.analytics.service;

import com.gitlab.tirishin.temly.analytics.dto.report.ReportExportFilterSnapshot;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportExportFilterSnapshot.Selection;
import com.gitlab.tirishin.temly.projects.repo.ClientRepository;
import com.gitlab.tirishin.temly.projects.repo.ProjectRepository;
import com.gitlab.tirishin.temly.tag.TagRepository;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryFilter;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

@Component
@RequiredArgsConstructor
class ReportExportFilterSnapshotFactory {

    private final ClientRepository clientRepository;
    private final ProjectRepository projectRepository;
    private final WorkspaceMemberRepository memberRepository;
    private final TagRepository tagRepository;

    ReportExportFilterSnapshot create(TimeEntryFilter filter, ZoneId zoneId) {
        Long workspaceId = filter.workspaceId();
        return new ReportExportFilterSnapshot(
                filter.from().toString(),
                filter.to().toString(),
                zoneId.getId(),
                selections(filter.clientIds(), ids -> clientRepository.findAllByWorkspaceIdAndIdIn(workspaceId, ids)
                        .stream().map(client -> new Selection(client.getId(), client.getName())).toList()),
                selections(filter.projectIds(), ids -> projectRepository.findAllByWorkspaceIdAndIdIn(workspaceId, ids)
                        .stream().map(project -> new Selection(project.getId(), project.getName())).toList()),
                selections(filter.userIds(), ids -> memberRepository.findAllByWorkspaceIdAndUserIdIn(workspaceId, ids)
                        .stream().map(member -> new Selection(member.getUser().getId(), member.getUser().getFullName())).toList()),
                selections(filter.tagIds(), ids -> tagRepository.findAllByIdInAndWorkspaceId(ids, workspaceId)
                        .stream().map(tag -> new Selection(tag.getId(), tag.getName())).toList()),
                filter.includeWithoutProject(),
                filter.searchQuery()
        );
    }

    private List<Selection> selections(List<Long> ids, Function<List<Long>, List<Selection>> loadSelections) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }

        List<Long> selectedIds = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (selectedIds.isEmpty()) {
            return List.of();
        }

        Map<Long, Selection> byId = new HashMap<>();
        for (Selection selection : loadSelections.apply(selectedIds)) {
            byId.put(selection.id(), selection);
        }
        return selectedIds.stream()
                .map(id -> byId.getOrDefault(id, new Selection(id, null)))
                .toList();
    }
}
