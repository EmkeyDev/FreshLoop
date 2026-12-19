# FreshLoop — веб-панель кафе

React 19 + Vite. Описание проекта и запуск — в [README в корне](../README.md).

```
src/
  api/client.js     запросы к бэкенду (/api/...)
  utils/format.js   деньги, числа, склонения
  components/       общие части: Header, иконки, календарь остатков, кольцо, сегментная полоска
  pages/            экраны: Forecast, Upload, Bags, Analytics
  App.jsx           шапка и переключение вкладок (#forecast, #upload, #bags, #analytics)
  index.css         стили
```

```bash
npm install
npm run dev     # http://localhost:5173, /api проксируется на http://localhost:8080
npm run lint
npm run build
```
