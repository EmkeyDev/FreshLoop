import { useEffect, useRef, useState } from 'react'

const reduced = matchMedia('(prefers-reduced-motion: reduce)')

// Плавно досчитывает число от прежнего значения до нового; format — как показать
export default function CountUp({ value, format = (n) => Math.round(n).toLocaleString('ru-RU'), duration = 350 }) {
  const [shown, setShown] = useState(value)
  const from = useRef(shown)

  useEffect(() => {
    const start = performance.now(), a = from.current
    let raf
    const tick = (t) => {
      const k = Math.min(1, (t - start) / duration)
      const v = a + (value - a) * (1 - (1 - k) ** 3)
      setShown(v)
      from.current = v
      if (k < 1) raf = requestAnimationFrame(tick)
    }
    const finish = () => {
      cancelAnimationFrame(raf)
      from.current = value
      setShown(value)
    }
    if (!reduced.matches && a !== value) raf = requestAnimationFrame(tick)
    reduced.addEventListener('change', finish)
    return () => {
      cancelAnimationFrame(raf)
      reduced.removeEventListener('change', finish)
    }
  }, [value, duration])

  return format(reduced.matches ? value : shown)
}
