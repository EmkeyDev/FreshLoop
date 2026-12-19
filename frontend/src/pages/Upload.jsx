import { useState } from 'react'
import { api } from '../api/client.js'
import Header from '../components/Header.jsx'
import { UploadIcon } from '../components/Icons.jsx'
import TemplateEditor from '../components/TemplateEditor.jsx'

export default function Upload() {
  const [busy, setBusy] = useState(false)
  const [result, setResult] = useState(null)
  const [error, setError] = useState('')
  const [drag, setDrag] = useState(false)

  async function send(file) {
    if (!file) return
    setBusy(true); setError(''); setResult(null)
    try {
      setResult(await api.importFile(file))
    } catch (e) {
      setError(e.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      <Header title="Загрузка продаж" subtitle="Отчёт из Excel или кассы — модель сразу переобучится" uploadButton={false} />
      <div className="grid">
        <div className="stack s7">
          <label
            className={`drop${drag ? ' over' : ''}`}
            onDragOver={(e) => { e.preventDefault(); setDrag(true) }}
            onDragLeave={() => setDrag(false)}
            onDrop={(e) => { e.preventDefault(); setDrag(false); send(e.dataTransfer.files[0]) }}
          >
            <input type="file" accept=".xlsx,.xls,.csv" onChange={(e) => { send(e.target.files[0]); e.target.value = '' }} />
            <span className="ic"><UploadIcon size={24} /></span>
            <h2>{busy ? 'Загружаем…' : 'Перетащите файл сюда'}</h2>
            <span className="small">или нажмите, чтобы выбрать · .xlsx, .xls, .csv до 10 МБ</span>
          </label>
          {error && <div className="note bad" role="alert">{error}</div>}
          {result && <Result r={result} />}
        </div>

        <TemplateEditor />
      </div>
    </>
  )
}

function Result({ r }) {
  const fmt = (d) => new Date(d + 'T12:00').toLocaleDateString('ru-RU')
  return (
    <section className="card" role="status">
      <h2>Сохранено {r.saved} строк{r.from ? ` с ${fmt(r.from)} по ${fmt(r.to)}` : ''}</h2>
      <p className="small" style={{ marginTop: 4 }}>Прочитано: {r.rowsRead} · новых: {r.created} · обновлено: {r.updated} · с ошибками: {r.skipped}</p>
      {r.newProducts.length > 0 && <p className="small" style={{ marginTop: 8 }}>Новые товары: {r.newProducts.join(', ')}.</p>}
      {r.errors.length > 0 && <ul className="errors">{r.errors.map((e) => <li key={e.row}>Строка {e.row}: {e.message}</li>)}</ul>}
    </section>
  )
}
