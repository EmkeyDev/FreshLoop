// Календарь последних недель: каждый день окрашен по доле остатков
const DOW = ['Пн', 'Вт', 'Ср', 'Чт', 'Пт', 'Сб', 'Вс']
const LOW = 0.12, HIGH = 0.22

const parse = (d) => new Date(d + 'T12:00')
const key = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`

export default function WasteCalendar({ days }) {
  if (!days?.length) return <p className="small">Нет данных по дням.</p>
  const byDate = Object.fromEntries(days.map((d) => [d.date, d]))
  const last = parse(days.at(-1).date)

  // Пять полных недель, последняя — та, где последний день с данными
  const start = new Date(last)
  start.setDate(start.getDate() - ((start.getDay() + 6) % 7) - 28)
  const cells = Array.from({ length: 35 }, (_, i) => {
    const d = new Date(start)
    d.setDate(start.getDate() + i)
    return d
  })

  const month = last.toLocaleDateString('ru-RU', { month: 'long' })
  return (
    <>
      <div className="card-head">
        <h2>Остатки по дням</h2>
        <span className="small">до {last.getDate()} {last.toLocaleDateString('ru-RU', { month: 'short' }).replace('.', '')} · {month}</span>
      </div>
      <div className="cal">
        {DOW.map((d) => <span key={d} className="dow">{d}</span>)}
        {cells.map((d, i) => {
          const k = key(d), x = byDate[k]
          const share = x ? x.leftover / Math.max(1, x.sold + x.leftover) : null
          const cls = share == null ? 'empty' : share < LOW ? 'low' : share > HIGH ? 'high' : 'mid'
          const title = x ? `${d.toLocaleDateString('ru-RU')}: продано ${x.sold}, осталось ${x.leftover} (${Math.round(share * 100)}%)` : 'нет данных'
          return <span key={k} className={`d ${cls}${k === key(last) ? ' last' : ''}`} title={title} style={{ '--i': i }}>{d.getDate()}</span>
        })}
      </div>
      <div className="cal-legend">
        <span><i style={{ background: 'var(--yellow)' }} />остатков меньше {LOW * 100}%</span>
        <span><i style={{ background: '#3a3732' }} />норма</span>
        <span><i style={{ background: 'var(--coral)' }} />больше {HIGH * 100}% — перепекли</span>
      </div>
    </>
  )
}
