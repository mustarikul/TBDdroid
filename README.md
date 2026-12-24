# TBDdroid

An unofficial, personal Android client for TorrentBD: the Exclusives showcase, a
Browse hub with the home-page Torrents feed plus Movies & TV discovery, watchlists,
the featured-torrents archive, scoped search, rich torrent details with comments and
torrent actions, the forums with replies and voting, a personal shelf with mailbox and
notifications, community requests, Seedbonus shop redemptions and H&R zaps, a reference hub
(Rules, FAQ, user classes, teams), a daily update check, and downloading **only** the
`.torrent` file. No swarm, no seeding, no content downloads.

Version 0.14.0 “Expressive” · application ID `com.torrentbd.app` · minSdk 26 · targetSdk 34.

0.12.0 “Participate” adds user-initiated write actions, each confirmed first when it costs
Seedbonus or cannot be undone: bookmark / thank / rep / gift Seedbonus / report / reseed
request and an optional site rating on torrent pages; a BBCode torrent comment composer with
preview and a 60 second client-side throttle; request voting, filling and creation (plus
discard / reset / delete for your own requests only); movie and TV rating plus watchlist
creation and “add to watchlist”; forum replies with a BBCode toolbar, quote prefill, preview,
follow & bookmark toggles, post upvotes, new topics, user tagging and post reports; a mailbox
with search, thread view, compose (with username validation), reply and delete; Seedbonus shop
redemptions using the site's exact form fields; and H&R zaps with Seedbonus or a coupon.
Every write is an explicit tap, is never retried automatically, disables its control while
sending, shows the site's own rejection message, and reports the result in a notice banner.
Endpoints that could not be verified stay read-only with a browser link: the FL-token form,
shop trades that need free-text input, forum per-topic display preferences and the shoutbox.
The version code moves to 17 (0.11.5 shipped as 16) so the update installs over 0.11.5.

0.14.0 "Expressive" is a Material 3 Expressive redesign of the whole interface, built with the
stable Compose APIs already on the 2024.06 BOM. The theme gains a complete tonal palette
(every surface container role, inverse surfaces, outline variant and scrim, with teal primary,
sage secondary and a warm coral tertiary accent), a larger shape scale plus pill, asymmetric
hero and nested-card shapes, heavier display/headline/title/action typography, and an AMOLED
mode that darkens every surface container even when dynamic colour is on. Motion is now driven
by shared tokens: bouncier expressive spatial springs for navigation, cards, tabs and page
entrances, and critically damped effects springs for colour and alpha. The shell has a floating
tonal bottom navigation bar with an animated selected icon-and-label pill, rounded tonal top
bar with circular back button, animated profile ring and badge, a contained detail pane in
tablet two-pane mode, and floating tonal notice banners with confirm/reject haptics. Home gets a
segmented Torrents/Movies/TV switch, haptic filter chips, rounded search fields, an animated
filter panel, tonal counters and icon empty states. Exclusives, Profile, Settings, Forums,
Torrent detail and media detail use new contained hero headers and tonal cards; the shared
torrent result card adds an accent bar, pill badges and a haptic download action. Haptics gain
a wider vocabulary (selection tick, segment toggle, detent, threshold, confirm, reject, long
press) that still obeys the system Touch feedback setting. Every new animation respects reduced
motion, headings and 48dp targets are preserved, and the new EXCLUSIVE badge string is translated
in both English and Bengali. Version code moves to 19 so 0.14.0 installs over 0.13.0.

