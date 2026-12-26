# UI-kit Temly

## Архитектура

- `main.ts` задаёт Vuetify-темы Cold Graphite и Manrope. Все базовые цвета интерфейса UI-kit берутся из темы Vuetify.
- `uiKitTokens.css` содержит согласованные значения цветов компонентов, типографики, размеров, отступов, скруглений и анимаций. Варианты двух заливок полей находятся здесь же.
- `uiKitComponentStyles.css` централизует оформление кнопок, выбора, всплывающих компонентов и состояний.
- Трекерные демонстрации используют рабочие компоненты трекера с `uiKitDemo`; их варианты оформления задаются общими классами в `uiKitComponentStyles.css`. Пустые состояния используют общий `EmptyState`, индикаторы — общий `LoadingIndicator` на основе Vuetify. Диалоги в UI-kit используют `UiKitDialogFrame`; для применения его стилей в другом разделе overlay должен использовать тему `uiKitManrope`.
- Демонстрация «Отчёты» использует рабочие `ReportFilterBar`, `DateRangePresetPicker`, `DateRangePicker`, `ReportSearchInput`, `ReportPipelineBuilder`, `ReportTree` и `ReportEntriesTable`. Для UI-kit включается только их `uiKitDemo`; таблица записей передаёт `readOnly` и использует карточки и селекторы трекера. В обычных экранах режим по умолчанию выключен.
- Диалоги UI-kit используют `UiKitDialogFrame`: общий каркас Vuetify с областями header, content и actions. Вариант задаёт семантику `form`, `confirmation`, `warning` или `danger`; ширину по сценарию задаёт содержащий `VDialog`, а слоты сохраняют возможность произвольного содержимого и собственной механики подтверждения. Оболочка подключена к диалогам управления, приглашений и членства, профиля, экспорта и подтверждения удаления записей.
- В «Проектах и команде» `ClientDialog` использует `uiKitDemo` для согласованных полей и действий, а `ActiveTab` — `inlineProjectCreation` для демонстрации inline-сценария. Оба режима по умолчанию выключены и не меняют рабочие экраны.
- `uiKitFieldStyles.css` содержит общие цвета, состояния и оформление полей Vuetify, включая поля в селекторах.
- `uiKitFonts.css` подключает Manrope. `main.ts` загружает центральные UI-kit стили один раз; их правила ограничены классами UI-kit и темой `uiKitManrope`. `UiKitView.vue` задаёт Vuetify defaults для кнопок внутри стенда.

CSS демо-компонентов оставлен для раскладки примеров и демонстрационных данных. Визуальные стили полей, кнопок, состояний и меню задаются центральными файлами выше, а не стилями вкладки. Попап Vue Datepicker телепортируется в `body`, поэтому его UI-kit токены и правила ограничены состоянием открытой демонстрации в `uiKitTokens.css` и `uiKitComponentStyles.css`.

## Диалоги

Собирайте диалог из штатного `VDialog` и `UiKitDialogFrame`. Первый отвечает за открытие, ширину и переход; второй — за согласованную оболочку и семантический вариант. `VDialog` задаёт ширину по сценарию, а `UiKitDialogFrame` по умолчанию использует `variant="form"`. Его слоты `header`, `content` и `actions` принимают произвольное содержимое.

`UiKitDialogFrame` по умолчанию оформлен для UI-kit. Существующие прикладные диалоги передают `uiKitDemo` явно: при `false` оформление UI-kit и defaults отключены, поэтому рабочие экраны не меняются. Внутри styled frame штатные поля получают согласованные `variant`, `density`, классы и меню через Vuetify defaults. Для обычной формы без диалога используйте `UiKitFormControls`; `fill` по умолчанию `dark`, допустимые значения — `dark` и `light`.

```vue
<v-dialog v-model="open" max-width="480">
  <UiKitDialogFrame variant="danger">
    <template #header>Удалить проект?</template>
    <template #content>
      <UiKitFormControls>
        <v-text-field v-model="confirmation" label="Название проекта" />
        <v-checkbox v-model="alsoArchive" label="Сначала архивировать" />
      </UiKitFormControls>
    </template>
    <template #actions>
      <UiKitDialogActions>
        <template #cancel><UiKitButton kind="secondary" intent="cancel">Отмена</UiKitButton></template>
        <template #confirm><UiKitButton kind="semantic-filled" semantic="error" intent="confirm">Удалить</UiKitButton></template>
      </UiKitDialogActions>
    </template>
  </UiKitDialogFrame>
</v-dialog>
```

`UiKitDialogActions` по умолчанию раскладывает отмену и подтверждение в пропорции 45/55. `layout="form"` задаёт равные ширины, `layout="custom"` оставляет размещение вызывающему коду. Для удержания кнопки используйте существующую механику в слоте: шаблон не вводит собственный сценарий подтверждения.

## Кнопки

Для новых компонентов используйте `UiKitButton`. Его `kind` задаёт согласованный вариант, `semantic` требуется только для семантических вариантов, `intent` связывает кнопку с областью действий диалога, `compact` — для плотного составного компонента. Все остальные props, события, attrs и slots передаются штатному `VBtn`.

`kind`: `primary`, `secondary`, `outlined`, `ghost`, `semantic-filled`, `semantic-soft` или `semantic-outlined`. Для семантических вариантов `semantic` равен `success`, `warning` или `error`. Disabled и Loading остаются штатными состояниями Vuetify.

