import { useEffect, useState } from 'react'
import { api } from '../api/client.js'
import { money, num } from '../utils/format.js'
import Header from '../components/Header.jsx'
import { useSettings } from '../settings.js'
import WasteCalendar from '../components/WasteCalendar.jsx'
import Ring from '../components/Ring.jsx'
import ProductPhoto from '../components/ProductPhoto.jsx'
import CountUp from '../components/CountUp.jsx'
import { CloudIcon, RainIcon, SunIcon } from '../components/Icons.jsx'

const WEATHER = [
  { id: 'SUN', label: 'Солнце', Icon: SunIcon },
  { id: 'CLOUD', label: 'Облачно', Icon: CloudIcon },
  { id: 'RAIN', label: 'Осадки', Icon: RainIcon },
]
const BUFFERS = [
  { v: '0', label: 'Без запаса' },
  { v: '0.6', label: 'Небольшой запас' },
  { v: '1.2', label: 'Большой запас' },
]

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
  const header = (
    <Header title="Прогноз на завтра"
      subtitle={data ? `${settings.cafeName} · ${settings.cityName} · ${dateLabel}${data.holiday ? ', праздник' : ''}` : null} />
  )

  if (error) return <>{header}<div className="card"><h2>Прогноз недоступен</h2><p className="mute">{error}</p></div></>
  if (!data) return <>{header}<p className="small" role="status">Загружаем…</p></>
  if (!data.items.length) {
    return <>{header}<div className="card"><h2>Пока нет истории продаж</h2><p className="mute">Для прогноза нужен отчёт о продажах.</p><p style={{ marginTop: 14 }}><a className="pill dark" href="#upload">Загрузить отчёт</a></p></div></>
  }

  const items = [...data.items].sort((a, b) => b.recommended - a.recommended)
  const totalRec = items.reduce((s, i) => s + i.recommended, 0)
  const totalUsual = items.every((i) => i.usualBake != null)
    ? items.reduce((s, i) => s + i.usualBake, 0)
    : null

  return (
    <>
      {header}
      <div className="grid forecast">
        <div className="stack s7">
          <section className="card sand gauge">
            <div>
              <h2>Ожидаемая экономия</h2>
              <p className="saving"><CountUp value={data.totalSavingPerDay} format={money} /></p>
              {totalUsual != null && <p className="small">Обычно готовят {num(totalUsual)} шт.</p>}
            </div>
            <Ring value={totalRec} max={totalUsual} caption="План" unit=" шт." size={120} />
          </section>

          <section className="card bake-list">
            <h2>Сколько приготовить</h2>
            <div className="rows">
              {items.map((i) => (
                <div className="item product-row" key={i.productId}>
                  <ProductPhoto name={i.product} />
                  <div>
                    <div className="name">{i.product}</div>
                    <div className="small">Спрос ≈ {num(i.expectedDemand)} шт.</div>
                  </div>
                  <div className="big">
                    <b><CountUp value={i.recommended} /></b> шт.
                    {i.usualBake != null && <small>обычно {num(i.usualBake)}</small>}
                  </div>
                </div>
              ))}
            </div>
          </section>
        </div>

        <div className="stack s5">
          <section className="card dark">
            <WasteCalendar days={days} />
          </section>

          <section className="card">
            <h2>Параметры прогноза</h2>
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
            {data.weatherSource === 'auto' && <p className="small auto-note">Open-Meteo · {settings.cityName}</p>}
            {data.weatherSource === 'manual' && settings.autoWeather && (
              <button type="button" className="link-btn" onClick={() => { setWeather(null); setTemperature('') }}>Вернуть прогноз погоды</button>
            )}
            <label htmlFor="buf">Запас</label>
            <select id="buf" value={buffer} onChange={(e) => setBuffer(e.target.value)}>
              {BUFFERS.map((b) => <option key={b.v} value={b.v}>{b.label}</option>)}
            </select>
          </section>
        </div>
      </div>
    </>
  )
}
