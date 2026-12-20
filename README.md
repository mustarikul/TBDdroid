# TBDdroid

An unofficial, personal Android client for browsing TorrentBD: the Exclusives showcase, the
home-page Torrents feed, search, torrent details, your live Activity, the forums, and
downloading **only** the `.torrent` file. No swarm, no seeding, no content downloads.

Version 0.8.0 · application ID `com.torrentbd.app` · minSdk 26 · targetSdk 34.

## Features

- Native Material 3 / Material You (dynamic colour) Compose UI with the TBDdroid logo as an
  adaptive launcher icon (monochrome layer on Android 13+)
- Material 3 Expressive-style motion: horizontal shared-axis screen transitions, spring page
  fling in the Exclusives carousel, animated indicators and counters, bouncy press feedback,
  a colourful rounded-arc loader, and a predictive-back scale-and-round return gesture on
  Android 13+. Motion respects the system animator scale and falls back to a plain fade or
  static indicator when it is off.
- Loading screens: tapping a torrent, forum section, forum topic or the profile opens that
  screen immediately with a centered loader while its page request is in flight; Search shows
  one while a query loads, and downloads show progress in place of the download icon. Notices
  float over the content instead of pushing it, and nothing animates vertically on open, so
  screens never jump down and up while loading.
- Rounded Material 3 shape roles and a matching teal light/dark fallback palette
- **Exclusives** tab: the home page's showcase as a swipeable card deck, with poster, size and
  seeder/leecher/completed counts
- **Torrents** tab: the same feed as the website's home-page Torrents block — All / Staff Picks /
  Trending, category filters, and paging; search lives in its own tab
- **Search** tab: `ajsearch.php` with category, sort and freeleech/internal/active filters
- Tapping any torrent opens its own page: IMDb rating with a link to IMDb, grouped sections
  for torrent and media details, the description, screenshots, the file list and the
  download button
- **Forums** tab: latest topics, every forum section grouped like the website, and topic pages
  with the original post, replies and visibly separated quoted text
- Profile screen with account details and **live Activity** counters plus the torrents behind
  them (`activities.php`)
- **Settings** tab with light/dark/system appearance and an app-wide text-size slider,
  alongside session, privacy and version information
- The header logo is centred against the screen, not the remaining row, so back and profile
  actions never move it; the header surface draws behind the transparent status bar
- Downloads are saved to the phone's **public Downloads folder** (MediaStore on Android 10+,
  public Download directory on Android 8/9) so any torrent client can open them
- Posters load through the signed-in session via Coil and the shared cookie jar

## Sign-in: WebView is the only option

The login form at `account-login.php` is protected by **reCAPTCHA v3**:

```js
grecaptcha.execute(recaptchaToken, {action: 'auth_login'})
  .then(token => $('#recaptcha_token').val(token))
```

The token is minted by Google's JavaScript at submit time and validated server-side. No native
HTTP client can produce one, and the site also sits behind Cloudflare's browser check. So the
app opens the site's own login page in a WebView, the user signs in there (password, 2FA
`otp` / email `av_otp`, captcha), and the app only leaves the login screen after the server
confirms a finished session by fetching `account-details.php`.

Cookies the app then reuses: `ts_argon`, `cf_clearance`, `tc_uas`, `user`, `x_auth`, `ufp`.
They live in `android.webkit.CookieManager`, which is also OkHttp's cookie jar. OkHttp's user
agent is `WebSettings.getDefaultUserAgent()`, matching the WebView — required because
`cf_clearance` and `tc_uas` are bound to the user agent.

## Endpoints and parameters

**Pages** — plain GETs:

| page | URL |
| --- | --- |
| Home (Exclusives) | `GET /index.php` |
| Home Torrents feed | `POST /ajgettorrents.php` |
| Search | `POST /ajsearch.php` |
| One torrent | `GET /torrents-details.php?id=TORRENT_ID` |
| Download | `GET /download.php?id=TORRENT_ID` |
| Account | `GET /account-details.php` |
| Activity | `GET /activities.php` |
| Forums index | `GET /forums.php` |
| Forum section | `GET /forums.php?action=viewforum&forumid=ID` |
| Forum topic | `GET /forums.php?action=viewtopic&topicid=ID` |

**Home Torrents** — `POST /ajgettorrents.php`, form-encoded, `X-Requested-With: XMLHttpRequest`:

| field | value |
| --- | --- |
| `page` | 1-based page number |
| `origin` | `home` |
| `sf` | `All`, `Staff Picks` or `Trending Weekly` |
| `categories[]` | `Movies`, `TV`, `Games`, `Music`, `Anime`, `E-books`, `Tutorials` |
| `fl` / `intRelease` / `active` | `false` |
| `initialList` | `1` on the first page, then `0` |
| `mto` | `false` |

The response is an HTML fragment inserted into `#torrents-main`; rows link to
`torrents-details.php`, carry `div[title='File Size']`, `div[title='Seeders online']`,
`div[title='Leechers']`, `div[title='Total completed']`, and paging is exposed through
`.aj-paginator[data-paginate-to]` / `page=` links.

**Search** — `POST /ajsearch.php`:

| field | value |
| --- | --- |
| `page` | 1-based page number |
| `kuddus_searchtype` | `torrents` |
| `kuddus_searchkey` | search term |
| `searchParams[sortBy]` | `time`, `seeders`, `leechers`, `completed`, `size_d`, `size_a`, `last_activity` |
| `searchParams[special_filters]` | **`all_torrent` — required; without it the endpoint returns 200 with an empty body** |
| `searchParams[secondary_filters_extended]` | empty |
| `searchParams[torrentcats][]` | category name or numeric subcategory id |
| `searchParams[tertiary_filters][]` | `freeleech`, `internal`, `active` |

The response is HTML: `table.kuddus-torrents-table tr` with `a.ttorr-title`,
`div[title='File Size']`, `.uploaded-by`, swarm counters, and `.aj-paginator` for paging.

**Activity** — `activities.php` renders `#seeding` / `#leeching` sections titled
`Currently Seeding (n)` / `Currently Leeching (n)`, each followed by a
`simple-data-table` of the torrents, seedtime, downloaded, uploaded and ratio. The account page
only carries `↑ … ↓ …` placeholders, so the app combines both pages.

**Forums** — `forums.php` is a stack of cards: `Latest Forum Topics`, then `Forum: <group>`
sections. Topic pages use `.post-container`, `.posted-by`, `.posted-on` and `.post-body`.

**Important:** every downloaded `.torrent` contains your personal passkey in its announce URL
(`d8:announce71:https://tracker.torrentbd.net/…`). Anyone who gets the file gets your account.
Keep it to yourself.

## Build

Requirements: JDK 17+ and Android SDK 34.

```bash
export JAVA_HOME=/path/to/jdk
export PATH="$JAVA_HOME/bin:$PATH"
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

A GitHub Actions workflow (`.github/workflows/android.yml`) builds a signed, versioned APK on
every push to `main` or `master`, then uploads it to the matching GitHub release. It uses the
`TBBDROID_SIGNING_KEYSTORE_BASE64` Actions secret to keep update signatures consistent. On the
machine holding the matching debug keystore, run `scripts/configure-github-signing.sh` to set
that secret without printing its contents. The run also keeps a temporary APK artifact.
