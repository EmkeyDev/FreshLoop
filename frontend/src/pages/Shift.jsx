import { useEffect, useMemo, useState } from 'react'
import { api } from '../api/client.js'
import { currencySymbol, money, num, plural } from '../utils/format.js'
import { useSettings } from '../settings.js'
import Header from '../components/Header.jsx'
import CountUp from '../components/CountUp.jsx'
import { CheckIcon, CloudIcon, PlusIcon, RainIcon, SunIcon } from '../components/Icons.jsx'

const WEATHER = [['SUN', 'Солнце', SunIcon], ['CLOUD', 'Облачно', CloudIcon], ['RAIN', 'Дождь', RainIcon]]
const AVATAR = ['yellow', 'coral', 'dark', '']

// Сегодня по местному времени в формате 2026-12-19
const isoDay = (d = new Date()) => new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 10)
const longDay = (iso) => new Date(`${iso}T12:00`).toLocaleDateString('ru-RU', { weekday: 'long', day: 'numeric', month: 'long' })
const toInt = (v) => (v === '' || v == null ? null : Number(v))
const draftKey = (date) => `freshloop:shift:${date}`

// Строки формы из ответа сервера; неотправленный черновик из браузера важнее
function initial(report) {
  const saved = JSON.parse(localStorage.getItem(draftKey(report.date)) ?? 'null')
  if (saved) return saved
  return {
    weather: report.weather ?? '',
    temperature: report.temperature ?? '',
    rows: Object.fromEntries(report.lines.map((l) => [l.productId, {
      baked: l.baked ?? '', sold: l.sold ?? '', wasted: l.wasted ?? '',
    }])),
  }
}

// Сюрприз-пакеты из остатков: примерно по 4 штуки в пакете, покупателю — треть цены
function bagOffer(result) {
  const quantity = Math.min(50, Math.max(1, Math.round(result.leftover / 4)))
  const foodValue = Math.max(100, Math.round(result.leftoverValue / quantity / 100) * 100)
  const price = Math.max(50, Math.round(foodValue / 3 / 50) * 50)
  return { quantity, foodValue, price, contents: result.leftoverItems.join(', ').slice(0, 200) }
}

