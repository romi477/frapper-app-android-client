# Changelog

All notable changes to this project are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [1.0.1] - 2026-12-24

### Fixed
- The card feed keeps its place after editing or creating a phrase and after Settings, instead of jumping to the
  top. A new phrase still goes on top of the canvas, and is shown at once when the feed is at the top.
- Tags follow the server's new rule: lower case, no punctuation around any word (`Now then,` becomes `now then`).
  It applies to the tag preview in the editor, the tags sheet, Keep unique and the tag put in the query field.
  Phrase texts and highlights do not change.

## [1.0.0] - 2026-12-20

First release.

### Added
- Settings: HTTPS server URL, username and password; Test connection against `/api/phrase/stats` shows the
  phrase count and max ID per language; Save verifies the login before keeping it; "Discard changes?" prompt;
  sign out; debug mode switch; app version. The password is encrypted with an Android Keystore key and
  settings are excluded from backup.
- 401 handling: a pinned banner with Open settings; queries stay paused until Settings verifies the login.
- Top bar: tap FRAPPER to open the menu (Reset, Settings), canvas dots in the center, a wide PL/EN toggle
  in the right corner with a per-language accent color (light and dark theme).
- Query modes Count, Tag, Date, Tail, Slice (plus ID in debug mode) with the web client's input rules;
  the app starts in Count. Date mode: previous/next day, date picker, the Show button gives the day's count.
- Four canvases in a horizontal pager with dots in the top bar; switching canvas keeps the mode and the query.
  Results come as batches on top (`LANG · Mode · desc · N results`, not found, invalid input, error,
  network error with Retry). Reset rebuilds all canvases.
- Scrolling the cards hides the query panel; the brand-color arrow in the canvas toolbar, a tap on a card's
  date or a tap on a highlighted word brings it back.
- Canvas toolbar: clear (broom), collapse all, expand all, shuffle, keep unique, tags sheet (copy all),
  counter `cards / unique tags`.
- Phrase card: id, message date (tap opens Date mode for that day), collapse, highlighted target and a
  muted highlight on the translation after a small gap and a right arrow, running number, edit and delete;
  a double tap anywhere collapses or expands the card. A tap on a highlighted target word puts
  the construction tag in the query field; a long-press on an EN word opens YouGlish. The touched card keeps
  a thin brand-color outline.
- Create and edit phrases: tap words to toggle the highlight (the mask follows text changes), server errors
  under the field; a new phrase goes on top of the canvas, edits and deletes reach every copy of the card.
- One 10dp corner radius for all buttons and fields; compact 32dp controls.
- Launcher icon from the web favicon.
- Unit tests for the domain rules, base URL normalization, the API layer (MockWebServer) and the view models.