Primary оставлять для главного действия страницы или сценария. В составных рабочих элементах применять Secondary, Outlined или Ghost по приоритету действия; не повышать небольшую вспомогательную кнопку до Primary.

Filled использовать для акцентного семантического действия, Soft — для менее акцентного действия с семантикой, Outlined — для дополнительного действия. Success означает положительный результат или запуск, Warning — действие, требующее внимания, например остановку таймера, Error — удаление и другое разрушительное действие.

Для совместимости внутренние CSS-классы остаются в централизованных стилях и у прикладных компонентов с `uiKitDemo`. Новые демонстрации и новые рабочие компоненты не назначают их вручную.

## Поля и выбор

В составном диалоге `UiKitDialogFrame` автоматически предоставляет согласованные defaults для `VTextField`, `VTextarea`, `VSelect`, `VAutocomplete`, `VCombobox`, `VCheckbox`, `VRadioGroup` и `VSwitch`. В отдельной форме оберните штатные Vuetify-контролы в `UiKitFormControls`; они сохраняют собственные props, slots и события. `fill="dark"` использует `#20252C`, `fill="light"` — `#2C323A`. `typography` — необязательный prop: `control`, `secondary`, `caption` или `menu`. Если его не задавать, типографика контрола остаётся прежней. `menuTypography` отдельно задаёт роль меню выбора (`control`, `secondary`, `caption` или `menu`) и по умолчанию наследует `typography`.

```vue
<UiKitFormControls fill="light" typography="control" menu-typography="menu">
  <v-text-field v-model="task" label="Задача" />
  <v-select v-model="project" :items="projects" label="Проект" />
</UiKitFormControls>
```

Для произвольного текста используйте существующие публичные типографические классы: `ui-type-display`, `ui-type-page-title`, `ui-type-section-heading`, `ui-type-card-title`, `ui-type-section-title`, `ui-type-heading`, `ui-type-work-body`, `ui-type-long-body`, `ui-type-secondary`, `ui-type-caption`, `ui-type-control`, `ui-type-menu`, `ui-type-kpi`, `ui-type-table-number`, `ui-type-nav`, `ui-type-nav-active`, `ui-type-timer`, `ui-type-number-row` и `ui-type-table`. Это роли и композиции из вкладки «Типографика», а не новые размеры. `ui-type-menu` — отдельная роль 16 px / 400 для читаемого основного текста фильтров и пунктов меню; размер переиспользует токен `--ui-kit-type-long-size`. Для выпадающего меню с явно заданным `menu-props` добавьте соответствующий `ui-type-*` класс в `contentClass`, иначе явный `menu-props` заменит defaults провайдера.

| Роль | Токен | Применение |
| --- | --- | --- |
| `ui-type-control` | 14 px / 500 | Основной текст элементов управления и рабочих данных |
| `ui-type-menu` | 16 px / 400 | Основной текст пунктов выпадающих меню |
| `ui-type-work-body` | 14 px / 400 | Основной абзац рабочего интерфейса |
| `ui-type-secondary` | 13 px / 400 | Вторичный текст |
| `ui-type-caption` | 13 px / 500 | Подпись, компактная метка |
| `ui-type-kpi` | 24 px / 600 | Ключевой числовой показатель |
| `ui-type-table-number` | 14 px / 400 | Числовые данные таблиц с tabular figures |

Для заголовков, длинного текста, навигации и таймера используйте одноимённые роли шкалы, перечисленные выше. Не заменяйте роли произвольным `font-size`; если компоненту нужен новый типографический сценарий, сначала добавьте его в шкалу токенов.

Для числового значения используйте `UiKitNumberField` с `v-model`, `mode="arrows|stepper|plain"`, `min`, `max`, `step`, `increment`, `unit` и `allow-decimal`. Режимы соответствуют трём уже согласованным сценариям. Слоты Vuetify передаются текстовому полю; в режиме `arrows` `append-inner` отображается вместе со встроенными стрелками, в остальных режимах передаётся без изменений. Пустое значение хранится как `null`; единица измерения передаётся параметром, бизнес-логики валют в компоненте нет. Селекторы проектов и тегов используйте напрямую — это прикладные компоненты с собственной логикой, их общий адаптер не добавляется.

## Компактные элементы

Для плотного составного компонента передайте `compact` в `UiKitButton`; сохраните согласованную hit-area. Не меняйте глобальную геометрию кнопок ради одного составного элемента.

## Порядок добавления компонента

1. Найти используемый в Temly компонент Vuetify или существующий прикладной компонент и сохранить его структуру и поведение.
2. Использовать `UiKitButton`, `UiKitDialogFrame`, `UiKitDialogActions` и `UiKitFormControls`; не использовать внутренние CSS-классы в новых вызывающих компонентах.
3. Новые согласованные значения добавлять в `uiKitTokens.css`; состояния и общие правила — в центральный stylesheet, не в стили вкладки-примера.
4. Локальные стили демонстрационных экранов оставлять только для сетки, раскладки и данных. Перед добавлением стиля проверить, нет ли уже подходящего токена или класса.
5. Перенос в рабочий экран выполнять отдельной задачей после согласования; в ней подключать существующие классы и токены, не копировать значения в локальный CSS.
