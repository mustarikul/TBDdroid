# TBD Explorer

An unofficial, personal Android client for the browsing side of TorrentBD: search, filter,
paginate, and download **only** the `.torrent` file. No client-side swarm, no seeding, no
content downloads, no scraping of the tracker's internals beyond the two endpoints a browser
already uses.

## What it does

- Native Material 3 UI (Compose) — no site wrapper
- Sign in with ID + password, plus the email verification code step
- Search by keyword, category, sort (seeders / newest / leechers / size)
- Filters: freeleech, internal, active
- Paginated result list with size, seeds/leech/completed, uploader, age
- One-tap `.torrent` download into app storage
- "Files" tab: share a torrent to any installed torrent client, or delete it
- Session lives in cookies only; the password is never persisted

## What it does not do

- No password stored anywhere
- No access to your email; the verification code is typed in by you
- No magnet links, no tracker announces, no downloading of media
- No bypassing of Cloudflare, captcha, or any access control

## The one hard constraint: Cloudflare

`torrentbd.net` sits behind Cloudflare's browser check. A plain HTTP request gets
`403 "Just a moment..."`, so OkHttp cannot sign in until a real WebView has solved that
challenge. The app therefore shares Android's WebView cookie store with OkHttp:

1. Try the native form. It works if the app already holds a `cf_clearance` cookie.
2. If the site replies with a challenge page, the login screen offers
   **"Sign in through the site instead"** — a WebView opens the real login page once.
3. When the session cookie (`x_auth`) appears, the dialog closes and the native UI takes over
   using those cookies. Every later request reuses them.

Because the cookie jar is `android.webkit.CookieManager`, `cf_clearance` bound to the WebView's
IP and user-agent stays valid for OkHttp too. That is why the app sets OkHttp's user agent from
`WebSettings.getDefaultUserAgent()`.

## Endpoints used

| Purpose | Request |
| --- | --- |
| Sign in | `POST /ajtakelogin.php` with `username, password, auth_login, recaptcha_token, otp, login_phase, _remember, extra` → JSON `{success, mfa, message}` |
| Email code | same endpoint, `login_phase=2`, `otp=<code>` |
| Search | `POST /ajsearch.php` with `page, kuddus_searchtype=torrents, kuddus_searchkey, searchParams[sortBy], searchParams[torrentcats][], searchParams[tertiary_filters][]` → HTML table |
| Torrent file | `GET /download.php?id=<id>` (cookie-authenticated, may be gzip) |

Parser lives in `Tbd.kt` and reads the same markup the long-standing qBittorrent search plugin
parses: `table.kuddus-torrents-table`, `a.ttorr-title`, `div[title='File Size']`,
`div[title='Seeders online']`, `a[href^=download.php]`.

## Build it (no Android SDK needed locally)

1. Create an empty GitHub repo.
2. Upload everything in this folder (the GitHub web UI's "upload files" is enough — `git`
   is not installed on this machine).
3. The included workflow runs on every push: **Actions → android → latest run → Artifacts →
   `tbd-explorer-debug`**.
4. Unzip, copy the APK to the phone, install (allow "install unknown apps").
5. Sign in.

Locally with Android Studio: open the folder, let it generate the Gradle wrapper, press Run.
The wrapper JAR is intentionally not committed; CI uses a pinned Gradle 8.7 instead.

## Project layout

```
app/src/main/java/app/tbd/explorer/
  Tbd.kt            endpoints, models, HTML parser
  Session.kt        OkHttp + WebView cookie bridge, login, search, download
  MainViewModel.kt  all UI state and actions
  MainActivity.kt   Compose root + navigation
  ui/               Theme, Login (+ WebView fallback), Browse, Files, Settings
```

## Known unknowns (need one real account to confirm)

These are educated guesses, isolated so they are easy to fix:

1. **Phase 2 payload** — after `mfa:true`, the app re-posts the same form with `login_phase=2`
   and `otp=<code>`. If the site expects a temporary token instead, the OTP step will fail with
   a message from the site. Fix in `TbdSession.login`.
2. **Sort keys** — `seeders`, `added`, `leechers`, `size`. `seeders` is confirmed; the others
   may be named differently (`time`, `size`...). Fix in `Tbd.CATEGORIES`/`Tbd.SORTS`.
3. **Category values** — `Movies`, `TV`, ... and `65` for software. An unknown value returns
   an empty result rather than an error.
4. **An empty search key** — the browse screen starts with an empty query and `seeders` sort.
   If the site refuses empty keys, use the "Newest" chip or type a term.
5. **`getCookie()` and HttpOnly** — `x_auth` is HttpOnly. Android's WebView returns HttpOnly
   cookies from `CookieManager.getCookie()`, which is what makes this work. If a future WebView
   change breaks that, the fallback is to proxy the requests through the WebView itself.

Rule of thumb while testing: a `403` or an HTML body where JSON was expected means Cloudflare
expired the clearance — use **Sign out and clear cookies** in Settings, then sign in again.

## Rules and legality

Private trackers usually ban third-party clients or automation, and the account is yours to
lose. Downloading copyrighted material may be illegal where you live. This app is a personal
tool; nothing here circumvents the tracker's access controls.
