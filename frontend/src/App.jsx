import { useEffect, useMemo, useState } from 'react'
import Forecast from './pages/Forecast.jsx'
import Upload from './pages/Upload.jsx'
import Bags from './pages/Bags.jsx'
import Analytics from './pages/Analytics.jsx'
import Shift from './pages/Shift.jsx'
import Settings from './pages/Settings.jsx'
import { api } from './api/client.js'
import { setCurrencySymbol } from './utils/format.js'
import { DEFAULT_SETTINGS, SettingsContext } from './settings.js'
import { BagIcon, ChartIcon, ClipboardIcon, GearIcon, HomeIcon, Logo, UploadIcon } from './components/Icons.jsx'

const PAGES = [
  { id: 'forecast', title: 'Прогноз', Icon: HomeIcon, Page: Forecast },
  { id: 'shift', title: 'Отчёт за смену', short: 'Смена', Icon: ClipboardIcon, Page: Shift },
  { id: 'analytics', title: 'Аналитика', Icon: ChartIcon, Page: Analytics },
  { id: 'bags', title: 'Сюрприз-пакеты', short: 'Пакеты', Icon: BagIcon, Page: Bags },
  { id: 'upload', title: 'Загрузка продаж', short: 'Загрузка', Icon: UploadIcon, Page: Upload },
  { id: 'settings', title: 'Настройки', Icon: GearIcon, Page: Settings },
]

const current = () => PAGES.find((p) => `#${p.id}` === location.hash) ?? PAGES[0]

export default function App() {
  const [page, setPage] = useState(current)
  const [settings, setSettings] = useState(null)

  useEffect(() => {
    api.settings().then(setSettings).catch(() => setSettings(DEFAULT_SETTINGS))
  }, [])

  // Знак валюты нужен money() ещё до отрисовки страниц
  if (settings) setCurrencySymbol(settings.currencySymbol)
  const ctx = useMemo(() => ({ settings: settings ?? DEFAULT_SETTINGS, setSettings }), [settings])

  useEffect(() => {
    const onHash = () => {
      setPage(current())
      window.scrollTo(0, 0)
    }
    addEventListener('hashchange', onHash)
    return () => removeEventListener('hashchange', onHash)
  }, [])

  const { Page } = page
  return (
    <SettingsContext.Provider value={ctx}>
    <div className="shell">
      <aside className="side">
        <a href="#forecast" className="logo" aria-label="FreshLoop">
          <Logo />
          <span>FreshLoop</span>
        </a>
        <nav aria-label="Разделы">
          {PAGES.map(({ id, title, short, Icon }) => (
            <a key={id} href={`#${id}`} aria-current={id === page.id ? 'page' : undefined} title={title} aria-label={title}>
              <Icon />
              <span>{short ?? title}</span>
            </a>
          ))}
        </nav>
        <a href="#settings" className="cafe" aria-label="Настройки кафе" title={`Кафе «${ctx.settings.cafeName}» · ${ctx.settings.cityName}`}>
          <GearIcon />
        </a>
      </aside>
      <main className="content">
        {settings ? <Page key={page.id} /> : <p className="small" role="status">Загружаем…</p>}
      </main>
    </div>
    </SettingsContext.Provider>
  )
}
