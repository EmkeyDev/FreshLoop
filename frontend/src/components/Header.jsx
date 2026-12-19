import { ClipboardIcon } from './Icons.jsx'
import { useSettings } from '../settings.js'

const greeting = () => {
  const h = new Date().getHours()
  if (h < 6) return 'Доброй ночи'
  if (h < 12) return 'Доброе утро'
  if (h < 18) return 'Добрый день'
  return 'Добрый вечер'
}

// Шапка страницы: заголовок слева, справа дополнительные элементы и кнопка отчёта за смену
export default function Header({ title, subtitle, children, uploadButton = true }) {
  const { settings } = useSettings()
  return (
    <header className="head">
      <div>
        <h1>{title ?? `${greeting()}, ${settings.cafeName}!`}</h1>
        <p>{subtitle}</p>
      </div>
      <div className="head-actions">
        {children}
        {uploadButton && <a className="pill dark" href="#shift"><ClipboardIcon size={18} />Отчёт за смену</a>}
      </div>
    </header>
  )
}
