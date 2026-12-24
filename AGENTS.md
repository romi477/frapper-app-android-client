# AGENTS.md

Guidance for coding agents (Claude Code, Codex, etc.) working in this repository.

## Project purpose

`frapper-app-mob` is a **native Android client** for Frapper, a personal language-learning service (repo `frapper_app`, https://github.com/romi477/frapper_app, see its `AGENTS.md`). The backend stores Polish (`pl`) and English (`en`) phrase pairs parsed from screenshots; each phrase has a **word mask** (`1`/`0` per word) marking the highlighted grammatical construction.

This app reproduces the Frapper web UI (`frapper_app/api/app/static/index.html`) on Android, **except the Stories (`text_en`) feature**, which is out of scope. It talks to the same HTTP API, configured by the user at runtime (base URL + HTTP Basic Auth).

## Tech stack

- Kotlin, Jetpack Compose, Material 3. Single Activity (`MainActivity`).
- minSdk 36, target/compile SDK 37, AGP 9.x (built-in Kotlin support, no separate `kotlin-android` plugin), Gradle version catalog `gradle/libs.versions.toml`.
- Networking: Retrofit + OkHttp + kotlinx.serialization.
- Settings: Jetpack DataStore (Preferences); password encrypted with an Android Keystore AES-GCM key.
- Navigation: Navigation Compose with type-safe routes.
- DI: manual, via `AppContainer` created in the `Application` class. Do not add Hilt/Koin without asking.
- No local database. Do not add Room without asking.
- Add every dependency through `libs.versions.toml`; check the latest stable version before adding, and keep compatibility with the AGP/Kotlin versions in the catalog.

## Architecture

Single `:app` module, **package by feature**, layered inside: `ui` → `domain` ← `data`.

```
com.example.frapperappmob/        (package and applicationId stay as is)
  App.kt, AppContainer.kt, MainActivity.kt
  core/
    network/      OkHttp client, BaseUrlInterceptor, BasicAuthInterceptor, ApiError parsing
    settings/     SettingsRepository (DataStore + Keystore crypto)
    ui/           CompactField, ControlShape
    ui/theme/     Theme with per-language accent (PL #5e598a, EN #46769f)
  phrases/
    data/         PhraseApi (Retrofit), DTOs, PhraseRepository
    domain/       Phrase, Lang, QueryMode, QueryParser, MaskUtils
  canvas/
    domain/       Canvas, Batch, CanvasReducer (dedupe, shuffle, collapse, badges)
    ui/           MainScreen, MainViewModel, QueryBar, CanvasPager, PhraseCard, BadgesSheet
  editor/ui/      PhraseEditorScreen, PhraseEditorViewModel, MaskPicker
  settings/ui/    SettingsScreen, SettingsViewModel
```

Rules:
- Unidirectional data flow: each ViewModel exposes one `StateFlow<UiState>`; the UI sends events. No business logic or API calls in composables.
- `domain` is plain Kotlin with no Android imports, so it is unit-testable on the JVM.
- Repositories return `Result`-like types with a typed `ApiError` (`Unauthorized`, `NotFound`, `Validation(message)`, `Http(code)`, `Network`). Never let exceptions reach the UI.
- `PhraseApi` calls take an optional `@Tag config: ApiConfig`: the interceptors use it instead of the saved settings (Settings tests unsaved details this way).
- Every phrase loaded into a canvas keeps the `lang` it was fetched with; edit/delete send that `lang`, not the current toggle.
- The editor gets the phrase through its route (`EditorRoute`). `PhraseRepository.changes` announces saves and deletes; `MainViewModel` applies them: a new phrase goes on top of the active canvas in a `LANG · New · created` batch, an edit or delete reaches every card of that phrase (`lang` + `id`) on all canvases.

## Backend API contract

All endpoints need HTTP Basic Auth. Base URL comes from settings (e.g. `https://frapper.example.com`); paths below are appended to it. `GET /health` is unauthenticated, so use `GET /api/phrase/stats` to test credentials.

| Method | Path | Used for |
|---|---|---|
| GET | `/api/phrase/target-tag?lang=&tag=` | Tag mode (no tag = random tag) |
| GET | `/api/phrase/fetch-tail?lang=&tail=&count=` | Tail mode (server defaults tail=100, count=10) |
| GET | `/api/phrase/fetch-count?lang=&count=` | Count mode (default 10) |
| GET | `/api/phrase/fetch-slice?lang=&since_id=&count=` | Slice mode |
| GET | `/api/phrase/fetch-date?lang=&date=YYYY-MM-DD` | Date mode |
| GET | `/api/phrase/date-count?lang=&date=` | `{ "count": n }`, shown on the run button in Date mode |
| GET | `/api/phrase/stats` | `{ "pl": {count, max_id}, "en": {count, max_id} }` |
| GET | `/api/phrase/{id}?lang=` | ID mode (debug); returns a **list** |
| POST | `/api/phrase/manual?lang=` | Create phrase; body `PhraseUpdate` |
| PATCH | `/api/phrase/{id}?lang=` | Update phrase; body `PhraseUpdate` |
| DELETE | `/api/phrase/{id}?lang=` | Delete phrase (404 if missing) |

- `lang` is `pl` or `en`.
- Phrase response fields: `id, meta_id?, state, active, target, target_tag, translate, translate_tag, target_mask, translate_mask, message_id, message_date, metadata, created_at`. Parse leniently (`ignoreUnknownKeys = true`); show only the date part of `message_date`.
- `PhraseUpdate` = `{ target, translate, target_mask, translate_mask }`. Masks contain only `0`/`1`, and each mask's length must equal the word count of its text, or the server returns 422.
- Tag search: queries of 4+ chars use `LIKE '%tag%'`, shorter ones exact match; a trailing `==` forces exact match. The client passes the tag through as-is.
- Error bodies: `detail` is either a string or a list of `{ msg }`. Show the first message.
- **Do not call** ingest/service endpoints: `POST /api/phrase`, `/api/phrase-meta`, `/api/phrase/manual/bulk`, or any `/api/text-en` route.

The backend is the source of truth. If the contract looks different from this table, read `frapper_app/api/app/api/phrase.py` and `frapper_app/core/frapper_core/schemas.py`, and update this section.

## Feature parity with the web UI

In scope (mobile adaptation in brackets):
- Settings screen: base URL, username, password, test connection, "sign out" (clears credentials), debug mode toggle. If settings are empty, the app opens on Settings.
  Opened from the menu, Settings has no autosave: a **Save** button, enabled only after a field changes, tests the connection and applies the new details only if the test passes. Back with unsaved edits asks "Discard changes?". The debug mode switch applies immediately.
- **401 while using the app**: show a pinned banner above the results with an "Open settings" action. Do not navigate automatically. Block new requests until the connection is verified again; Settings then opens in the wrong-credentials state.
- Language toggle PL/EN (persisted); accent color follows the language.
- Query modes, in this tab order: **Count, Tag, Date, Tail, Slice** (person's decision 2026-12-20), plus **ID** when debug mode is on. Count is the mode on start. Input formats: Tail `count` or `tail:count`; Slice `since_id` or `since_id:count` (required); Date ISO date with prev/next day and a date picker. Invalid input adds an "invalid input" batch and makes no request.
- Top bar: the FRAPPER title with a small chevron opens the menu (Reset all canvases, Settings); canvas dots in the center; PL/EN toggle in the right corner (person's decision 2026-12-20).
- **4 fixed canvases** in a horizontal pager with dot indicators in the top bar. Switching canvas keeps the mode and the query, so a query can be carried to another canvas (person's decision 2026-12-19, unlike the web). Reset rebuilds all four.
- Results are **batches** prepended at the top, labelled `LANG · Mode · desc · N result(s)` / `not found` / `error <code>` / `network error`. Cards carry a per-canvas running sequence number. Only a query result or a shuffle scrolls the feed to the top; coming back from the editor or Settings keeps its place, also after creating a phrase (unless the feed was at the top).
- Canvas toolbar: clear (broom, on the left); collapse all, expand all, shuffle (adds a "Shuffled · N" batch), dedupe (by id + construction tag), badges sheet (unique tags, copy to clipboard), centered; on the right the counters `cards / unique tags` and the query panel arrow (person's decision 2026-12-20). Scrolling the cards hides the query panel; the arrow (brand color while hidden) brings it back, and so does a tap on a card's date or highlighted word.
- Phrase card: `#id`, message date (tap → Date mode for that date and language), collapse (button, tap on header, or double tap anywhere on the card), running number, edit, delete with confirmation. Target/translate lines highlight masked words; the translation starts after a small gap with a right arrow (person's decision 2026-12-20). No tag chip (removed to save space, person's decision 2026-12-19): a tap on a highlighted target word puts the card's construction tag in the query field (Tag mode, card's language) without running it.
- Create (FAB) and edit screen: edit texts, tap words to toggle mask bits; the mask resizes when the word count changes.
- Phrase stats (`/stats`: phrases and max ID per language) in the Settings connection result after Test connection or Save; no separate Stats menu item (person's decision 2026-12-20).
- YouGlish for EN target words [long-press a word → open `https://youglish.com/pronounce/<word>/english` in a Custom Tab].
- Respect the system "remove animations" setting. Compose already scales every animation by the system animator duration scale (`MotionDurationScale`); use Compose animation APIs only, no raw `ValueAnimator` or hand-timed `delay()` animations.

Out of scope: Stories / `text_en` (mode, cards, editors, file upload, HTML sanitizer), desktop hotkeys and the shortcuts popup, GitHub/Swagger links.

## UI design

All buttons and text fields share one corner radius, `ControlShape` (10dp) in `core/ui/CompactField.kt`; compact fields use `CompactField` instead of the 56dp `OutlinedTextField`.

Mockups and clickable prototype: https://claude.ai/artifact/WEjbWT3sj5PYoVnWvpvAyD (local notes in `docs/`, which is not in git). Follow them for layout, states and tokens; where they conflict with this file, this file wins.

## Domain rules (keep in parity with the web client)

- Words = `text.trim().split(Regex("\\s+"))`, empty text → no words. Mask char `i` belongs to word `i`. Same rule as web `rebuildString` and server `len(text.split())`.
- Highlight rendering: a word with mask `1` is styled as a highlight: amber background (like the web `<mark>`) on the target line, a muted gray marker on the translate line (person's decision 2026-12-19). Render with `AnnotatedString`, never HTML.
- Highlight drawing (visual only; mask and word split unchanged): leading/trailing characters that are not letters or digits stay outside the marker (`mówiąc,` → `mówiąc`); apostrophes and hyphens inside a word stay marked (`don't`, `e-mail`); adjacent highlighted words share one marker across the space, punctuation between them ends it; a punctuation-only word gets no marker. The editor's word picker shows whole words with punctuation.
- When text is edited, keep existing mask bits by index, pad new words with `0`, truncate removed ones (web `syncMaskArray`).
- Dedupe (Keep unique), as on the web: top to bottom, a card goes when its phrase (`lang` + `id`) or its normalized `target_tag` was already seen; batches left empty go too. The normalized tag is the clean tag below.
- Clean tag (`MaskUtils.cleanTag`, same as server `clean_tag` in `core/frapper_core/tags.py` and web `cleanPhraseTag`; keep in sync): lower case, punctuation stripped around each word, apostrophes stay. The server stores and searches clean tags; the app uses it for the editor's tag preview, the badges sheet, dedupe and the tag put in the query field. A typed query is sent as is (the server cleans it). `-` means no tag. Phrase texts and masks do not change.

## Security

- Never log the password or the `Authorization` header. If an OkHttp logging interceptor is added, it must be debug-only and redact `Authorization`.
- Password stored only encrypted (Keystore key); other settings in DataStore. Exclude settings from backup (`backup_rules.xml`, `data_extraction_rules.xml`).
- **HTTPS only.** Do not enable cleartext traffic or add a `network_security_config` that allows it, not even in debug.
- Normalize the base URL: trim, require `https://`, drop trailing `/`; reject `http://` in the settings form.

## Build and test

```bash
./gradlew assembleDebug        # build
./gradlew testDebugUnitTest    # JVM unit tests
./gradlew lint
```

- Gradle needs a JDK: from a shell use `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"`.
- Compose BOM is held at `2026.09.00`: newer BOMs need compileSdk 37.1, and only the `android-37.0` platform is installed.

- Unit-test all `domain` code (QueryParser, MaskUtils, CanvasReducer) and the base URL normalizer.
- Test the API layer with OkHttp `MockWebServer` (auth header, error body parsing, 401 handling).
- After a change, run the tests for what you touched; run the full suite before finishing a task.

## Conventions

- Kotlin official code style; no wildcard imports.
- UI strings in `res/values/strings.xml`, no hardcoded strings in composables.
- Previews for reusable composables, with fake state (no ViewModel in previews).
- Keep this file up to date when you change architecture, the API contract, or scope.

## Open decisions

- Whether to persist canvases across process death.
- Whether to add `translate-tag` search (exists in the API, unused by the web UI).
