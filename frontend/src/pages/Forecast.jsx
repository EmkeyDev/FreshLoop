import { useEffect, useState } from 'react'
import { api } from '../api/client.js'
import { money, plural } from '../utils/format.js'
import Header from '../components/Header.jsx'
import { useSettings } from '../settings.js'
import WasteCalendar from '../components/WasteCalendar.jsx'
import Ring from '../components/Ring.jsx'
import SegBar from '../components/SegBar.jsx'
import CountUp from '../components/CountUp.jsx'
import { CloudIcon, RainIcon, SunIcon } from '../components/Icons.jsx'

const WEATHER = [
  { id: 'SUN', label: 'Солнце', Icon: SunIcon },
  { id: 'CLOUD', label: 'Облачно', Icon: CloudIcon },
  { id: 'RAIN', label: 'Осадки', Icon: RainIcon },
]
const BUFFERS = [
  { v: '0', label: 'Без запаса — минимум отходов' },
  { v: '0.6', label: 'Небольшой запас — баланс' },
  { v: '1.2', label: 'Большой запас — чтобы точно хватило' },
]
const TONES = ['yellow', 'coral', 'dark', 'sand', 'sand', 'sand']
// Центры пузырей в процентах от карточки: крупные — правее, мелкие — по краям
const SPOTS = [[64, 52], [86, 74], [85, 25], [44, 78], [30, 80], [96, 50]]

// Склонения для заголовка; для остальных товаров пишем «название: N шт.»
const FORMS = {
  'круассан': ['круассан', 'круассана', 'круассанов'],
  'сэндвич': ['сэндвич', 'сэндвича', 'сэндвичей'],
  'маффин': ['маффин', 'маффина', 'маффинов'],
}

