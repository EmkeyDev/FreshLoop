import { useEffect, useState } from 'react'
import { api } from '../api/client.js'
import { money, num, currencySymbol } from '../utils/format.js'
import Header from '../components/Header.jsx'
import SegBar from '../components/SegBar.jsx'
import CountUp from '../components/CountUp.jsx'

const DOW = ['Пн', 'Вт', 'Ср', 'Чт', 'Пт', 'Сб', 'Вс']
const PERIODS = [7, 30, 90]

export default function Analytics() {
  const [days, setDays] = useState(30)
  const [s, setS] = useState(undefined)
  const [error, setError] = useState('')

  useEffect(() => {
    api.analytics(days).then(setS).catch((e) => setError(e.message))
  }, [days])

  const periodSwitch = (
    <div className="seg" style={{ width: 240 }} role="group" aria-label="Период">
      {PERIODS.map((d) => <button key={d} type="button" className={d === days ? 'on' : ''} onClick={() => setDays(d)}>{d} дней</button>)}
    </div>
  )
  const header = (sub) => <Header title="Аналитика" subtitle={sub}>{periodSwitch}</Header>

  if (error) return <>{header('Ошибка загрузки')}<div className="card"><p className="bad">{error}</p></div></>
  if (s === undefined) return header('Загружаем…')
  if (s === null) return <>{header('Данных пока нет')}<div className="card"><p className="mute">Загрузите отчёт о продажах.</p></div></>

  const c = s.current, p = s.previous
  const change = (a, b) => (b ? Math.round((a / b - 1) * 100) : null)
  const kpis = [
    ['Выручка', c.revenue, money, change(c.revenue, p.revenue), false],
    ['Продано', c.soldUnits, (n) => `${num(n)} шт.`, change(c.soldUnits, p.soldUnits), false],
    ['Остатки', c.leftoverUnits, (n) => `${num(n)} шт.`, change(c.leftoverUnits, p.leftoverUnits), true],
    ['Потери на остатках', c.wasteCost, money, change(c.wasteCost, p.wasteCost), true],
  ]
  const maxW = Math.max(1, ...s.weeks.map((w) => w.wasteCost))
  const maxD = Math.max(1, ...s.avgSoldByWeekday)
  const peak = s.avgSoldByWeekday.indexOf(Math.max(...s.avgSoldByWeekday))
  const fmt = (d) => new Date(d + 'T12:00').toLocaleDateString('ru-RU', { day: 'numeric', month: 'short' }).replace('.', '')

  return (
    <>
      {header(`${fmt(s.from)} — ${fmt(s.to)}, сравнение с предыдущими ${s.days} днями`)}
      <div className="grid">
        {kpis.map(([label, value, format, ch, lowerIsBetter]) => (
          <section className="card kpi s3" key={label}>
            <div className="label">{label}</div>
            <b><CountUp value={value} format={format} /></b>
            {ch != null && (
              <span className={`delta ${ch === 0 ? 'mute' : (ch < 0) === lowerIsBetter ? 'good' : 'bad'}`}>
                {ch > 0 ? '+' : ''}{ch}% к прошлому периоду
              </span>
            )}
          </section>
        ))}

        <section className="card dark s7">
          <div className="card-head"><h2>Потери на остатках по неделям</h2><span className="small">{currencySymbol()}, по себестоимости</span></div>
          <div className="bars">
            {s.weeks.map((w, i) => (
              <div key={w.start}>{num(w.wasteCost / 1000)}к<i className={w.wasteCost === maxW ? 'hot' : ''} style={{ height: `${(w.wasteCost / maxW) * 80}%`, '--i': i }} /></div>
            ))}
          </div>
          <div className="xl">{s.weeks.map((w) => <span key={w.start}>{fmt(w.start)}</span>)}</div>
        </section>

        <section className="card sand s5">
          <div className="card-head"><h2>Продажи по дням недели</h2><span className="small" style={{ color: '#5c554b' }}>шт. в день</span></div>
          <div className="bars">
            {s.avgSoldByWeekday.map((v, i) => (
              <div key={i} style={{ color: '#5c554b' }}>{num(v)}<i className={i === peak ? 'sun' : ''} style={{ height: `${(v / maxD) * 80}%`, background: i === peak ? undefined : '#f1ebe1', '--i': i }} /></div>
            ))}
          </div>
          <div className="xl" style={{ color: '#5c554b' }}>{DOW.map((d) => <span key={d}>{d}</span>)}</div>
        </section>

        <section className="card s8">
          <div className="card-head"><h2>Что продаётся лучше</h2><span className="small">продано · доля остатков</span></div>
          <div className="rows">
            {s.products.map((x, n) => (
              <div className="item" key={x.product}>
                <span className={`avatar ${['yellow', 'coral', 'dark', ''][n % 4]}`}>{x.product[0]}</span>
                <div><div className="name">{x.product}</div><div className="small">выручка {money(x.revenue)}</div></div>
                <div className="meta">
                  <SegBar value={x.leftover} total={x.sold + x.leftover} segments={14} />
                  <span>остаток {Math.round(x.leftoverShare * 100)}%</span>
                </div>
                <div className="big"><CountUp value={x.sold} /><small>шт.</small></div>
              </div>
            ))}
          </div>
        </section>

        <section className="card s4">
          <h2>Сюрприз-пакеты</h2>
          <p className="small">за всё время</p>
          <div className="rows" style={{ marginTop: 14 }}>
            <div className="item" style={{ gridTemplateColumns: 'minmax(0,1fr) auto' }}><span className="name">Забронировано</span><span className="big">{s.bags.booked}</span></div>
            <div className="item" style={{ gridTemplateColumns: 'minmax(0,1fr) auto' }}><span className="name">Доход кафе</span><span className="big">{money(s.bags.cafeIncome)}</span></div>
            <div className="item" style={{ gridTemplateColumns: 'minmax(0,1fr) auto' }}><span className="name">Комиссия FreshLoop</span><span className="big">{money(s.bags.commission)}</span></div>
          </div>
        </section>
      </div>
    </>
  )
}
