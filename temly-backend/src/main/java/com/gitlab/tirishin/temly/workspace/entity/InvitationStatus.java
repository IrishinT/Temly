package com.gitlab.tirishin.temly.workspace.entity;

public enum InvitationStatus {
    /**
     * Ожидает ответа (активно, занимает место в квоте)
     */
    PENDING,

    /**
     * Принято пользователем (пользователь стал участником воркспейса)
     */
    ACCEPTED,

    /**
     * Отклонено пользователем
     */
    DECLINED,

    /**
     * Отозвано менеджером/администратором воркспейса
     */
    REVOKED
}