import { useEffect, useState } from 'react'
import { api } from '../api/client.js'
import { money } from '../utils/format.js'
import Header from '../components/Header.jsx'
import { CloudIcon, PinIcon, RainIcon, SunIcon } from '../components/Icons.jsx'
import { useSettings } from '../settings.js'

const WEATHER_ICON = { SUN: SunIcon, CLOUD: CloudIcon, RAIN: RainIcon }
const WEATHER_LABEL = { SUN: 'ясно', CLOUD: 'облачно', RAIN: 'осадки' }

export default function Settings() {
  const { settings, setSettings } = useSettings()
  const [options, setOptions] = useState(null)
  const [form, setForm] = useState({ cafeName: settings.cafeName, city: settings.city, currency: settings.currency, autoWeather: settings.autoWeather })
  const [country, setCountry] = useState(settings.country)
  const [convert, setConvert] = useState(true)
  const [rate, setRate] = useState('')
  const [weather, setWeather] = useState(undefined)
  const [status, setStatus] = useState({ text: '', bad: false })
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    api.settingsOptions().then(setOptions).catch((e) => setStatus({ text: e.message, bad: true }))
  }, [])

  // Погода сейчас — показывает, что автоматическая погода работает для выбранного города
  useEffect(() => {
    let alive = true
    api.weather().then((w) => alive && setWeather(w)).catch(() => alive && setWeather(null))
    return () => { alive = false }
  }, [settings.city, settings.autoWeather])

  const cur = (code) => options?.currencies.find((c) => c.code === code)
  const currencyChanged = form.currency !== settings.currency
  const approxRate = currencyChanged && options ? cur(form.currency).approxPerSom / cur(settings.currency).approxPerSom : null
  const shownRate = rate !== '' ? rate : approxRate ? String(+approxRate.toPrecision(3)) : ''
  const changed = form.cafeName.trim() !== settings.cafeName || form.city !== settings.city || currencyChanged || form.autoWeather !== settings.autoWeather

  function pickCountry(code) {
    const c = options.countries.find((x) => x.code === code)
    setCountry(code)
    setForm({ ...form, city: c.cities[0].id, currency: c.currency })
    setRate('')
  }

  async function save(e) {
    e.preventDefault()
    const r = Number(String(shownRate).replace(',', '.'))
    if (currencyChanged && convert && !(r > 0)) {
      setStatus({ text: 'Укажите курс — число больше нуля', bad: true })
      return
    }
    setBusy(true)
    try {
      const saved = await api.saveSettings({ ...form, convertRate: currencyChanged && convert ? r : null })
      setSettings(saved)
      setRate('')
      setStatus({ text: currencyChanged && convert ? 'Сохранено, цены пересчитаны' : 'Сохранено', bad: false })
    } catch (err) {
      setStatus({ text: err.message, bad: true })
    } finally {
      setBusy(false)
    }
  }

  const cities = options?.countries.find((c) => c.code === country)?.cities ?? []
  const WIcon = weather?.weather ? WEATHER_ICON[weather.weather] : null

  return (
    <>
      <Header title="Настройки" subtitle="Кафе, город и валюта — от них зависят прогноз, праздники и цены" uploadButton={false} />
      <form className="grid" onSubmit={save}>
        <section className="card s6">
          <h2>Кафе</h2>
          <label htmlFor="cafe-name">Название — так кафе видят покупатели сюрприз-пакетов</label>
          <input id="cafe-name" value={form.cafeName} maxLength={60} required onChange={(e) => setForm({ ...form, cafeName: e.target.value })} />

          <h2 style={{ marginTop: 26 }}>Регион</h2>
          <label>Страна</label>
          <div className="seg">
            {options?.countries.map((c) => (
              <button key={c.code} type="button" className={c.code === country ? 'on' : ''} aria-pressed={c.code === country} onClick={() => pickCountry(c.code)}>{c.name}</button>
            ))}
          </div>
          <label htmlFor="city">Город</label>
          <select id="city" value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })}>
            {cities.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
          <p className="small" style={{ marginTop: 10 }}>
            По городу берём часовой пояс («сегодня» и «завтра» по местному времени), погоду и праздники страны.
            Орозо айт и Курман айт пока отмечайте вручную на странице прогноза.
          </p>
        </section>

        <div className="s6 stack">
          <section className="card dark">
            <h2>Валюта</h2>
            <label htmlFor="currency">Все цены и суммы показываются в ней</label>
            <select id="currency" className="dark-input" value={form.currency} onChange={(e) => { setForm({ ...form, currency: e.target.value }); setRate('') }}>
              {options?.currencies.map((c) => <option key={c.code} value={c.code}>{c.name} ({c.symbol})</option>)}
            </select>
            {currencyChanged && options && (
              <div className="convert">
                <label className="check">
                  <input type="checkbox" checked={convert} onChange={(e) => setConvert(e.target.checked)} />
                  Пересчитать цены товаров и пакетов по курсу
                </label>
                {convert && (
                  <div className="rate">
                    <span>1 {cur(settings.currency).symbol} =</span>
                    <input aria-label="Курс" inputMode="decimal" value={shownRate} onChange={(e) => setRate(e.target.value)} />
                    <span>{cur(form.currency).symbol}</span>
                  </div>
                )}
                <p className="small">
                  {convert
                    ? 'Подставили примерный курс — проверьте его. Например, 150 станет ' + Math.round(150 * (Number(String(shownRate).replace(',', '.')) || 0)).toLocaleString('ru-RU') + ' ' + cur(form.currency).symbol + '.'
                    : 'Цены останутся теми же числами, поменяется только знак валюты.'}
                </p>
              </div>
            )}
          </section>

          <section className="card">
            <div className="card-head">
              <h2>Погода сама</h2>
              <button type="button" role="switch" aria-checked={form.autoWeather} aria-label="Автоматическая погода"
                className={`switch light${form.autoWeather ? ' on' : ''}`} onClick={() => setForm({ ...form, autoWeather: !form.autoWeather })}><i /></button>
            </div>
            <p className="small">
              Погоду и температуру подставляем в отчёт за смену и прогноз сами — по данным Open-Meteo для вашего города.
              Туда уходят только координаты города, данные кафе — нет.
            </p>
            <div className="weather-now">
              <PinIcon size={18} />
              {weather === undefined && <span>Проверяем погоду…</span>}
              {weather === null && <span>{settings.autoWeather ? 'Сервис погоды сейчас недоступен — можно вводить вручную' : 'Выключено — погоду вводите вручную'}</span>}
              {weather && <span>{weather.city}, сейчас <b>{weather.temperature > 0 ? '+' : ''}{weather.temperature}°</b>{WIcon && <><WIcon size={18} /> {WEATHER_LABEL[weather.weather]}</>}</span>}
            </div>
          </section>
        </div>

        <div className="s12 save-bar">
          <button className="pill dark" type="submit" disabled={busy || !changed || !form.cafeName.trim()}>{busy ? 'Сохраняем…' : 'Сохранить'}</button>
          {status.text && <span className={`small status${status.bad ? ' bad' : ''}`} role="status">{status.text}</span>}
          {!changed && !status.text && <span className="small">Пример цены: {money(settings.bagPriceHint)} — так выглядят суммы сейчас</span>}
        </div>
      </form>
    </>
  )
}