0.13.0 "Polish" is a platform, reliability and accessibility pass. It adds an in-app
download manager that saves `.torrent` files to `Download/TBDdroid` (MediaStore on
Android 10+, public Downloads on 8/9) with sanitised file names, a completion notification
with Open with / Share actions, and a local "My downloads" list (open with, share, open
detail, remove from list). Deep links for `torrents-details.php?id=*`, forum topics,
movies/tv detail pages and the app's own `tbddroid://` links open the right in-app screen
after sign-in; shared plain text containing a TorrentBD link opens that link and any
other shared text prefills Search. Viewed torrent details, the first bookmarks page,
watchlists, FAQ, rules and reference articles are cached on-device and shown with an
"Offline copy" chip plus pull-to-refresh when the network is unavailable; Settings has
"Clear cache" with its size. A WorkManager job checks pending notifications about every
15 minutes (and once on app open) while signed in, posts on the "Messages and alerts"
channel with deep links into Notifications / Mailbox, respects `POST_NOTIFICATIONS`, can
be turned off in Settings and is cancelled on sign-out. App lock uses BiometricPrompt
(fingerprint, face or device screen lock) on cold start and after one minute away, and
never covers the login WebView. At 600dp and wider, Torrents, Search and Forums use a
two-pane list + detail layout (predictive back peek is replaced by a plain back pop and
a fade while a pane is open). Accessibility adds content descriptions, headings, 48dp
touch targets and Bengali (`values-bn`) translations for app labels and Settings, with a
System / English / বাংলা language selector. Static launcher shortcuts open Search,
Bookmarks, H&R, Mailbox and Seedbonus. Settings is regrouped into Appearance, Behaviour,
Privacy & security, Updates, About/source and Site, keeping existing saved preferences.
The optional Glance home-screen widget and Compose shared-element hero transition were
intentionally skipped because they are not stable on the current Compose/Glance stack
without extra dependencies; subtle fade/scale motion and the existing animated counters
are used instead. Version code moves to 18 so 0.13.0 installs over 0.12.0 (versionCode 17).

0.11.5 fixes: pull-to-refresh now advances in mechanical detents - the arrow snaps a
notch at a time with a crisp tick on every step, a firmer bump when the threshold arms and
a confirm bump when the refresh starts; the pull loader only appears for a refresh the pull
itself triggered, so opening a page that is already loading no longer shows a second spinner;
the scroll-to-top arrow has a stronger haptic and glides back up with one continuous eased
motion; going back reveals the real previous page that stayed composed underneath, so it
never flashes the top of the page before settling on the old position; the Exclusives deck
settles quickly so the next tap opens the card straight after a swipe, refreshes whenever
the tab is opened and keeps the newest additions first.

0.11.4 fixes: pull-to-refresh now only arms from a deliberate pull that begins at the
very top of the content — a drag that first scrolls the list, even one that reaches the
top, never triggers a refresh by accident, and the threshold takes a longer pull; the
pull gives haptic feedback when it arms and when the refresh starts; a circular
scroll-to-top arrow floats in when a long page has been scrolled well down and glides
back to the top without touching pull-to-refresh; going back returns to the previous
page completely static, with no slide-in, fade or swoop animation replayed on it.

0.11.3 fixes: going back now returns to the previous screen exactly as it was left — list
positions, carousel pages and scroll offsets are preserved and nothing is refetched, so a
page never reloads on the way back; pull-to-refresh is available on feeds, lists, Personal
shelves and overviews, keeping the current content in place while it refreshes; loading
states now use a Material 3 Expressive contained loading indicator (a soft morphing shape
inside a rounded container) instead of the rotating ring; the screenshot loading indicator
in torrent details is compact.

0.11.2 fixes: predictive back now slides the whole current page off to the right like a
card, revealing much more of the real previous page, and the committed gesture swaps to
that page without replaying a second transition; other members' profiles (uploader,
commenter, user search) parse from the main content column instead of the signed-in
user's sidebar card and show public profile details; all copy buttons are removed;
comments start at four rows with a “Show more comments” button; the screenshots card is a
full-width pager with per-image loading indicators and opens previews in-app; the
Torrents and Search headers slide away while scrolling down and return on scroll up while
the TorrentBD top bar stays fixed.

## Features

- Native Material 3 / Material You (dynamic colour) Compose UI with the TBDdroid logo as an
  adaptive launcher icon (monochrome layer on Android 13+)
