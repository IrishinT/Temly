// Правила налогового номера по стране. Регулярные выражения должны совпадать с enum CompanyCountry на бэкенде.
// Бэкенд проверяет номер при сохранении в любом случае, здесь проверка нужна, чтобы показать ошибку до отправки.
export interface TaxIdRule {
  pattern: RegExp
  labelKey: string
  hintKey: string
}

export const TAX_ID_RULES: Record<string, TaxIdRule> = {
  RU: { pattern: /^(\d{10}|\d{12})$/, labelKey: 'settings.taxIdLabelRU', hintKey: 'settings.taxIdHintRU' },
  BY: { pattern: /^\d{9}$/, labelKey: 'settings.taxIdLabelBY', hintKey: 'settings.taxIdHintBY' },
  KZ: { pattern: /^\d{12}$/, labelKey: 'settings.taxIdLabelKZ', hintKey: 'settings.taxIdHintKZ' },
  UA: { pattern: /^(\d{8}|\d{10})$/, labelKey: 'settings.taxIdLabelUA', hintKey: 'settings.taxIdHintUA' },
  US: { pattern: /^\d{2}-\d{7}$/, labelKey: 'settings.taxIdLabelUS', hintKey: 'settings.taxIdHintUS' },
  DE: { pattern: /^DE\d{9}$/, labelKey: 'settings.taxIdLabelDE', hintKey: 'settings.taxIdHintDE' },
  GB: { pattern: /^(GB)?(\d{9}|\d{12})$/, labelKey: 'settings.taxIdLabelGB', hintKey: 'settings.taxIdHintGB' }
}

// Пустой номер допустим: поле необязательное
export function isValidTaxId(country: string, taxId: string): boolean {
  if (taxId === '') return true
  const rule = TAX_ID_RULES[country]
  return rule ? rule.pattern.test(taxId) : true
}