export default function Shift() {
  const { settings } = useSettings()
  const today = isoDay()
  const [date, setDate] = useState(today)
  const [report, setReport] = useState(null)
  const [form, setForm] = useState(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [result, setResult] = useState(null)
  const [bag, setBag] = useState(null)
  const [newProduct, setNewProduct] = useState({ name: '', price: '' })
  const [version, setVersion] = useState(0)

  useEffect(() => {
    let alive = true
    api.shiftReport(date)
      .then((r) => { if (alive) { setReport(r); setForm(initial(r)); setError('') } })
      .catch((e) => alive && setError(e.message))
    return () => { alive = false }
  }, [date, version])

  // Черновик сохраняется в браузере, пока отчёт не отправлен
  useEffect(() => {
    if (form && report && !result) localStorage.setItem(draftKey(report.date), JSON.stringify(form))
  }, [form, report, result])

  const totals = useMemo(() => {
    if (!report || !form) return { sold: 0, left: 0, value: 0, filled: 0 }
    let sold = 0, left = 0, value = 0, filled = 0
    for (const l of report.lines) {
      const r = form.rows[l.productId] ?? {}
      const s = toInt(r.sold), b = toInt(r.baked)
      const w = toInt(r.wasted) ?? (b != null && s != null ? Math.max(0, b - s) : 0)
      if (s == null) continue
      filled++
      sold += s
      left += w
      value += w * (l.price ?? 0)
    }
    return { sold, left, value, filled }
  }, [report, form])

  const changeDate = (d) => { setResult(null); setBag(null); setReport(null); setForm(null); setDate(d) }
  const setRow = (id, key) => (e) => setForm({ ...form, rows: { ...form.rows, [id]: { ...form.rows[id], [key]: e.target.value } } })

  async function submit(e) {
    e.preventDefault()
    setBusy(true)
    setError('')
    try {
      const res = await api.submitShiftReport({
        date,
        weather: form.weather || null,
        temperature: toInt(form.temperature),
        lines: report.lines.map((l) => {
          const r = form.rows[l.productId] ?? {}
          return { productId: l.productId, baked: toInt(r.baked), sold: toInt(r.sold), wasted: toInt(r.wasted) }
        }),
      })
      localStorage.removeItem(draftKey(date))
      setResult(res)
      scrollTo({ top: 0, behavior: 'smooth' })
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(false)
    }
  }

  async function addProduct(e) {
    e.preventDefault()
    try {
      await api.createProduct({ name: newProduct.name, price: toInt(newProduct.price) })
      setNewProduct({ name: '', price: '' })
      setVersion((v) => v + 1)
    } catch (err) { setError(err.message) }
  }

  async function publishBag() {
    setBusy(true)
    try {
      await api.createBag({ cafeName: settings.cafeName, ...offer })
      setBag(offer)
    } catch (err) { setError(err.message) } finally { setBusy(false) }
  }

  const offer = result && result.leftover > 0 ? bagOffer(result) : null

  return (
    <>
      <Header title="Отчёт за смену" subtitle={`Итоги дня — ${longDay(date)}`} uploadButton={false}>
        <input type="date" aria-label="Дата смены" value={date} max={today} onChange={(e) => e.target.value && changeDate(e.target.value)} style={{ width: 170 }} />
      </Header>

      {result && (
        <section className="card sand done">
          <span className="done-ic"><CheckIcon size={26} /></span>
          <div>
            <h2>Отчёт сохранён. Прогноз на завтра уже пересчитан.</h2>
            <p className="small">
              {result.products} {plural(result.products, ['товар', 'товара', 'товаров'])}, продано {num(result.sold)} шт.
              {result.leftover > 0 ? `, осталось ${num(result.leftover)} шт. на ${money(result.leftoverValue)}` : ', остатков нет — отличная смена'}
            </p>
            {offer && date === today && !bag && (
              <p className="small">В пакетах: {offer.contents}. Ценность пакета {money(offer.foodValue)}, покупателю — {money(offer.price)}.</p>
            )}
          </div>
          <div className="done-actions">
            {offer && date === today && !bag && (
              <button className="pill coral" type="button" disabled={busy} onClick={publishBag}>
                Выставить {offer.quantity} {plural(offer.quantity, ['сюрприз-пакет', 'сюрприз-пакета', 'сюрприз-пакетов'])} по {money(offer.price)}
              </button>
            )}
            {bag && <a className="pill coral" href="#bags">Пакеты выставлены — открыть</a>}
            <a className="pill dark" href="#forecast">Прогноз на завтра</a>
            <button className="pill ghost" type="button" onClick={() => { setResult(null); setBag(null); setVersion((v) => v + 1) }}>Исправить отчёт</button>
          </div>
        </section>
      )}

      {error && <p className="card error-note" role="alert">{error}</p>}
      {!report && !error && <p className="small">Загружаем товары…</p>}

      {report && form && !result && (
        <form className="grid" onSubmit={submit}>
          <section className="card s8">
            <div className="card-head">
              <h2>Что было за смену</h2>
              <span className="small">{report.submitted ? 'Отчёт уже отправлялся — можно исправить' : 'Пустые строки — товар не готовили'}</span>
            </div>
            <div className="shift-head" aria-hidden="true"><span /><span /><span>Испекли</span><span>Продали</span><span>Осталось</span></div>
            <div className="rows">
              {report.lines.map((l, i) => {
                const r = form.rows[l.productId] ?? { baked: '', sold: '', wasted: '' }
                const auto = r.baked !== '' && r.sold !== '' ? Math.max(0, r.baked - r.sold) : ''
                return (
                  <div className="item shift-row" key={l.productId} style={{ animationDelay: `${i * 50}ms` }}>
                    <span className={`avatar ${AVATAR[i % AVATAR.length]}`}>{l.product[0]}</span>
                    <div>
                      <div className="name">{l.product}</div>
                      <div className="meta">
                        {l.advised != null && <span>модель советовала {l.advised}</span>}
                        {l.price != null && <span>{money(l.price)}</span>}
                      </div>
                    </div>
                    <input type="number" min="0" max="10000" inputMode="numeric" aria-label={`${l.product}: испекли`} value={r.baked} placeholder={l.advised ?? ''} onChange={setRow(l.productId, 'baked')} />
                    <input type="number" min="0" max="10000" inputMode="numeric" aria-label={`${l.product}: продали`} value={r.sold} onChange={setRow(l.productId, 'sold')} required={r.baked !== '' || r.wasted !== ''} />
                    <input type="number" min="0" max="10000" inputMode="numeric" aria-label={`${l.product}: осталось`} value={r.wasted} placeholder={auto === '' ? '' : String(auto)} title="Пусто — посчитаем как испекли − продали" onChange={setRow(l.productId, 'wasted')} />
                  </div>
                )
              })}
            </div>

            <div className="add-product">
              <input aria-label="Новый товар" placeholder="Нет в списке? Новый товар" maxLength={120} value={newProduct.name} onChange={(e) => setNewProduct({ ...newProduct, name: e.target.value })} />
              <input aria-label={`Цена нового товара, ${currencySymbol()}`} type="number" min="0" placeholder={`Цена, ${currencySymbol()}`} value={newProduct.price} onChange={(e) => setNewProduct({ ...newProduct, price: e.target.value })} />
              <button type="button" className="pill ghost" disabled={!newProduct.name.trim()} onClick={addProduct}><PlusIcon size={16} />Добавить</button>
            </div>
          </section>

          <section className="card dark s4 shift-side">
            <h2>Погода в этот день</h2>
            <div className="seg dark-seg" style={{ marginTop: 12 }}>
              {WEATHER.map(([id, label, Icon]) => (
                <button key={id} type="button" className={id === form.weather ? 'on' : ''} aria-pressed={id === form.weather}
                  onClick={() => setForm({ ...form, weather: form.weather === id ? '' : id })}>
                  <Icon size={18} />{label}
                </button>
              ))}
            </div>
            {report.weatherSource === 'auto' && form.weather === (report.weather ?? '') && String(form.temperature) === String(report.temperature ?? '') && (
              <p className="small auto-note">Подставлено само из погоды ({report.city}). Можно поправить.</p>
            )}
            <label htmlFor="shift-temp">Температура, °C</label>
            <input id="shift-temp" type="number" min="-50" max="50" value={form.temperature} placeholder="например −5" onChange={(e) => setForm({ ...form, temperature: e.target.value })} />

            <div className="shift-sum">
              <div><small>Продано</small><b><CountUp value={totals.sold} /> шт.</b></div>
              <div><small>Осталось</small><b><CountUp value={totals.left} /> шт.</b></div>
              <div className="wide"><small>Остатки на сумму</small><b><CountUp value={totals.value} format={money} /></b></div>
            </div>

            <button className="pill submit" type="submit" disabled={busy || totals.filled === 0}>
              {busy ? 'Отправляем…' : report.submitted ? 'Сохранить исправления' : 'Отправить отчёт'}
            </button>
            <p className="small" style={{ marginTop: 10, color: '#a39d93' }}>
              {totals.filled === 0 ? 'Впишите, сколько продали, хотя бы по одному товару.' : `Заполнено товаров: ${totals.filled} из ${report.lines.length}. Черновик сохраняется сам.`}
            </p>
          </section>
        </form>
      )}
    </>
  )
}
