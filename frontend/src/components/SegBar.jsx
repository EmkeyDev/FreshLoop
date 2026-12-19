// Полоска из сегментов, как «sessions completed»: закрашено value из total
export default function SegBar({ value, total, segments = 12, tone = 'coral' }) {
  const filled = total > 0 ? Math.round((value / total) * segments) : 0
  return (
    <span className="segbar" role="img" aria-label={`${value} из ${total}`}>
      {Array.from({ length: segments }, (_, i) => <i key={i} className={i < filled ? tone : ''} style={{ '--i': i }} />)}
    </span>
  )
}