- Material 3 Expressive-style motion: horizontal shared-axis screen transitions, spring page
  fling in the Exclusives carousel, animated indicators and counters, bouncy press feedback,
  a contained Material 3 Expressive loading-indicator shape, and Material 3 Expressive
  predictive back on Android 13+:
  while the back gesture is held, the real previous screen (with its header and tab bar) is
  revealed underneath while the whole current screen slides to the right like a card and
  rounds its corners; an early release springs it back, and a completed gesture finishes the
  card slide and swaps directly to the revealed page without a second transition.
  Motion respects the system animator scale and falls back to a plain fade or static
  indicator when it is off.
- Loading screens: tapping a torrent, forum section, forum topic or the profile opens that
  screen immediately with a centered loader while its page request is in flight; Search shows
  one while a query loads, and downloads show progress in place of the download icon. Notices
  float over the content instead of pushing it, and nothing animates vertically on open, so
  screens never jump down and up while loading.
- Rounded Material 3 shape roles and a matching teal light/dark fallback palette
- **Exclusives** tab: the home page's showcase as a swipeable card deck, with poster, size and
  seeder/leecher/completed counts, plus a shortcut to the **Featured Torrents** archive
  (`featured-torrents.php`: current queue and `?previous=1` history)
- **Browse hub** (middle tab, segmented Torrents | Movies | TV):
  - **Torrents**: the website's home-page feed with sort chips (All, Staff Picks, Top-rated,
    Trending Weekly / Monthly / Quarterly / Yearly), multi-select categories, Freeleech /
    Internal / Active toggles, a name filter, paging and the direct `.torrent` button
  - **Movies & TV (Discover)**: New Releases, Trending and Browse & Filter catalogues
    (`movies.php` / `tv.php` with `module=new|trending|filter`, `itt`, `iyf`, `iyt`, `ln`, `gn`,
    `ntw`, `sort=gbb`, `goat=1`) plus **Watchlists** (`watchlists.php?type=movie|series`):
    list your watchlists, create a Private or Public watchlist, and open any list on the site
  - **Title pages** (`movies.php?module=torrents&id=...` / `tv.php?module=torrents&id=...`):
    poster, title, genres, language, clickable IMDb / RT / Metacritic / TMDb / TBD rating chips,
    facts (Released / Premiered, Seasons, Network, ...), Director / Writer / Stars with
    filmography links, plot, **Play trailer** (opens YouTube), title torrents that open the
    torrent page, Similar Picks, and a **Rate & watchlist** card: slide a 10–100 site rating
    (steps of 10) and save it, or add the title to an existing watchlist or a new private one
