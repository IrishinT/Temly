import 'dayjs/locale/ru'

export default {
  meta: {
    label: 'Русский',
    flag: '🇷🇺'
  },
  workspace: {
    personal: 'Личное',
    loading: 'Загрузка...'
  },
  sidebar: {
    tracking: 'ТРЕКИНГ',
    timer: 'Таймер',
    space: 'ПРОСТРАНСТВО',
    projects: 'Проекты',
    team: 'Команда',
    settings: 'Настройки',
    logout: 'Выйти'
  },
  tracker: {
    today: 'Сегодня',
    yesterday: 'Вчера',
    now: 'Сейчас',
    thisWeek: 'Эта неделя',
    weekTotal: 'Всего за неделю:',
    loading: 'Загрузка данных...',
    emptyWeek: 'Записей за эту неделю нет.',
    returnToCurrentWeek: 'Вернуться на текущую неделю',
    workingOn: 'Над чем вы работаете?',
    workedOn: 'Над чем вы работали?',
    start: 'Старт',
    stop: 'Стоп',
    timerMode: 'Режим таймера',
    manualMode: 'Ручной ввод',
    add: 'Добавить',
    entryAdded: 'Запись успешно добавлена',
    entrySaveError: 'Ошибка сохранения записи',
    overlapError: 'Пересекается с другой записью!',
    noDescription: 'Без описания',
    continueTracking: 'Продолжить трекинг',
    deleteEntry: 'Удалить запись',
    continueTask: 'Продолжить задачу',
    deleteGroup: 'Удалить группу',
    deleteGroupConfirm: 'Удалить все {count} записи задачи "{desc}"?',
    expandCollapse: 'Раскрыть / скрыть записи',
    nextDayBadge: 'Завершение на следующий день',
    hourShort: 'ч',
    minuteShort: 'м',
  },
  projects: {
    title: 'Управление проектами',
    newProjectPlaceholder: 'Название нового проекта',
    add: 'Добавить',
    delete: 'Удалить',
    loading: 'Загрузка...',
    empty: 'У вас пока нет проектов.',
    noProject: 'Без проекта',
    createError: 'Не удалось создать проект',
    deleteError: 'Не удалось удалить проект'
  },
  team: {
    title: 'Команда пространства:',
    addMember: 'Добавить участника',
    personalTitle: 'Это ваше личное пространство',
    personalDesc: 'В персональное пространство нельзя приглашать участников. Чтобы работать над проектами совместно с коллегами, создайте командное пространство.',
    createWorkspace: 'Создать пространство',
    newWorkspaceTitle: 'Новое пространство',
    workspaceNameLabel: 'Название компании или команды',
    workspaceNamePlaceholder: 'Например: My awesome agency',
    cancel: 'Отмена',
    create: 'Создать',
    createError: 'Не удалось создать пространство',
    loading: 'Загрузка участников...',
    loadError: 'Не удалось загрузить список участников.'
  }
}