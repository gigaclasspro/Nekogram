Ниже — короткий, но “агенту скармливаемый” план/спека для мода Nekogram (Android). Формат: цели → сущности → UI → пайплайн → данные → интеграции → нефункциональные требования.

---

## 0) Цель

Добавить в Nekogram модуль **Smart Monitor**:

* мониторит выбранные чаты/каналы/группы
* последовательно применяет правила обработки к каждому входящему сообщению
* создаёт **Notifications (events)** в ленте внутри приложения
* часть событий пушит активно (звук/вибро/heads-up), часть — тихо накапливает
* поддерживает правила с LLM/нейронкой: ключ пользователя + встроенный “limited free” провайдер (ваш)

---

## 1) UI/Настройки (ветка Mod)

**1.1 Settings → “Mod / Smart Monitor”**

* Master switch: Enable Smart Monitor
* Экспорт/импорт конфигурации (JSON)
* Debug log toggle
* “Privacy mode” (не хранить полный текст, хранить хэш/сниппет)

**1.2 Subscreens**
A) **Monitored Sources**

* список чатов/каналов/групп
* add/remove (выбор из диалогов)
* per-source overrides (включено/выключено, приоритет, тихий/громкий по умолчанию)

B) **Processing Rules**

* список правил (drag&drop order)
* rule enable toggle
* rule editor (тип правила + параметры)
* “Test rule” на вставленном тексте

C) **Alerts Inbox**

* внутренняя лента событий (как “входящие алерты”)
* фильтры: by source / by severity / by rule / unread only
* действия: mark read, mute source, disable rule, open original message, export

D) **Notification Policy**

* глобальные уровни: Critical / Normal / Silent
* маппинг: severity → Android notification channel
* настройки: звук/вибро/heads-up для Critical, бейдж/тихий для остальных
* quiet hours / DND

E) **AI / LLM Providers**

* Provider selection:

  * User key (OpenAI/другой внешний)
  * Built-in “Your Neural” (ограниченно бесплатный план)
* лимиты:

  * max calls/day
  * max tokens/message
  * fallback when quota exceeded (skip → silent / rules-only)

---

## 2) Сущности данных (модель)

**2.1 MonitoredSource**

* `source_id` (peerId/chatId)
* `title`
* `type` (user/group/channel)
* `enabled`
* `default_severity` (silent/normal/critical)
* `tags` (optional)

**2.2 Rule**

* `rule_id`
* `name`
* `enabled`
* `order`
* `scope`:

  * apply_to_all OR include_sources[] OR exclude_sources[]
* `condition` + `action`

**2.3 Event (Alert)**

* `event_id`
* `timestamp`
* `source_id`
* `message_ref` (dialogId + messageId)
* `matched_rule_id`
* `severity` (silent/normal/critical)
* `title` (коротко)
* `snippet` (опц. / редактируемо privacy mode)
* `labels` (topic/category)
* `status` (unread/read/archived)

**2.4 AIConfig**

* `provider` (external / built-in)
* `api_key_encrypted` (если внешний)
* quotas/counters
* prompt templates (опционально)

---

## 3) Пайплайн обработки (последовательно)

**Trigger:** onNewMessage(dialogId, messageId, text/media metadata)

**3.1 Prefilter**

* source is monitored?
* message type allowed? (text only by default; media caption optional)
* dedupe (messageId)

**3.2 Rules chain (ordered)**
Каждое правило получает `Context`:

* source, sender, text, entities (links, mentions), timestamp
* optional: last N messages context (off by default)

Rule может:

* `PASS` (ничего)
* `MATCH` → emit Event + choose severity + labels
* `TRANSFORM` → изменить snippet/title/labels
* `STOP` → прекратить дальнейшую обработку (если правило “поглотило”)

**3.3 Emit Event**

* сохранить в локальную БД
* обновить Alerts Inbox
* применить Notification Policy → отправить Android notification, если нужно

---

## 4) Типы правил (MVP)

1. **Keyword/Regex rule**

* include keywords, exclude keywords
* regex list
* case sensitivity
* severity override

2. **Sender rule**

* whitelist/blacklist sender IDs/usernames

3. **Link/domain rule**

* match URL domains, TG invite links, etc.

4. **LLM Topic Classifier rule**

* input: text (+ optional chat title)
* output: {topic, confidence, severity, title, summary}
* threshold for match
* caching by hash(text)

5. **LLM Extractor rule (optional)**

* “если похоже на лид/заказ/инцидент → извлечь поля”
* output stored in labels/metadata

---

## 5) Нотификации: активные vs накопительные

* Severity mapping:

  * **Critical** → звук + heads-up + вибро + lockscreen (опц.)
  * **Normal** → тихое уведомление (без heads-up), можно группировать
  * **Silent** → не пушить, только Inbox + badge counter (опц.)
* Группировка:

  * groupKey = “Smart Monitor”
  * summary notification per source (опционально)
* Rate limiting:

  * max notifications per minute; сверх лимита → только Inbox

---

## 6) Хранилище/инфраструктура

* Локальная БД (Room/SQLite):

  * sources, rules, events, provider quota
* Encryption:

  * API keys → Android Keystore + encrypted prefs
* Индексация:

  * простой поиск по events (FTS optional)

---

## 7) Интеграция в код Nekogram (ориентиры)

* Hook в слой получения сообщений (update handler) → вызвать `SmartMonitorService.handleMessage()`
* UI:

  * добавить пункт в Settings
  * новый экран Inbox (RecyclerView)
* Notifications:

  * Android NotificationChannels (“Smart Critical/Normal/Silent”)

---

## 8) Ограничения и дефолты (чтобы MVP взлетел)

* По умолчанию мониторим только выбранные источники
* По умолчанию только текст/подписи
* Контекст (история) выключен
* LLM правила выключены, пока не задан провайдер
* Privacy mode по умолчанию: хранить snippet до 200 символов

---

## 9) Acceptance Criteria (что считать готовым)

1. Пользователь может включить Mod ветку и добавить 3+ канала в мониторинг
2. Пользователь создаёт 2 правила (keyword + LLM) и задаёт порядок
3. На входящее сообщение создаётся Event в Inbox с ссылкой на оригинал
4. Critical события дают звук/heads-up, Silent — только накапливаются
5. LLM ключ хранится шифрованно, есть лимит и fallback при превышении
6. Конфиг экспортируется/импортируется без потерь

## 10) Добавь автотесты для нового функционала и запусти проверку