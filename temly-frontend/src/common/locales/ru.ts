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
  }
}