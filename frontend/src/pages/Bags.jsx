import { useEffect, useState } from 'react'
import { api } from '../api/client.js'
import { currencySymbol, money } from '../utils/format.js'
import { useSettings } from '../settings.js'
import Header from '../components/Header.jsx'
import ProductPhoto from '../components/ProductPhoto.jsx'
import { PlusIcon } from '../components/Icons.jsx'
import './Bags.css'

const empty = (s) => ({ cafeName: s.cafeName, contents: 'круассаны, булочки с корицей', foodValue: s.bagValueHint, price: s.bagPriceHint, quantity: 4, pickupFrom: '19:00' })

export default function Bags() {
  const [bags, setBags] = useState([])
  const [bookings, setBookings] = useState([])
  const { settings } = useSettings()
  const [form, setForm] = useState(() => empty(settings))
  const [msg, setMsg] = useState('')
  const [version, setVersion] = useState(0)
  const load = () => setVersion((v) => v + 1)

  useEffect(() => {
    let alive = true
    Promise.all([api.bags(), api.bookings()])
      .then(([b, k]) => { if (alive) { setBags(b); setBookings(k) } })
      .catch((e) => alive && setMsg(e.message))
    return () => { alive = false }
  }, [version])

  const act = (fn, ok) => async () => {
    try { const r = await fn(); setMsg(typeof ok === 'function' ? ok(r) : ok); load() } catch (e) { setMsg(e.message) }
  }
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })
  const discount = form.foodValue > 0 ? Math.max(0, Math.round((1 - form.price / form.foodValue) * 100)) : 0

  async function submit(e) {
    e.preventDefault()
    await act(() => api.createBag({ ...form, foodValue: +form.foodValue, price: +form.price, quantity: +form.quantity }),
      'Пакет выставлен')()
  }

  return (
    <>
      <Header title="Сюрприз-пакеты" />
      {msg && <div className="note" role="status">{msg}</div>}
      <div className="grid bags">
        <form className="card sand s5" onSubmit={submit}>
          <h2>Выставить пакет</h2>
          <p className="small">Скидка {discount}% · кафе получит {money(form.price * 0.88)} за пакет</p>
          <label htmlFor="cafe">Кафе</label><input id="cafe" value={form.cafeName} onChange={set('cafeName')} required style={{ background: '#f1ebe1' }} />
          <label htmlFor="what">Что внутри</label><input id="what" value={form.contents} onChange={set('contents')} style={{ background: '#f1ebe1' }} />
          <div className="form-grid">
            <div><label htmlFor="val">Стоимость еды, {currencySymbol()}</label><input id="val" type="number" min="100" value={form.foodValue} onChange={set('foodValue')} style={{ background: '#f1ebe1' }} /></div>
            <div><label htmlFor="pr">Цена пакета, {currencySymbol()}</label><input id="pr" type="number" min="50" value={form.price} onChange={set('price')} style={{ background: '#f1ebe1' }} /></div>
            <div><label htmlFor="q">Сколько пакетов</label><input id="q" type="number" min="1" max="50" value={form.quantity} onChange={set('quantity')} style={{ background: '#f1ebe1' }} /></div>
            <div><label htmlFor="t">Забрать с</label><input id="t" type="time" value={form.pickupFrom} onChange={set('pickupFrom')} style={{ background: '#f1ebe1' }} /></div>
          </div>
          <button className="pill dark" type="submit" style={{ marginTop: 18, width: '100%', justifyContent: 'center' }}><PlusIcon size={18} />Опубликовать</button>
        </form>

        <section className="card s7 available-bags">
          <div className="card-head"><h2>Предложения</h2></div>
          {bags.length === 0 && <p className="mute">Пакетов пока нет.</p>}
          <div className="rows bag-list">
            {bags.map((b) => (
              <div className="item bag-row" key={b.id}>
                <ProductPhoto name={b.contents?.split(',')[0]} />
                <div>
                  <div className="name">{b.cafeName}</div>
                  <div className="small">{b.contents}</div>
                </div>
                <div className="meta">
                  <span className="tag yellow">−{b.discountPercent}%</span>
                  <span className="tag">с {b.pickupFrom?.slice(0, 5)}</span>
                  <span>осталось {b.left} из {b.quantity}</span>
                </div>
                <div className="bag-offer">
                  <div className="bag-price">{money(b.price)}<s>{money(b.foodValue)}</s></div>
                  <div className="bag-actions">
                    <button type="button" className="pill dark small" disabled={b.left < 1}
                      onClick={act(() => api.book(b.id), (k) => `Забронировано: ${k.cafeName}, код ${k.code}`)}>
                      {b.left > 0 ? 'Забронировать' : 'Разобрали'}
                    </button>
                    <button type="button" className="pill ghost small" onClick={act(() => api.deleteBag(b.id), 'Пакет снят с продажи')}>Снять</button>
                  </div>
                </div>
              </div>
            ))}
          </div>
        </section>

        <section className="card dark s12">
          <div className="card-head"><h2>Брони</h2><span className="small">покупатель показывает код на кассе</span></div>
          {bookings.length === 0 && <p className="small">Броней пока нет.</p>}
          <div className="grid" style={{ gap: 12 }}>
            {bookings.map((k) => (
              <div key={k.code} className="s4 booking">
                <div><div className="code">{k.code}</div><div className="small">{k.cafeName} · с {k.pickupFrom?.slice(0, 5)}</div></div>
                <button type="button" className="pill small" onClick={act(() => api.cancelBooking(k.code), 'Бронь отменена')}>Отменить</button>
              </div>
            ))}
          </div>
        </section>
      </div>
    </>
  )
}