export default function Forecast() {
  const { settings } = useSettings()
  // null и пусто — погоду подставит сервер по прогнозу погоды в городе кафе
  const [weather, setWeather] = useState(null)
  const [temperature, setTemperature] = useState('')
  const [buffer, setBuffer] = useState('0.6')
  const [data, setData] = useState(null)
  const [days, setDays] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    let alive = true
    api.forecast({ weather, temperature, buffer })
      .then((d) => { if (alive) { setData(d); setError('') } })
      .catch((e) => alive && setError(e.message))
    return () => { alive = false }
  }, [weather, temperature, buffer])

  useEffect(() => {
    api.analytics(30).then((s) => setDays(s?.recentDays ?? [])).catch(() => setDays([]))
  }, [])

  // Что показывать в полях: выбранное вручную или подставленное сервером
  const shownWeather = weather ?? data?.weather ?? null
  const shownTemp = weather == null && temperature === '' ? (data?.temperature ?? '') : temperature
  // Меняя одно поле, второе фиксируем как было, чтобы не потерять подставленное значение
  const pickWeather = (id) => {
    if (temperature === '' && data?.temperature != null) setTemperature(String(data.temperature))
    setWeather(id)
  }
  const pickTemp = (v) => {
    if (weather == null && data?.weather) setWeather(data.weather)
    setTemperature(v)
  }

  const dateLabel = data ? new Date(data.date + 'T12:00').toLocaleDateString('ru-RU', { weekday: 'long', day: 'numeric', month: 'long' }) : ''
  const header = <Header subtitle={data ? `Вот что ждёт кафе завтра — ${dateLabel}${data.holiday ? ', праздник' : ''}` : 'Считаем прогноз…'} />

  if (error) return <>{header}<div className="card"><h2>Прогноз недоступен</h2><p className="mute">{error}</p></div></>
  if (!data) return header
  if (!data.items.length) {
    return <>{header}<div className="card"><h2>Пока нет истории продаж</h2><p className="mute">Загрузите отчёт — и здесь появится совет, сколько готовить.</p><p style={{ marginTop: 14 }}><a className="pill dark" href="#upload">Загрузить отчёт</a></p></div></>
  }

  const items = [...data.items].sort((a, b) => b.recommended - a.recommended)
  const maxRec = Math.max(...items.map((i) => i.recommended), 1)
  const totalRec = items.reduce((s, i) => s + i.recommended, 0)
  const totalUsual = items.reduce((s, i) => s + (i.usualBake ?? i.recommended), 0)
  const less = totalUsual > 0 ? Math.round((1 - totalRec / totalUsual) * 100) : 0

  return (
    <>
      {header}
      <div className="grid">
        <section className="card sand hero s7">
          <h2>{headline(data.items[0])}</h2>
          <p className="lead">Размер круга — сколько штук печь завтра. Модель учла день недели, погоду и праздники.</p>
          <div className="bubbles" aria-hidden="true">
            {items.slice(0, SPOTS.length).map((i, n) => {
              const size = Math.round(60 + 110 * Math.sqrt(i.recommended / maxRec))
              const [x, y] = SPOTS[n]
              return (
                <div key={i.productId} className={`bubble ${TONES[n]}`}
                  style={{ width: size, height: size, left: `${x}%`, top: `${y}%`, fontSize: Math.max(10, size / 11) }}>
                  <span><b><CountUp value={i.recommended} /></b>{short(i.product)}</span>
                </div>
              )
            })}
          </div>
          <div className="legend">
            {items.slice(0, 3).map((i, n) => (
              <span key={i.productId}><i style={{ background: `var(--${TONES[n] === 'dark' ? 'ink' : TONES[n]})` }} />{i.product}</span>
            ))}
          </div>
        </section>

        <section className="card dark s5">
          <WasteCalendar days={days} />
        </section>

        <div className="stack s4">
          <section className="card">
            <div className="gauge">
              <div>
                <h2>Экономия завтра</h2>
                <p className="small">если печь по совету, а не «как обычно»</p>
                <p style={{ marginTop: 14, fontSize: 22, fontWeight: 800 }}><CountUp value={data.totalSavingPerDay} format={money} /></p>
                <p className="small">по себестоимости</p>
              </div>
              <Ring value={totalRec} max={totalUsual} caption="печём" unit=" шт." size={140} />
            </div>
            <p className="small" style={{ marginTop: 8 }}>
              {less > 0 ? `На ${less}% меньше обычных ${totalUsual} шт.` : `Не меньше обычных ${totalUsual} шт. — спрос высокий`}
            </p>
          </section>

          <section className="card">
            <h2>Условия завтра</h2>
            <label>Погода</label>
            <div className="seg">
              {WEATHER.map(({ id, label, Icon }) => (
                <button key={id} type="button" className={id === shownWeather ? 'on' : ''} aria-pressed={id === shownWeather} onClick={() => pickWeather(id)}>
                  <Icon size={18} />{label}
                </button>
              ))}
            </div>
            <label htmlFor="temp">Температура, °C</label>
            <input id="temp" type="number" value={shownTemp} onChange={(e) => pickTemp(e.target.value)} />
            {data.weatherSource === 'auto' && <p className="small auto-note">По прогнозу погоды ({settings.cityName}). Можно поменять, чтобы прикинуть другой сценарий.</p>}
            {data.weatherSource === 'manual' && settings.autoWeather && (
              <button type="button" className="link-btn" onClick={() => { setWeather(null); setTemperature('') }}>Вернуть прогноз погоды</button>
            )}
            <label htmlFor="buf">Запас сверх прогноза</label>
            <select id="buf" value={buffer} onChange={(e) => setBuffer(e.target.value)}>
              {BUFFERS.map((b) => <option key={b.v} value={b.v}>{b.label}</option>)}
            </select>
          </section>
        </div>

        <section className="card s8">
          <div className="card-head">
            <h2>Сколько печь завтра</h2>
            <span className="small">совет · обычно</span>
          </div>
          <div className="rows">
            {data.items.map((i, n) => (
              <div className="item" key={i.productId}>
                <span className={`avatar ${['yellow', 'coral', 'dark', ''][n % 4]}`}>{i.product[0]}</span>
                <div>
                  <div className="name">{i.product}</div>
                  <div className="small">спрос ≈ {Math.round(i.expectedDemand)} шт. · ошибка ±{i.meanAbsError}</div>
                </div>
                <div className="meta">
                  <SegBar value={i.recommended} total={Math.max(i.recommended, i.usualBake ?? 0)} segments={14} />
                  {i.avoidedLeftover > 0
                    ? <span className="bad">−{i.avoidedLeftover} шт. · {money(i.savingPerDay)}</span>
                    : <span>как обычно или больше</span>}
                </div>
                <div className="big"><CountUp value={i.recommended} />{i.usualBake != null && <small>обычно {i.usualBake}</small>}</div>
              </div>
            ))}
          </div>
        </section>
      </div>
    </>
  )
}

function headline(i) {
  const forms = FORMS[i.product.toLowerCase()]
  const what = forms ? `${i.recommended} ${plural(i.recommended, forms)}` : `${i.product.toLowerCase()}: ${i.recommended} шт.`
  if (i.usualBake == null) return `Завтра испеки ${what}`
  if (i.recommended < i.usualBake) return `Завтра испеки ${what}, а не ${i.usualBake}`
  if (i.recommended === i.usualBake) return `Завтра испеки ${what}, как обычно`
  return `Завтра испеки ${what} — спрос выше обычного`
}

// «Булочка с корицей» → «Булочка» для подписи в пузыре
const short = (name) => name.split(' ')[0].toLowerCase()
