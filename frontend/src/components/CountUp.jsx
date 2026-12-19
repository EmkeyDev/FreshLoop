import { useEffect, useRef, useState } from 'react'

const reduced = () => matchMedia('(prefers-reduced-motion: reduce)').matches

// Плавно досчитывает число от прежнего значения до нового; format — как показать
export default function CountUp({ value, format = (n) => Math.round(n).toLocaleString('ru-RU'), duration = 900 }) {
  const [shown, setShown] = useState(reduced() ? value : 0)
  const from = useRef(shown)

  useEffect(() => {
    if (reduced()) { from.current = value; return }
    const start = performance.now(), a = from.current
    let raf
    const tick = (t) => {
      const k = Math.min(1, (t - start) / duration)
      const v = a + (value - a) * (1 - (1 - k) ** 3)
      setShown(v)
      from.current = v
      if (k < 1) raf = requestAnimationFrame(tick)
    }
    raf = requestAnimationFrame(tick)
    return () => cancelAnimationFrame(raf)
  }, [value, duration])

  return format(shown)
}
