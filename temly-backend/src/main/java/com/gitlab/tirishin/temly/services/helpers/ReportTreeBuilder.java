package com.gitlab.tirishin.temly.services.helpers;

import com.gitlab.tirishin.temly.entities.TimeEntryEntity;
import com.gitlab.tirishin.temly.models.dto.reports.ReportDimension;
import com.gitlab.tirishin.temly.models.dto.reports.ReportTimeEntryDto;
import com.gitlab.tirishin.temly.models.dto.reports.ReportTreeNodeDto;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

@Component
public class ReportTreeBuilder {

    private record GroupKey(Long id, String label) {}

    /**
     * Построение рекурсивного дерева отчета на основе переданной цепочки измерений.
     */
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

        ReportDimension currentDim = dimensions.get(currentDepth);
        boolean isLeaf = (currentDepth + 1 >= dimensions.size());

        // Группируем записи текущего уровня
        Map<GroupKey, List<TimeEntryEntity>> grouped = new LinkedHashMap<>();
        for (TimeEntryEntity entry : entries) {
            GroupKey key = extractKey(entry, currentDim, zoneId);
            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(entry);
        }

        List<ReportTreeNodeDto> nodes = new ArrayList<>(grouped.size());

        for (Map.Entry<GroupKey, List<TimeEntryEntity>> group : grouped.entrySet()) {
            GroupKey key = group.getKey();
            List<TimeEntryEntity> groupEntries = group.getValue();

            long groupTotalSeconds = groupEntries.stream()
                    .mapToLong(AnalyticsUtils::getEffectiveDuration)
                    .sum();

            // Процент от родительского узла
            double percentage = AnalyticsUtils.calculatePercentage(groupTotalSeconds, parentTotalSeconds);

            List<ReportTreeNodeDto> children;
            List<ReportTimeEntryDto> leafEntries;

            if (isLeaf) {
                // Конечный узел: детей нет, заполняем список конкретных записей (новые сверху)
                children = Collections.emptyList();
                leafEntries = mapToReportEntries(groupEntries);
            } else {
                // Промежуточный узел: спускаемся глубже, список записей равен null
                children = buildTree(
                        groupEntries,
                        dimensions,
                        currentDepth + 1,
                        groupTotalSeconds,
                        zoneId
                );
                leafEntries = null;
            }

            nodes.add(new ReportTreeNodeDto(
                    currentDim,
                    key.id(),
                    key.label(),
                    groupTotalSeconds,
                    percentage,
                    groupEntries.size(),
                    children,
                    leafEntries
            ));
        }

        // Сортировка узлов на текущем уровне по убыванию времени
        nodes.sort((a, b) -> Long.compare(b.totalDurationSeconds(), a.totalDurationSeconds()));
        return nodes;
    }

    private List<ReportTimeEntryDto> mapToReportEntries(List<TimeEntryEntity> entries) {
        return entries.stream()
                .sorted((a, b) -> b.getStartTime().compareTo(a.getStartTime()))
                .map(e -> new ReportTimeEntryDto(
                        e.getId(),
                        e.getDescription(),
                        e.getStartTime(),
                        e.getEndTime(),
                        AnalyticsUtils.getEffectiveDuration(e),
                        e.getProject() != null ? e.getProject().getId() : null,
                        e.getProject() != null ? e.getProject().getName() : null,
                        e.getUser().getId(),
                        e.getUser().getEmail()
                ))
                .toList();
    }

    private GroupKey extractKey(TimeEntryEntity entry, ReportDimension dimension, ZoneId zoneId) {
        return switch (dimension) {
            case PROJECT -> {
                if (entry.getProject() != null) {
                    yield new GroupKey(entry.getProject().getId(), entry.getProject().getName());
                } else {
                    yield new GroupKey(null, null);
                }
            }
            case USER -> new GroupKey(entry.getUser().getId(), entry.getUser().getEmail());
            case DATE -> {
                LocalDate date = entry.getStartTime().atZone(zoneId).toLocalDate();
                yield new GroupKey(null, date.toString());
            }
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