package com.gitlab.tirishin.temly.timer.repo;

import com.gitlab.tirishin.temly.tag.TagEntity;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * Условия выборки завершённых записей пространства для отчётов и вкладки «Записи».
 * Каждое измерение фильтра собирается отдельным методом, поэтому условия читаются по одному.
 */
public final class TimeEntrySpecifications {

    private TimeEntrySpecifications() {
    }

    /**
     * Завершённые записи пространства в интервале [from, to) с фильтрами из {@link TimeEntryFilter}
     */
    public static Specification<TimeEntryEntity> finishedMatching(TimeEntryFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("workspace").get("id"), filter.workspaceId()));
            predicates.add(cb.isNotNull(root.get("endTime")));
            predicates.add(cb.greaterThanOrEqualTo(root.get("startTime"), filter.from()));
            predicates.add(cb.lessThan(root.get("startTime"), filter.to()));

            if (filter.hasUsers()) {
                predicates.add(root.get("user").get("id").in(filter.userIds()));
            }
            predicates.add(clientPredicate(root, cb, filter));
            predicates.add(projectPredicate(root, cb, filter));
            if (filter.hasTags()) {
                predicates.add(tagPredicate(root, query, cb, filter));
            }
            if (filter.hasSearch()) {
                String search = filter.searchQuery().trim().toLowerCase();
                predicates.add(cb.greaterThan(cb.locate(cb.lower(root.get("description")), search), 0));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static Predicate clientPredicate(Root<TimeEntryEntity> root, CriteriaBuilder cb, TimeEntryFilter filter) {
        if (filter.hasClients()) {
            // Фильтр по клиенту требует проект, поэтому записи без проекта в него не попадают
            return cb.and(
                    cb.isNotNull(root.get("project")),
                    root.get("project").get("client").get("id").in(filter.clientIds())
            );
        }
        return withoutProjectRule(root, cb, filter);
    }

    private static Predicate projectPredicate(Root<TimeEntryEntity> root, CriteriaBuilder cb, TimeEntryFilter filter) {
        if (filter.hasProjects()) {
            return cb.and(
                    cb.isNotNull(root.get("project")),
                    root.get("project").get("id").in(filter.projectIds())
            );
        }
        return withoutProjectRule(root, cb, filter);
    }

    /**
     * Без фильтра по клиенту или проекту записи без проекта попадают в выборку только при includeWithoutProject
     */
    private static Predicate withoutProjectRule(Root<TimeEntryEntity> root, CriteriaBuilder cb, TimeEntryFilter filter) {
        return filter.includeWithoutProject()
                ? cb.conjunction()
                : cb.isNotNull(root.get("project"));
    }

    /**
     * Есть хотя бы один тег из списка. Подзапрос вместо JOIN, чтобы не дублировать строки
     */
    private static Predicate tagPredicate(Root<TimeEntryEntity> root, CriteriaQuery<?> query,
                                          CriteriaBuilder cb, TimeEntryFilter filter) {
        Subquery<Long> subquery = query.subquery(Long.class);
        Root<TimeEntryEntity> subRoot = subquery.correlate(root);
        Join<TimeEntryEntity, TagEntity> tag = subRoot.join("tags");
        subquery.select(subRoot.get("id")).where(tag.get("id").in(filter.tagIds()));
        return cb.exists(subquery);
    }
}
