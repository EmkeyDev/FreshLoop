import { BagIcon } from './Icons.jsx'

const photos = [
  [/круассан|croissant/i, 'croissant'],
  [/с[эе]ндвич|бутерброд|sandwich/i, 'sandwich'],
  [/синнабон|булочк.*кориц|cinnamon roll/i, 'cinnamon-roll'],
  [/маффин|кекс|muffin/i, 'muffin'],
  [/хлеб|багет|bread|baguette/i, 'bread'],
]

export default function ProductPhoto({ name }) {
  const photo = photos.find(([pattern]) => pattern.test(name))?.[1]
  if (!photo) return <span className="product-photo"><BagIcon /></span>
  return <img className="product-photo" src={`/products/${photo}.jpg`} alt="" />
}
