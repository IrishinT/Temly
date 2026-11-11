package com.gitlab.tirishin.temly.workspace.service;

import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Выбор часового пояса для отчётов и дашборда. Пояс пространства главнее пояса из запроса,
 * если он задан. Таймер этим классом не пользуется и работает с поясом пользователя.
 */
@Component
@RequiredArgsConstructor
public class WorkspaceTimeZoneResolver {

    private final WorkspaceRepository workspaceRepository;

    /**
     * Вернуть пояс, который нужно использовать: пояс пространства, если он задан, иначе пояс из запроса
     */
    public String resolve(Long workspaceId, String requestTz) {
        return workspaceRepository.findById(workspaceId)
                .map(workspace -> workspace.getTimeZone())
                .filter(timeZone -> timeZone != null && !timeZone.isBlank())
                .orElse(requestTz);
    }
}