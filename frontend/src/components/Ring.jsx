import CountUp from './CountUp.jsx'

// Кольцевой индикатор: доля value/max, число в центре досчитывается
export default function Ring({ value, max, caption, unit = '', size = 150 }) {
  const r = 58, c = 2 * Math.PI * r
  const share = max > 0 ? Math.min(1, value / max) : 0
  return (
    <div className="ring" style={{ width: size, height: size }}>
      <svg viewBox="0 0 140 140" width={size} height={size} aria-hidden="true">
        <circle cx="70" cy="70" r={r} fill="none" stroke="#ece7df" strokeWidth="10" />
        <circle cx="70" cy="70" r={r} fill="none" stroke="#f2705e" strokeWidth="10" strokeLinecap="round"
          strokeDasharray={`${c * share} ${c}`} style={{ '--c': c * share }} transform="rotate(-90 70 70)" />
      </svg>
      <div><small>{caption}</small><b><CountUp value={value} />{unit}</b></div>
    </div>
  )
}