- **Search** tab: scoped Khoj search via `ajsearch.php` — Torrents, Movies, TV Series, Forums,
  FAQ and Users — with active filter chips and clear-all, local recent-search history and
  paging:
  - Torrents: special filter (Today's Torrents, Last 3 days, Trending, Show All), categories,
    sort, Freeleech / Internal / Active, year from/to and minimum rating
  - Movies / TV Series: special filter, genre, year range and minimum rating
  - Forums: deep search (`forum_deep_search`) and forum section filter; results open the
    existing forum topic screen
  - FAQ results open in the browser, user results open that member's profile
- Tapping any torrent opens its own page, built from the detail page plus the description
  fragment the site injects with `ajloaddescr.php`:
  - hero with poster, title, clickable IMDb rating badge, the **Download .torrent** button and
    a **Play trailer** button when `#trailer-frame` is present (opens YouTube externally)
  - **Uploaded by**: uploader name (links to that member's profile), rank, reputation and
    release badges (Freeleech, Internal, Seedbox, ...) parsed from the Uploaded row
  - **Ratings**: IMDb, Rotten Tomatoes, Metacritic, TMDb and TBD users scores in chips; every
    external source opens its page when tapped (TBD's own score is a no-op)
  - **Story**: the record's plot summary
  - **About**: genre, language and record facts (Premiered / Released, Seasons, Status,
    Platform, Runtime, Director, Writer, Stars, ...)
  - **Description**: the uploader's prose, with decorative ASCII art, raw MediaInfo dumps
    and banners filtered out, plus a **Copy** button
  - grouped **Torrent details** / **Languages & subtitles** / **Media info** / **More details**
    cards; audio and subtitle languages come from the site's tooltips, badges such as
    Freeleech from the icons, and Stats from the tooltip row
  - collapsible **MediaInfo** cards for General, Video, Audio and Subtitle (codec, resolution,
    bit rates, channels, languages, ...), parsed from the description's `bbcc-mictr` widget,
    each with a **Copy** button
  - **Screenshots**: the uploader's gallery shown as a horizontal 16:9 strip; tapping opens a
    full-screen pager with pinch zoom and a **Save** button that writes the image to
    `Pictures/TBDdroid`
  - the file list with per-file sizes
  - **Participate** card: Bookmark / Unbookmark, Thank uploader, Add rep point (one-shot each),
    Gift Seedbonus (50 / 100 / 200 / 500 / 1000 SB, confirmation shows the cost), Report
    (reason picker, link required for Duplicate Upload, optional comment), Request reseed
    (300 SB cost, optional 500–2000 SB bounty refunded after 7 days if unfilled, quota shown)
    and an optional 10–100 TBD site rating when the torrent has a content id
  - **Comments** composer with a BBCode toolbar (bold, italic, underline, URL, quote, spoiler,
    center), optional tagging of quoted users, site preview (`ajgetpreview.php`), a 60 second
    client-side posting throttle, and an automatic comment-list refresh after posting
- **Forums** tab: latest topics, every forum section grouped like the website, and topic pages
  with the original post, replies and properly rendered quotes — the site's
  `div.quote-block` (author in `.title`, quoted text in `.body`) is shown as an indented card
  with the quoted author above the quoted text, and the reply below it; `<br>` line breaks in
  posts and quotes are preserved
  - **Participating**: Follow / Bookmark toggles for the topic, Upvote on posts the site allows
    (one-shot, count updates in place), Quote to prefill the reply box, Report post, and a
    reply composer with a BBCode toolbar (bold, italic, underline, URL, quote, spoiler, center),
    optional quoted-user tags, a notify-me checkbox and server-side preview
  - **New topic** from a forum section with title, body (same toolbar and preview) and a
    notify checkbox; per-topic display preferences remain on the website
- Profile screen with account details and **live Activity** counters plus the torrents behind
  them (`activities.php`)
- **You** section on the profile screen (0.11.0 “Personal”, extended with participation in
  0.12.0):
  - **Bookmarks** (`bookmarks.php`): bookmarked torrents with the direct `.torrent` button, plus
    bookmarked forum topics that open the existing topic screen
  - **Mailbox** (`mailbox.php`, `?inbox&search=`): inbox with search and unread markers, thread
    view, compose (recipient, subject, message with an optional username check through
    `validatePmReceiver`), reply inside a thread, and delete conversation with a confirmation
    that states the whole thread is removed
  - **Download history** (`download-history.php`, search + paging): torrent, uploader, size,
    completed date, seed time, active indicator and “Re-download .torrent”
  - **Recently viewed**: last 24 torrents / forum topics opened on this device, stored locally
  - **Activity** (`activities.php` + `istrackerup.php`): all-time stat cards (Total Upload,
    Total Download, Avg Ratio, Total Seedtime, Avg Seedtime, Avg Upload), tracker status badge
    (online / not active as peer) and the Currently Seeding / Currently Leeching lists
  - **Notifications centre** (`notifications.php`, `?search=`): title, time, kind and link
    (topics open in-app; other links open in the browser), search, “Mark all read” through the
    site's `ajscripts.php` task, and an unread count badge on the profile bubble
  - **Requests** (`requests.php`): sort chips Reward / Votes / Added / Fulfilled, name search,
    category filter, “My Requests” (`user_id=<own id>`), paging, and a detail screen
    (`?module=show&id=…`) with Vote +1, Fill request (URL dialog), and Discard / Reset / Delete
    with a reason dialog only when you are the requester; **New request** creates one from
    title, category, details, bounty (0–50 GB) and optional expiry, then switches the list to
    My Requests so the new request is visible
  - **Reseed requests** (`reseed-requests.php`, paging): torrent (opens the torrent page),
    requester, valid till and reward
  - **Seedbonus** (`seedbonus.php`, `seedbonus-history.php`, `seedbonus-breakdown.php`):
    current balance, “How it works”, shop cards with a **Redeem** button for plain redeem forms
    (confirmation shows cost, description and any site confirmation text; the balance and
    history refresh after redeeming), trades history and per-torrent seeding rates; items the
    app cannot post safely stay read-only with “Open shop in browser”
  - **Hit & run** (`hnr.php`): Seed To Go intro and H&R torrents with seed-time / data columns,
    each opening the torrent page, plus **Zap for N SB** (confirmation shows the exact cost)
    and **Zap with coupon** (consumes one Seed To Go FL token); after a zap the H&R list is
    re-fetched to confirm the item is gone
  - **Reference hub**: Rules (`rules.php`) and searchable FAQ (`faq.php`) cached locally for
    offline reading with detail pages, user classes (`user-classes.php`) with the user's own
    rank highlighted and a shortcut to the Seedbonus shop, and teams (`teams.php`)
- **Torrent comments** on the torrent page (`comments.php?type=torrent&id=…&page=N`):
  author, rank, time and body, “Load more comments” paging and “Open in browser”; posting is
  done in-app with the BBCode composer described above (one comment per 60 seconds)
- **Update checker**: on launch (throttled once a day) compares the latest GitHub release of
  `mustarikul/TBDdroid` with the installed version and shows a dismissible notice with release
  notes and “Open release page”; Settings also has a manual “Check for updates” button
- **Settings** tab with light/dark/system appearance, an app-wide text-size slider, a
  **Data saver** toggle (skips posters/avatars in lists), **Clear local data** (recently
  viewed + cached reference pages), update check, and session, privacy and version information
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
| Search (all scopes) | `POST /ajsearch.php` |
| Movies / TV catalogues | `GET /movies.php`, `GET /tv.php` (`module=new` / `trending` / `filter`, `page=N`) |
| Movie / TV title page | `GET /movies.php?module=torrents&id=IMDB_ID`, `GET /tv.php?module=torrents&id=ID` |
| Watchlists | `GET /watchlists.php?type=movie` or `type=series`; `GET /watchlists.php?module=show&id=ID` |
| Featured torrents | `GET /featured-torrents.php`, `GET /featured-torrents.php?previous=1` |
| One torrent | `GET /torrents-details.php?id=TORRENT_ID` |
| Torrent description | `POST /ajloaddescr.php` with form field `i=TORRENT_ID` (the fragment the detail page injects into `#description`: MediaInfo, screenshots, notes) |
| Download | `GET /download.php?id=TORRENT_ID` |
| Account | `GET /account-details.php` |
| Activity | `GET /activities.php` |
| Forums index | `GET /forums.php` |
| Forum section | `GET /forums.php?action=viewforum&forumid=ID` |
| Forum topic | `GET /forums.php?action=viewtopic&topicid=ID` |
| Bookmarks | `GET /bookmarks.php` |
| Download history | `GET /download-history.php` (`torrent=`, `page=`) |
| Notifications | `GET /notifications.php` (`search=`) |
| Notification AJAX | `POST /ajscripts.php` (`task=getPendingNotifications`, `markNotificationsAsRead`, `snoozeNotification`) |
| Torrent comments | `GET /comments.php?type=torrent&id=TORRENT_ID&page=N` |
| Requests | `GET /requests.php` (`sort=bounty\|votes\|added\|filled`, `reqname=`, `reqcat=`, `user_id=`, `page=`) |
| Request detail | `GET /requests.php?module=show&id=ID` |
| Reseed requests | `GET /reseed-requests.php` (`page=`) |
| Seedbonus | `GET /seedbonus.php`, `GET /seedbonus-history.php`, `GET /seedbonus-breakdown.php` |
| Hit & run | `GET /hnr.php` |
| Tracker status | `GET /istrackerup.php?user_id=ID` |
| Rules / FAQ | `GET /rules.php`, `GET /faq.php` (plus linked detail pages) |
| User classes / teams | `GET /user-classes.php`, `GET /teams.php` |
| Update check | `GET https://api.github.com/repos/mustarikul/TBDdroid/releases/latest` |

**Home Torrents** — `POST /ajgettorrents.php`, form-encoded, `X-Requested-With: XMLHttpRequest`:

| field | value |
| --- | --- |
| `page` | 1-based page number |
| `origin` | `home` |
| `sf` | `All`, `Staff Picks`, `Top-rated`, `Trending Weekly`, `Trending Monthly`, `Trending Quarterly` or `Trending Yearly` |
| `categories[]` | `Movies`, `TV`, `Games`, `Music`, `Anime`, `E-books`, `Tutorials` |
| `query` | name filter (empty for no filter) |
| `fl` / `intRelease` / `active` | `true` or `false` (Freeleech / Internal / Active toggles) |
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
| `kuddus_searchtype` | `torrents`, `movies`, `series`, `forums`, `faq` or `users` |
| `kuddus_searchkey` | search term |
| `searchParams[sortBy]` | `time`, `seeders`, `leechers`, `completed`, `size_d`, `size_a`, `last_activity` |
| `searchParams[special_filters]` | torrents: `todays_torrent`, `last_3_days`, `trending`, `all_torrent`; movies: `new_movies`, `blockbuster_movies`, `trending_movies`; series: `new_series`, `trending_series` |
| `searchParams[secondary_filters_extended]` | empty |
| `searchParams[torrentcats][]` | category name or numeric subcategory id (torrents) |
| `searchParams[tertiary_filters][]` | torrents: `freeleech`, `internal`, `active`; forums: `forum_deep_search` |
| `searchParams[yearFrom]` / `searchParams[yearTo]` | 4-digit years (torrents, movies, series) |
| `searchParams[minRating]` | minimum rating 5.5–9 (torrents, movies, series) |
| `searchParams[genre]` | movie genre or forum section id (from `#kuddus-wrapper`) |

Each scope answers with its own fragment: torrents use `table.kuddus-torrents-table`
(`a.ttorr-title`, `div[title='File Size']`, `.uploaded-by`), movies / series use
`table.media-table` rows with `a.mtitle`, forums use `.forum-table` topic links
(`forums.php?action=viewtopic&topicid=...`), FAQ uses `table.kuddus-faq-table`, users use
`table.forum-table` profile links; paging uses `.aj-paginator[data-paginate-to]` and the
counter is `.kuddus-results-counter`.

**Movies / TV** — `GET movies.php` or `GET tv.php`: `module=new` (New Releases), `module=trending`
(Trending), `module=filter` (Filtered Results). Filter fields: `itt` (title), `iyf` / `iyt`
(year from / to), `ln` (movie language), `gn` (genre), `ntw` (TV network), `dr` (director),
`pr` (actor), `sort=gbb` (top rated), `goat=1` (all-time hits). Cards are
`a[href*='module=torrents'] > .clrr > img.pposter + .chlts`. Title pages use
`movies.php?module=torrents&id=<imdbId>` / `tv.php?module=torrents&id=<id>` with `.tposter`,
`.timdb`, `.inl-rating`, `.imdb-data` rows, `#trailer-frame`, `table.movie-torrents-table` /
`table.tv-table`, and a Similar Picks block.

**Watchlists & featured** — `watchlists.php?type=movie|series` lists the signed-in account's
watchlists (`li.wl-item > a[href*="module=show&id="]`); each list page renders `table.watchlist-table`
rows. The app can create a list (`module=addNewWatchlist`) and add a title to an existing or new
list; renaming / deleting lists stays on the website via “Manage on site”.
`featured-torrents.php` lists the current queue and `featured-torrents.php?previous=1` the
previously featured rows of `table.simple-data-table` (Torrent, Added by, Added on).

**Activity** — `activities.php` renders `#seeding` / `#leeching` sections titled
`Currently Seeding (n)` / `Currently Leeching (n)`, each followed by a
`simple-data-table` of the torrents, seedtime, downloaded, uploaded and ratio. The account page
only carries `↑ … ↓ …` placeholders, so the app combines both pages.

**Forums** — `forums.php` is a stack of cards: `Latest Forum Topics`, then `Forum: <group>`
sections. Topic pages use `.post-container`, `.posted-by`, `.posted-on` and `.post-body`
(an inner `.post-body` holds the written reply). Quotes inside a reply are
`div.quote-block` → `.title` (`<b>author</b> wrote:`) and `a > .body` with the quoted text;
the parser also accepts `blockquote` / `.quote` as a fallback. The topic page also exposes
`#ftta-container` (`i#ft-follow` / `i#ft-bookmark`, `.green-text` when active), the reply form
`#forum-reply-form`, quote buttons `i.quote[data-quote-pid]`, and the new-topic modal
`#create-forum-topic` (visible in a section page).

## Write actions (0.12.0)

All writes are form-encoded POSTs through the signed-in OkHttp session with the site's
`Origin` / `Referer` / `X-Requested-With` headers. Nothing is retried automatically, each
control is disabled while its request is in flight, and the site's flash / JSON / error page
message is surfaced in the notice banner.

| action | request |
| --- | --- |
| Torrent bookmark on | `POST /bookmarks.php` `task=bookmarkTorrent`, `id` |
| Torrent bookmark off | `POST /ajscripts.php` `{task:"bookmarkTorrent", id}` → JSON |
| Thank uploader | `POST /ajthank.php` `{i: torrentId}` → JSON |
| Add rep point | `POST /ajaddrep.php` `{i: torrentId}` → JSON |
| Gift Seedbonus | `POST /ajgiftsb.php` `{t: torrentId, a: 50\|100\|200\|500\|1000}` |
| Report torrent | `POST /report.php?success=1` `report_type=torrent`, `rcid`, `report_reason`, `dupe_link`, `report_comment` |
| Reseed request | `POST /ajscripts.php` `{task:"sendReseedRequest", torrent_id, reseed_bounty}` |
| Site rating (torrent, movie, TV) | `POST /ajscripts.php` `{task:"setMediaRating", ic_id, site_user_rating}` (10–100) |
| Post torrent comment | `POST /comments-process.php` `action=create_comment`, `type=torrent`, `id`, `comment_text`, `isAjax=1` (+ `tag_quoted_users=yes`, `tagged_users`) |
| BBCode preview | `POST /ajgetpreview.php` `{task:"getPreview", text}` |
| Request vote | `POST /requests.php` `module=voteForRequest`, `request_id` |
| Request fill | `POST /requests.php` `module=fillRequest`, `request_id`, `request_fill_url` |
| Request create | `POST /requests.php` `module=addRequest`, `request_name`, `request_category`, `request_details`, `request_bounty` (0–50 GB), `request_expiry` |
| Request delete / discard / reset | `POST /requests.php` `module=deleteRequest\|discardRequest\|resetRequest`, `request_id`, `delete_reason\|discard_reason\|reset_reason` — shown only when the requester is the signed-in user |
| Watchlist create | `POST /watchlists.php` `module=addNewWatchlist`, `new_wl_name`, `wl_type=movie\|series`, `wl_privacy=private\|public` |
| Add title to watchlist | `POST /movie-tv-process.php` `module=addToWatchlist`, `i_c_id`, `wl_id` or `new_wl_name`, `isAjax=1` → JSON |
| Forum follow / bookmark | `POST /ajscripts.php` `{task:"followForumTopic"\|"bookmarkForumTopic", id: topicId}` → JSON |
| Forum post upvote | `POST /ajforums.php` `{task:"rating", postid, rating:1}` → JSON |
| Forum reply | `POST /forums-process.php` `submit=reply`, `topicid`, `reply_text` (+ optional tagged users / notification fields) |
| Forum new topic | `POST /forums-process.php` `submit=newtopic`, `newtopicname`, `forumid`, `newtopicbody` (+ optional `is_notification_on=yes`) |
| Forum tag users | `POST /forums-process.php` `tagpostid`, `tagstext`, `submit=tagpeople` |
| Forum report post | `POST /report.php` with the post's forum/topic/post ids and a required reason |
| Mail compose | `POST /mailbox-process.php` `id=""`, `msg_task=compose`, `sendto`, `subject`, `msg` |
| Mail reply | `POST /mailbox-process.php` `msg_task=reply`, `replyToThread`, `reply_text` |
| Mail delete thread | `POST /ajscripts.php` `{task:"deleteMessageThread", "threads[]": threadId}` → JSON |
| PM receiver check | `POST /ajscripts.php` `{task:"validatePmReceiver", receiver}` → JSON |
| Seedbonus redeem | `POST /seedbonus.php` with the card's exact hidden fields (`module=trade`, `trade_id`, `seedbonus_amount`, plus confirm-ext fields) and the submit button's `name=trade_id` |
| H&R zap | `POST /hnr-zap.php` `torrentid`, `submit=seedbonus\|coupon` |

**Costs and consequences**

- **Gift Seedbonus**: 50 / 100 / 200 / 500 / 1000 SB transferred from your balance to the
  uploader; irreversible.
- **Reseed request**: 300 SB deducted immediately, plus an optional bounty of 500–2000 SB.
  The bounty is credited back after 7 days if nobody reseeds. The site's daily quota is shown
  in the dialog.
- **Seedbonus shop**: the confirmation dialog states the item's cost, description and any
  site-supplied confirmation text; the balance is refreshed after redeeming. Trades that need
  free-text input, the FL-token form and any non-redeemable row stay read-only with an
  “Open shop in browser” button.
- **H&R zap**: the dialog states the exact Seedbonus cost (or that one Seed To Go coupon is
  consumed) and notes that the next zap costs 50% more after a Seedbonus zap; success is
  verified by re-fetching `hnr.php` and checking the torrent is no longer listed.
- **Requests**: delete / discard / reset require a reason and are gated to your own requests,
  because the site's HTML carries those forms on every request page.
- **Reports**: torrent reports require a reason and a duplicate link for “Duplicate Upload”;
  forum post reports require a reason.
- **One-shot locks**: thanks, rep, reseed requests and request votes are locked after one
  successful send on the same screen. Shoutbox is not included.
- **Left on the website**: FL-token activation, shop items with input fields, renaming or
  deleting watchlists, forum per-topic display preferences.

**Torrent detail markup** — `table.torrent-info tr` holds `Size`, `Category`, `Audio`,
`Subtitle` (language names in `img[data-tippy-content]`), `Uploaded`, `Last Active`,
`Swarm Speed` / `Connectable` (filled by scripts, skipped while placeholders), and `Stats`
(`div.stats[data-tooltip]`: Views, Seedbonus Gifted). Files are `table.striped tr`. The
rating and facts block is `div.timdb`: `.inl-rating[data-tippy-content]` with `.rating-val`
for IMDb / Rotten Tomatoes / Metacritic / TMDb / TBD users (their anchors supply the rating
links; `#trailer-frame[src]` supplies the trailer), the Uploaded row carries the uploader
link, `.tbdrank`, `#repu-counter` and badge icons, and `.imdb-data` rows
(`.imdb-data-label` + value) for Premiered / Released, Seasons, Show Status, Platform,
Runtime, Director, Writer, Stars, Plot. The description fragment carries MediaInfo as
`div.bbcc-mictr > h6.sh6 + div.dvv` and screenshots as `img.img-responsive` inside a
`<center>` gallery after a decorative "screenshots" heading.

**0.11.0 parsers caveat:** the pages added in 0.11.0 could not be inspected live while
building this release because TorrentBD's Cloudflare check blocked scripted access. Their
parsers use the site's known table/card conventions with tolerant fallbacks and show an empty
state when a page does not match; please report any page that renders blank.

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
