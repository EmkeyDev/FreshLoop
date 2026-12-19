# Ветки и коммиты

## Ветки

- `main` — рабочая версия. Напрямую в неё не коммитим, только через pull request.
- `feature/<что-делаем>` — новая функция: `feature/excel-import`, `feature/login`.
- `fix/<что-чиним>` — исправление: `fix/forecast-holidays`.
- `docs/<что>` — только документация.

Имена — латиницей, маленькими буквами, слова через дефис. Ветка живёт до слияния в `main`, потом удаляется.

## Коммиты

Одна мысль — один коммит, сообщение по-русски и по делу: «Импорт CSV из кассы Poster», а не «.» или «правки».

## Порядок работы

```bash
git switch main && git pull
git switch -c feature/название
# ... работа, коммиты ...
git push -u origin feature/название
# pull request в main на GitHub, после слияния:
git switch main && git pull && git branch -d feature/название
```
