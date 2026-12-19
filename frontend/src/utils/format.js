// Форматирование чисел и слов для интерфейса

// Знак валюты кафе; App выставляет его из настроек, пока они загружаются — «сом»
let symbol = 'сом'
export const setCurrencySymbol = (s) => { symbol = s }
export const currencySymbol = () => symbol

export const money = (n) => `${Math.round(n).toLocaleString('ru-RU')} ${symbol}`
export const num = (n) => Math.round(n).toLocaleString('ru-RU')

/** 1 круассан, 2 круассана, 5 круассанов */
export function plural(n, [one, few, many]) {
  const a = n % 10, b = n % 100
  if (a === 1 && b !== 11) return one
  if (a >= 2 && a <= 4 && (b < 10 || b >= 20)) return few
  return many
}
