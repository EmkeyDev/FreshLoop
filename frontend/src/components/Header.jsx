import { ClipboardIcon } from './Icons.jsx'

// Шапка страницы: заголовок слева, справа дополнительные элементы и кнопка отчёта за смену
export default function Header({ title, subtitle, children, uploadButton = true }) {
  return (
    <header className="head">
      <div>
        <h1>{title}</h1>
        {subtitle && <p>{subtitle}</p>}
      </div>
      <div className="head-actions">
        {children}
        {uploadButton && <a className="pill dark" href="#shift"><ClipboardIcon size={18} />Отчёт за смену</a>}
      </div>
    </header>
  )
}
