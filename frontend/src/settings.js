import { createContext, useContext } from 'react'

// Настройки кафе (название, город, валюта) доступны любой странице через useSettings()
export const DEFAULT_SETTINGS = {
  cafeName: 'Кафе', country: 'KG', countryName: 'Кыргызстан', city: 'bishkek', cityName: 'Бишкек',
  zone: 'Asia/Bishkek', currency: 'KGS', currencySymbol: 'сом', currencyName: 'Кыргызский сом',
  autoWeather: true, bagValueHint: 500, bagPriceHint: 170,
}

export const SettingsContext = createContext({ settings: DEFAULT_SETTINGS, setSettings: () => {} })
export const useSettings = () => useContext(SettingsContext)
