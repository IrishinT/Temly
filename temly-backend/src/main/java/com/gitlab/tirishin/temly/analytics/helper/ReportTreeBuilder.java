package com.gitlab.tirishin.temly.analytics.helper;

import com.gitlab.tirishin.temly.analytics.dto.report.ReportDimension;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportTreeNodeDto;
import com.gitlab.tirishin.temly.timer.dto.TimeEntryResponse;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

@Component
public class ReportTreeBuilder {

    private record SlicedItem(
            TimeEntryEntity entry,
            long durationSeconds,
            LocalDate date
    ) {}

    private record GroupKey(Long id, String label) {}

    public List<ReportTreeNodeDto> buildTree(
            List<TimeEntryEntity> entries,
            List<ReportDimension> dimensions,
            int currentDepth,
            long parentTotalSeconds,
            ZoneId zoneId
    ) {
        if (entries.isEmpty() || currentDepth >= dimensions.size()) {
            return Collections.emptyList();
        }

        // Если среди измерений есть DATE, преобразуем записи в суточные сегменты
        boolean hasDateDim = dimensions.contains(ReportDimension.DATE);
        List<SlicedItem> items = new ArrayList<>();

        for (TimeEntryEntity entry : entries) {
            if (hasDateDim) {
                for (AnalyticsUtils.EntryDaySegment seg : AnalyticsUtils.splitByDay(entry, zoneId)) {
                    items.add(new SlicedItem(seg.entry(), seg.seconds(), seg.date()));
                }
            } else {
                items.add(new SlicedItem(entry, AnalyticsUtils.getEffectiveDuration(entry), entry.getStartTime().atZone(zoneId).toLocalDate()));
            }
        }

        return buildTreeRecursive(items, dimensions, currentDepth, parentTotalSeconds, zoneId);
    }

    private List<ReportTreeNodeDto> buildTreeRecursive(
            List<SlicedItem> items,
            List<ReportDimension> dimensions,
            int currentDepth,
            long parentTotalSeconds,
            ZoneId zoneId
    ) {
        if (items.isEmpty() || currentDepth >= dimensions.size()) {
            return Collections.emptyList();
        }

        ReportDimension currentDim = dimensions.get(currentDepth);
        boolean isLeaf = (currentDepth + 1 >= dimensions.size());

        Map<GroupKey, List<SlicedItem>> grouped = new LinkedHashMap<>();
        for (SlicedItem item : items) {
            GroupKey key = extractKey(item, currentDim, zoneId);
            grouped.computeIfAbsent(key, _ -> new ArrayList<>()).add(item);
        }

        List<ReportTreeNodeDto> nodes = new ArrayList<>(grouped.size());

        for (Map.Entry<GroupKey, List<SlicedItem>> group : grouped.entrySet()) {
            GroupKey key = group.getKey();
            List<SlicedItem> groupItems = group.getValue();

            long groupTotalSeconds = groupItems.stream()
                    .mapToLong(SlicedItem::durationSeconds)
                    .sum();

            double percentage = AnalyticsUtils.calculatePercentage(groupTotalSeconds, parentTotalSeconds);

            List<ReportTreeNodeDto> children;
            List<TimeEntryResponse> leafEntries;

            if (isLeaf) {
                children = Collections.emptyList();
                // Для листьев достаем уникальные сущности TimeEntry
                List<TimeEntryEntity> distinctEntries = groupItems.stream()
                        .map(SlicedItem::entry)
                        .distinct()
                        .toList();
                leafEntries = mapToReportEntries(distinctEntries);
            } else {
                children = buildTreeRecursive(groupItems, dimensions, currentDepth + 1, groupTotalSeconds, zoneId);
                leafEntries = null;
            }

            nodes.add(new ReportTreeNodeDto(
                    currentDim,
                    key.id(),
                    key.label(),
                    groupTotalSeconds,
                    percentage,
                    groupItems.size(),
                    children,
                    leafEntries
            ));
        }

        nodes.sort((a, b) -> Long.compare(b.totalDurationSeconds(), a.totalDurationSeconds()));
        return nodes;
    }

    private List<TimeEntryResponse> mapToReportEntries(List<TimeEntryEntity> entries) {
        return entries.stream()
                .sorted((a, b) -> b.getStartTime().compareTo(a.getStartTime()))
                .map(TimeEntryResponse::fromEntity)
                .toList();
    }

    private GroupKey extractKey(SlicedItem item, ReportDimension dimension, ZoneId zoneId) {
        TimeEntryEntity entry = item.entry();
        return switch (dimension) {
            case CLIENT -> {
                if (entry.getProject() != null && entry.getProject().getClient() != null) {
                    yield new GroupKey(entry.getProject().getClient().getId(), entry.getProject().getClient().getName());
                } else {
                    yield new GroupKey(null, null);
                }
            }
            case PROJECT -> {
                if (entry.getProject() != null) {
                    yield new GroupKey(entry.getProject().getId(), entry.getProject().getName());
                } else {
                    yield new GroupKey(null, null);
                }
            }
            case USER -> new GroupKey(entry.getUser().getId(), entry.getUser().getFullName());
            case DATE -> new GroupKey(null, item.date().toString());
            case DESCRIPTION -> {
                String desc = entry.getDescription();
                if (desc != null && !desc.isBlank()) {
                    yield new GroupKey(null, desc.trim());
                } else {
                    yield new GroupKey(null, null);
                }
            }
        };
    }
}