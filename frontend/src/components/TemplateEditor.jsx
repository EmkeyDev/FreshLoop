import { useEffect, useState } from 'react'
import { api } from '../api/client.js'
import { DownIcon, FileIcon, LockIcon, PlusIcon, TrashIcon, UpIcon } from './Icons.jsx'

// Настройка столбцов шаблона: встроенные включаются/выключаются, свои добавляются и удаляются.
// Каждое изменение сразу сохраняется на сервере; при ошибке список возвращается как был.
export default function TemplateEditor() {
  const [cols, setCols] = useState(null)
  const [name, setName] = useState('')
  const [status, setStatus] = useState({ text: '', bad: false })

  useEffect(() => {
    api.templateColumns().then(setCols).catch((e) => setStatus({ text: e.message, bad: true }))
  }, [])

  async function commit(next, okText = 'Сохранено') {
    const prev = cols
    setCols(next)
    try {
      setCols(await api.saveTemplateColumns(next))
      setStatus({ text: okText, bad: false })
      return true
    } catch (e) {
      setCols(prev)
      setStatus({ text: e.message, bad: true })
      return false
    }
  }

  const toggle = (i) => commit(cols.map((c, n) => (n === i ? { ...c, enabled: !c.enabled } : c)))
  const remove = (i) => commit(cols.filter((_, n) => n !== i), `Столбец «${cols[i].name}» удалён`)
  const move = (i, d) => {
    const next = [...cols]
    ;[next[i], next[i + d]] = [next[i + d], next[i]]
    commit(next)
  }
  async function add(e) {
    e.preventDefault()
    const n = name.trim()
    if (!n) return
    const ok = await commit([...cols, { name: n, enabled: true, builtin: false, required: false, hint: 'свой столбец' }], `Столбец «${n}» добавлен`)
    if (ok) setName('')
  }
  async function reset() {
    try {
      setCols(await api.resetTemplateColumns())
      setStatus({ text: 'Вернули стандартный шаблон', bad: false })
    } catch (e) { setStatus({ text: e.message, bad: true }) }
  }

  const enabled = cols?.filter((c) => c.enabled).length ?? 0

  return (
    <section className="card dark s5 tpl">
      <div className="card-head">
        <h2>Шаблон FreshLoop</h2>
        <span className="small">{enabled} столбцов</span>
      </div>
      <p className="small">Выключите лишнее, добавьте свои столбцы для заметок. Порядок — стрелками.</p>

      {!cols && <p className="small" style={{ marginTop: 12 }}>Загружаем…</p>}
      <ul className="cols-list">
        {cols?.map((c, i) => (
          <li key={c.name} className={c.enabled ? '' : 'off'}>
            <span className="move">
              <button type="button" aria-label={`Выше: ${c.name}`} disabled={i === 0} onClick={() => move(i, -1)}><UpIcon size={14} /></button>
              <button type="button" aria-label={`Ниже: ${c.name}`} disabled={i === cols.length - 1} onClick={() => move(i, 1)}><DownIcon size={14} /></button>
            </span>
            <span className="col-name">
              {c.name}
              <small>{c.builtin ? c.hint : 'свой — FreshLoop не читает'}</small>
            </span>
            {c.required
              ? <span className="lock" title="Обязательный столбец"><LockIcon size={15} /></span>
              : c.builtin
                ? <button type="button" role="switch" aria-checked={c.enabled} aria-label={`${c.name}: ${c.enabled ? 'включён' : 'выключен'}`}
                    className={`switch${c.enabled ? ' on' : ''}`} onClick={() => toggle(i)}><i /></button>
                : <button type="button" className="icon-btn" aria-label={`Удалить ${c.name}`} onClick={() => remove(i)}><TrashIcon size={16} /></button>}
          </li>
        ))}
      </ul>

      <form className="add-col" onSubmit={add}>
        <input id="newcol" value={name} maxLength={40} placeholder="Новый столбец, например «Смена»" onChange={(e) => setName(e.target.value)} />
        <button type="submit" className="round-btn add" aria-label="Добавить столбец" disabled={!name.trim()}><PlusIcon size={18} /></button>
      </form>
      {status.text && <p className={`small status${status.bad ? ' bad' : ''}`} role="status">{status.text}</p>}

      <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', marginTop: 16 }}>
        <a className="pill" href={api.templateUrl}><FileIcon size={18} />Скачать шаблон</a>
        <a className="pill coral" href={api.sampleUrl}>Тестовые данные</a>
        <button type="button" className="pill ghost-dark" onClick={reset}>Как было</button>
      </div>
    </section>
  )
}
