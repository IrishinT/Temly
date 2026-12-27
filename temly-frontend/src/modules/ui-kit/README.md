# Дизайн-система Temly

Дизайн-система объединяет визуальные правила, общие компоненты и токены интерфейса Temly. UI-каталог служит интерактивной документацией для разработчиков. В нём можно посмотреть компоненты в рабочих состояниях и сравнить варианты. Каталог доступен по адресу `/ui-kit` только в режиме разработки и использует те же общие компоненты и тему, что и приложение.

## Запуск каталога

Из каталога `temly-frontend` запустите:

```bash
npm install
npm run dev
```

Откройте [http://localhost:3000/ui-kit](http://localhost:3000/ui-kit). В каталоге есть пять вкладок, переключение между ними не меняет URL. Демонстрации используют локальные данные и не отправляют запросы, изменяющие рабочие данные.

## Разделы каталога

| Раздел | Содержание |
| --- | --- |
| Основы | Варианты кнопок, типографическая шкала и палитра сущностей |
| Поля и выбор | Текстовые и числовые поля, селекторы и составные элементы выбора |
| Диалоги и состояния | Диалоги, меню, уведомления, тултипы и состояния интерфейса |
| Рабочие компоненты | Таймер и записи времени, проекты, команда, настройки, журнал, авторизация |
| Отчёты и аналитика | Фильтры, таблицы, сводки и графики |

## Архитектура

Общие компоненты находятся в `src/common/components`. Тема Vuetify и цветовые настройки описаны в `src/common/ui/vuetify.ts`, CSS-токены в `src/common/ui/tokens.css`. Шрифты подключены через `src/common/ui/fonts.css`. Стили компонентов хранятся рядом с ними. Файл `src/modules/ui-kit/catalog.css` оформляет только сетку и элементы каталога.

Страница каталога `UiKitView.vue` собирает демонстрации из компонентов раздела `ui-kit` и рабочих компонентов. Каталог не импортируется рабочими модулями. Его маршрут добавляется только при `import.meta.env.DEV` и использует динамический импорт, поэтому код демонстраций не входит в production-сборку.

## Общие компоненты

| Компонент | Публичное назначение |
| --- | --- |
| `BaseButton` | Единая кнопка на основе `VBtn`: `kind`, `semantic`, `intent`, `compact`; остальные атрибуты, события и слоты передаются Vuetify |
| `NumberField` | Числовой ввод с режимами `arrows`, `stepper` и `plain`; поддерживает `min`, `max`, `step`, `increment`, `unit`, `allowDecimal`, `precision`, `maxIntegerDigits` |
| `FormControls` | Общие defaults полей, типографическая роль и заливка `dark`/`light` |
| `DialogFrame` | Оболочка диалога с вариантами `form`, `confirmation`, `warning`, `danger` и областями `header`, `content`, `actions` |
| `DialogActions` | Раскладка действий диалога; `layout="form"` - равные кнопки, `layout="custom"` - размещение задаёт вызывающий компонент |
| `PasswordField` | Парольное поле на базе `VTextField`; `v-model`, `v-model:visible`, `invalid`, `errorMessages`, `disabled`, `readonly`, штатные атрибуты ввода |
| `AuthStatusIcon` | Семантическая иконка результата с тоном `info`, `success`, `warning` или `error` |
| `EmptyState` | Состояние без данных или доступа: заголовок, пояснение, иконка и необязательные действия |
| `LoadingIndicator` | Общий индикатор загрузки на базе `VProgressCircular` |

Для вариантов, ошибок и состояний disabled или loading используйте публичные props компонентов.

## Цвета и типографика

Базовая тема использует палитру Blue и Manrope. Цвета компонентов задаются темой Vuetify и токенами CSS. Типографические роли описаны классами в `tokens.css`: `ui-type-display`, `ui-type-page-title`, `ui-type-section-heading`, `ui-type-card-title`, `ui-type-section-title`, `ui-type-heading`, `ui-type-work-body`, `ui-type-long-body`, `ui-type-secondary`, `ui-type-caption`, `ui-type-control`, `ui-type-menu`, `ui-type-kpi`, `ui-type-table-number`, `ui-type-nav`, `ui-type-nav-active`, `ui-type-timer` и `ui-type-table`.

Основные ориентиры шкалы: заголовок страницы - 28 px, заголовок раздела - 20 px, рабочий текст - 14 px, вторичный текст - 13 px. `ui-type-menu` задаёт читаемый текст меню 16 px / 400; для меню с явным `menu-props` укажите класс роли в `contentClass`.

Цвета клиентов, проектов и тегов принадлежат `ENTITY_PALETTE`. Компоненты получают оттенок через `useEntityColor()`. Демонстрационные сущности используют `UI_KIT_ENTITY_PALETTE` и provide/inject в каталоге. Цвета графических серий без привязки к сущностям берутся из `CHART_ACCENTS`; общие параметры графиков описаны в `src/modules/analytics/components/charts/chartTokens.ts`.

## Кнопки, поля, селекторы и диалоги

`BaseButton.kind` принимает `primary`, `secondary`, `outlined`, `ghost`, `semantic-filled`, `semantic-soft` или `semantic-outlined`. Для семантических вариантов задайте `semantic="success"`, `"warning"` или `"error"`. `intent` отмечает роль действия в диалоге, `compact` предназначен для плотных составных элементов.

Обычные поля Vuetify размещайте в `FormControls`; внутри `DialogFrame` общие defaults применяются автоматически. `FormControls` принимает `fill="dark|light"`, `typography="control|secondary|caption|menu"` и `menuTypography` с теми же ролями. Не дублируйте defaults в вызывающем компоненте.

Числовой ввод подключайте через `NumberField`, задавая только ограничения конкретного сценария. Пустое значение представлено `null`. Селекторы проектов, клиентов и тегов остаются предметными компонентами с собственной логикой.

Диалог собирается из `VDialog`, `DialogFrame` и `DialogActions`. Ширину и overlay настраивайте в `VDialog`, содержимое и подтверждение задавайте в вызывающем компоненте.

```vue
<v-dialog v-model="open" max-width="480">
  <DialogFrame variant="danger">
    <template #header>Удалить проект?</template>
    <template #content>
      <FormControls>
        <v-text-field v-model="confirmation" label="Название проекта" />
      </FormControls>
    </template>
    <template #actions>
      <DialogActions>
        <template #cancel>
          <BaseButton kind="secondary" intent="cancel" @click="open = false">Отмена</BaseButton>
        </template>
        <template #confirm>
          <BaseButton kind="semantic-filled" semantic="error" intent="confirm">Удалить</BaseButton>
        </template>
      </DialogActions>
    </template>
  </DialogFrame>
</v-dialog>
```

## Уведомления, подсказки и состояния

Приложение использует общий `AppSnackbar` и notification store. Для неочевидного действия применяйте штатный `VTooltip` и локализованную подпись, передавая props activator целевому контролу. Общие параметры тултипов задаются в `common/ui/vuetify.ts`.

Для состояний загрузки, отсутствия данных, ошибки и отсутствия доступа используйте `LoadingIndicator` и `EmptyState`. При ошибке запроса оставляйте доступным предусмотренное действие повтора. Не показывайте устаревшие данные рядом с сообщением о неудачной загрузке.

## Расширение дизайн-системы

Сначала проверьте, подходит ли штатный компонент Vuetify или существующий компонент Temly. Общие визуальные значения добавляйте в `common/ui/tokens.css`, повторно используемое поведение в `common/components`. При изменении публичных вариантов или состояний общего компонента обновляйте соответствующие примеры в UI-каталоге. Рабочие модули не должны зависеть от фикстур, компонентов и стилей каталога.
