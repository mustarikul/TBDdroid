# TBD Explorer

An unofficial, personal Android client for the browsing side of TorrentBD: newest torrents,
search, filters, paging, and downloading **only** the `.torrent` file. No swarm, no seeding,
no content downloads.

Everything below was verified against the live site on 2026-12-15 through an authenticated
browser session, not guessed from an old fixture.

## How it works

- Native Material 3 UI (Compose), with cover art, ratings and full detail pages
- **Movies** tab: the site's own catalogue (`movies.php` / `tv.php`) as a poster wall —
  Recent / Trending / All, paged — with year, genres, language and IMDb rating
- Tapping a poster opens the title's page: cover, plot, director/writer/stars, IMDb link,
  and every torrent listed for it (size, seeders, leechers, completed, FL/INTERNAL, audio)
- Tapping a torrent opens its own page: info table, the files inside, and the download button
- **Search** tab: `ajsearch.php` with category, sort and freeleech/internal/active filters
- Downloads are `download.php?id=N`, the filename comes from `Content-Disposition`
- **Files** tab shares a `.torrent` to any installed torrent client, or deletes it
- Posters load through the same signed-in session (they sit behind the login), via Coil with
  the shared cookie jar

## Sign-in: WebView is the only option

The login form at `account-login.php` is protected by **reCAPTCHA v3**:

```js
grecaptcha.execute(recaptchaToken, {action: 'auth_login'})
  .then(token => $('#recaptcha_token').val(token))
```

The token is minted by Google's JavaScript at submit time and validated server-side. No native
HTTP client can produce one, and the site also sits behind Cloudflare's browser check. So the
app opens the site's own login page in a WebView, the user signs in there (password, 2FA
`otp` / email `av_otp`, captcha), and the app simply watches for the session cookie.

Cookies the app then reuses: `ts_argon`, `cf_clearance`, `tc_uas`, `user`, `x_auth`, `ufp`.
They live in `android.webkit.CookieManager`, which is also OkHttp's cookie jar, so nothing is
copied around by hand. OkHttp's user agent is `WebSettings.getDefaultUserAgent()`, matching the
WebView — required because `cf_clearance` and `tc_uas` are bound to the user agent.

## Endpoints and parameters (verified)

**Catalogue** — plain pages, no API:

| page | URL |
| --- | --- |
| Movies, recent | `GET /movies.php` (then `?page=N`) |
| Movies, trending | `GET /movies.php?module=trending` |
| Movies, all | `GET /movies.php?module=top&page=N` |
| TV, same three | replace `movies.php` with `tv.php` |
| One title | `GET /movies.php?module=torrents&id=MEDIA_ID` (or `tv.php`) |
| One torrent | `GET /torrents-details.php?id=TORRENT_ID` |

Markup, as parsed by `Tbd.kt`:

```
a[href*='module=torrents'] img.pposter          poster (2:3)
  .chlts .imtt (title) .imtt.mb-5 (year) .mb-5 (genres) .mb-10 (language)
  .inl-rating[title='IMDb Rating'] .rating-val  rating
  .hplot[title] (plot)  .hplot (Stars: …)

# title page
.tposter img.pposter         big cover
.timdb h5 (title + year) h6 (genres) h6 (language)
table.movie-torrents-table tbody tr    (movies)
table.tv-table tbody tr                (TV, grouped by season/episode)
  each row ends with: size, seeders, leechers, completed — so cells are found by content

# torrent page
table.torrent-info tr  table.striped tr (files)
```

**Search** — `POST /ajsearch.php`, form-encoded, `X-Requested-With: XMLHttpRequest`:

| field | value |
| --- | --- |
| `page` | 1-based page number |
| `kuddus_searchtype` | `torrents` |
| `kuddus_searchkey` | search term, empty for the full list |
| `searchParams[sortBy]` | `time`, `seeders`, `leechers`, `completed`, `size_d`, `size_a`, `last_activity` |
| `searchParams[special_filters]` | **`all_torrent` — required; without it the endpoint returns 200 with an empty body** |
| `searchParams[secondary_filters_extended]` | empty |
| `searchParams[torrentcats][]` | `Movies`, `TV`, `Games`, `Music`, `Anime`, `E-books`, `Tutorials`, or numeric subcategory ids |
| `searchParams[tertiary_filters][]` | `freeleech`, `internal`, `active` |

The response is an HTML fragment (no JSON API exists — `/api/` is an nginx 404). Markup, as
parsed by `Tbd.kt`:

```
table.kuddus-torrents-table tr
  td > img.cat-pic-img[title="Movies: WEB-DL"]
  td > a.ttorr-title[href="torrents-details.php?id=.."]
     > div[title="File Size"]  div.uploaded-by  div[title="Seeders online"]  …
  td > a[href="download.php?id=.."]
.kuddus-results-counter            → total
.aj-paginator[data-paginate-to]    → paging
```

**Download** — `GET /download.php?id=N` returns `application/x-bittorrent` with
`Content-Disposition: attachment; filename="[TorrentBD]….torrent"`. May be gzipped.

**Important:** that file contains your personal passkey in its announce URL
(`d8:announce71:https://tracker.torrentbd.net/004088f2…`). Anyone who gets the file gets your
account. Keep it to yourself.

## Build

No local Android SDK is needed:

1. Push this folder to a GitHub repo (root must contain `app/`, `settings.gradle.kts`).
2. The workflow at `.github/workflows/android.yml` builds on every push.
3. **Actions → android → latest run → Artifacts → `tbd-explorer-debug`** → install the APK.

Use **Add file → Create new file** and type `.github/workflows/android.yml` — GitHub's web
uploader silently skips folders whose names start with a dot.

Locally: open in Android Studio and press Run (let it generate the Gradle wrapper; CI pins
Gradle 8.7 instead).

## Layout

```
app/src/main/java/app/tbd/explorer/
  Tbd.kt                    endpoints, verified sort/category values, all HTML parsers
  Session.kt                OkHttp + WebView cookie bridge, catalogue, search, download
  MainViewModel.kt          UI state and actions
  MainActivity.kt           Compose root, tabs, back stack
  ui/Common.kt              poster loader (Coil), badges, notice banner
  ui/MediaScreen.kt         poster wall for Movies / TV
  ui/MediaDetailScreen.kt   title page with ratings and its torrents
  ui/TorrentDetailScreen.kt torrent page with info table and file list
  ui/                   Theme, Login (WebView), Browse (search), Files, Settings
```

## Known unknowns left

1. **Session lifetime** — `_bind_ip` is checked by default, so a change of IP (Wi-Fi ↔ mobile
   data) invalidates the session. The app detects the failure and asks you to sign in again.
2. **Guest/expired clearance** — if Cloudflare's clearance lapses, the first request returns
   HTML instead of results; sign out and back in.
3. **Category sub-ids** — the numeric ids (10 = Games: PC, 47 = Movies: Blu-ray 1080p, …) are
   not exposed in the UI on purpose; top-level names cover browsing.

## Rules and legality

Private trackers often ban third-party clients and automation; the account is yours. Downloading
copyrighted material may be illegal where you live. This app adds no circumvention of the
tracker's access controls.
