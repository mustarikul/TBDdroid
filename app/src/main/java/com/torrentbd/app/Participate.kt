package com.torrentbd.app

import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.TextNode
import java.net.URLEncoder

// ---------------------------------------------------------------- 0.12.0 models

/** Result of a single user-initiated write action. */
data class ActionOutcome(
    val success: Boolean,
    val message: String = "",
)

/** Extra participation state parsed from a torrent detail page. */
data class TorrentActionInfo(
    val bookmarked: Boolean = false,
    val icId: String = "",
    val canThank: Boolean = true,
    val canRep: Boolean = true,
    val canGift: Boolean = true,
    val canReseed: Boolean = true,
    val reseedQuota: String = "",
)

/** Extra participation state parsed from a movie / TV detail page. */
data class MediaParticipation(
    val icId: String = "",
    val myRating: Int? = null,
    val watchlists: List<Pair<String, String>> = emptyList(),
)

/** Extra state parsed from a forum topic page. */
data class ForumExtra(
    val canReply: Boolean = true,
    val followed: Boolean = false,
    val bookmarked: Boolean = false,
    val votablePostIds: Set<String> = emptySet(),
)

data class PostVoteResult(
    val outcome: ActionOutcome,
    val likes: String = "",
)

data class PmCheck(
    val username: String,
    val ok: Boolean,
    val message: String,
)

data class MailMessage(
    val from: String,
    val mine: Boolean,
    val time: String,
    val body: String,
)

data class MailThread(
    val id: String,
    val sender: String,
    val subject: String,
    val date: String,
    val unread: Boolean = false,
    val messages: List<MailMessage> = emptyList(),
)

data class RequestFormOptions(
    val categories: List<Pair<String, String>> = emptyList(),
    val expiry: List<Pair<String, String>> = emptyList(),
)

// ---------------------------------------------------------------- parsers

object ParticipateParser {

    private fun clean(value: String?): String =
        value.orEmpty().replace(Regex("\\s+"), " ").trim()

    private fun stripTags(value: String): String =
        clean(Jsoup.parse(value).text())

    private fun looksLikeFailure(text: String): Boolean {
        val lower = text.lowercase()
        return listOf(
            "error", "invalid", "cannot", "can't", "can not", "not allowed", "denied",
            "failed", "failure", "sorry", "no permission", "not enough", "insufficient",
            "must ", "required", "already", "limit reached", "quota", "not eligible",
            "min requirements", "disabled", "unknown", "not found", "try again",
        ).any { lower.contains(it) }
    }

    /**
     * Text of the site's flash banner or inline success/error panel, when the response
     * carries one. The site renders rejected forms as a "Error - TorrentBD" page with
     * a div.error.center inside #middle-block, so those are recognised too.
     */
    fun parseFlash(html: String): Pair<String, Boolean> {
        val doc = Jsoup.parse(html)
        val banner = clean(
            doc.selectFirst("#flash-message-text")?.text()
                ?: doc.selectFirst(".flash-message-text")?.text(),
        )
        if (banner.isNotEmpty()) {
            val container = doc.selectFirst("#flash-message-container")
            val isError = container?.hasClass("error") == true || looksLikeFailure(banner)
            return banner to isError
        }
        val errorText = clean(
            doc.selectFirst(
                "#middle-block .error, #middle-block .alert, #middle-block .alert-danger, " +
                    ".error.center, .alert-danger",
            )?.text(),
        )
        if (errorText.isNotEmpty()) return errorText to true
        val successText = clean(
            doc.selectFirst(
                "#middle-block .success, #middle-block .alert-success, .success.center",
            )?.text(),
        )
        if (successText.isNotEmpty()) return successText to false
        if (doc.title().trim().startsWith("Error", ignoreCase = true)) {
            return clean(doc.selectFirst("#middle-block")?.text()).ifBlank { "The site rejected that request." } to true
        }
        return "" to false
    }

    fun flashOutcome(html: String, fallback: String): ActionOutcome {
        val (text, isError) = parseFlash(html)
        if (text.isNotBlank()) return ActionOutcome(!isError, text)
        return ActionOutcome(true, fallback)
    }

    fun jsonOutcome(body: String, fallback: String): ActionOutcome {
        val trimmed = body.trim()
        if (trimmed.startsWith("{")) {
            val json = runCatching { JSONObject(trimmed) }.getOrNull()
            if (json != null) {
                val success = when {
                    json.has("success") -> {
                        val raw = json.opt("success")
                        raw == true || raw == 1 ||
                            raw?.toString()?.equals("true", true) == true ||
                            raw?.toString() == "1"
                    }
                    json.has("status") -> json.optString("status").trim() in listOf("1", "2", "true", "success")
                    else -> false
                }
                val message = listOf("message", "msg", "error", "data").firstNotNullOfOrNull { key ->
                    val raw = json.opt(key)
                    if (raw is String && raw.isNotBlank()) raw else null
                }?.let(::stripTags).orEmpty().ifBlank { fallback }
                return ActionOutcome(success, message)
            }
        }
        val lower = trimmed.lowercase()
        if (trimmed.startsWith("<")) {
            val (text, isError) = parseFlash(trimmed)
            if (text.isNotBlank()) return ActionOutcome(!isError, text)
            return ActionOutcome(lower.contains("success") && !lower.contains("error"), fallback)
        }
        val ok = (lower.contains("success") && !looksLikeFailure(lower)) || lower == "1" || lower == "true"
        return ActionOutcome(ok, stripTags(trimmed).ifBlank { fallback })
    }

    fun parseTorrentAction(html: String): TorrentActionInfo {
        val doc = Jsoup.parse(html)
        val bookmarkForm = doc.select("form").firstOrNull { form ->
            form.selectFirst("input[name=task][value=bookmarkTorrent]") != null
        }
        val bookmarked = bookmarkForm?.text()?.contains("Unbookmark", ignoreCase = true) == true
        val icId = doc.selectFirst("#site-rating-form input[name=ic_id]")?.attr("value").orEmpty()
            .ifBlank { doc.selectFirst("#atwl-form input[name=i_c_id]")?.attr("value").orEmpty() }
        val canThank = doc.getElementById("thanks-button") != null
        val canRep = doc.getElementById("add-rep-button") != null
        val canGift = doc.getElementById("gift-sb-button") != null ||
            doc.getElementById("sbgift-modal") != null
        val canReseed = doc.getElementById("reseed-request-form") != null ||
            doc.getElementById("submit-reseed-request-btn") != null
        val quota = Regex("daily request quota is:\\s*(\\d+)", RegexOption.IGNORE_CASE)
            .find(doc.text())?.groupValues?.getOrNull(1).orEmpty()
        return TorrentActionInfo(
            bookmarked = bookmarked,
            icId = icId.trim(),
            canThank = canThank,
            canRep = canRep,
            canGift = canGift,
            canReseed = canReseed,
            reseedQuota = quota,
        )
    }

    fun parseMediaParticipation(html: String): MediaParticipation {
        val doc = Jsoup.parse(html)
        val icId = doc.selectFirst("#site-rating-form input[name=ic_id]")?.attr("value").orEmpty()
            .ifBlank { doc.selectFirst("#atwl-form input[name=i_c_id]")?.attr("value").orEmpty() }
        val ratingRaw = doc.selectFirst("#site-rating-form input[name=site_user_rating]")
            ?.attr("value").orEmpty().trim()
        val myRating = ratingRaw.toIntOrNull()
        val lists = doc.select("#atwl-form select[name=wl_id] option").mapNotNull { option ->
            val value = option.attr("value").trim()
            if (value.isEmpty() || option.hasAttr("disabled")) null
            else value to clean(option.text())
        }
        return MediaParticipation(
            icId = icId.trim(),
            myRating = myRating,
            watchlists = lists,
        )
    }

    fun parseForumExtra(html: String): ForumExtra {
        val doc = Jsoup.parse(html)
        val canReply = doc.getElementById("forum-reply-form") != null
        val followed = doc.getElementById("ft-follow")?.hasClass("green-text") == true
        val bookmarked = doc.getElementById("ft-bookmark")?.hasClass("green-text") == true
        val votable = mutableSetOf<String>()
        doc.select(".post-container").forEach { container ->
            val id = container.parent()?.id().orEmpty().removePrefix("post")
            val hasLike = container.selectFirst(".likebtn")?.attr("onclick")?.contains("takeRating") == true
            if (id.isNotBlank() && hasLike) votable += id
        }
        return ForumExtra(
            canReply = canReply,
            followed = followed,
            bookmarked = bookmarked,
            votablePostIds = votable,
        )
    }

    fun parseRequestForm(html: String): RequestFormOptions {
        val doc = Jsoup.parse(html)
        val modal = doc.getElementById("create-request")
            ?.takeIf { it.selectFirst("select[name=request_category]") != null }
            ?: doc
        val categories = modal.select("select[name=request_category] option").mapNotNull { option ->
            val value = option.attr("value").trim()
            if (value.isEmpty() || option.hasAttr("disabled")) null
            else value to clean(option.text())
        }
        val expiry = modal.select("select[name=request_expiry] option").mapNotNull { option ->
            if (option.hasAttr("disabled")) return@mapNotNull null
            val label = clean(option.text())
            if (label.startsWith("Set an expiry", ignoreCase = true)) return@mapNotNull null
            option.attr("value").trim() to label
        }
        return RequestFormOptions(categories = categories, expiry = expiry)
    }

    fun parseHnrActions(html: String): Pair<Map<String, String>, Set<String>> {
        val doc = Jsoup.parse(html)
        val costs = mutableMapOf<String, String>()
        val coupons = mutableSetOf<String>()
        doc.select("form.hnr-seedbonus-zap-form").forEach { form ->
            val tid = form.selectFirst("input[name=torrentid]")?.attr("value").orEmpty().trim()
            val cost = form.selectFirst("#current-zap-cost")?.attr("value").orEmpty().trim()
                .ifBlank { form.selectFirst("input[id=current-zap-cost]")?.attr("value").orEmpty().trim() }
            if (tid.isNotBlank()) costs[tid] = cost
        }
        doc.select("form.hnr-coupon-zap-form").forEach { form ->
            val tid = form.selectFirst("input[name=torrentid]")?.attr("value").orEmpty().trim()
            if (tid.isNotBlank()) coupons += tid
        }
        return costs to coupons
    }

    fun parseShop(html: String): List<SeedbonusShopItem> {
        val doc = Jsoup.parse(html)
        val forms = doc.select("form").toList().filter { form ->
            val action = form.attr("action").lowercase()
            action.endsWith("seedbonus.php") &&
                form.selectFirst("input[name=module][value=trade]") != null
        }
        val items = mutableListOf<SeedbonusShopItem>()
        forms.forEach { form ->
            val inputs = form.select("input, select, textarea")
            val hasFreeText = inputs.any { el ->
                el.tagName() == "textarea" ||
                    (el.tagName() == "input" &&
                        el.attr("type").lowercase() !in listOf("hidden", "submit", "button", "radio", "checkbox"))
            }
            val hiddenFields = inputs.toList().filter { el ->
                el.tagName() == "input" &&
                    el.attr("type").lowercase() == "hidden" &&
                    el.attr("name").isNotBlank()
            }.map { it.attr("name") to it.attr("value") }
            val button = form.selectFirst("button[type=submit]")
                ?: form.selectFirst("button:not([type])")
                ?: form.selectFirst("button")
            val buttonDisabled = button == null || button.hasAttr("disabled")
            val amount = form.selectFirst("input[name=seedbonus_amount]")?.attr("value").orEmpty().trim()
            val tradeId = form.selectFirst("input[name=trade_id]")?.attr("value").orEmpty().trim()
                .ifBlank { button?.attr("value").orEmpty().trim() }
            val row = form.closest("tr")
                ?: form.closest(".card, .card-panel, .shop-item, .col")
                ?: form.parent()
                ?: form
            val rowText = clean(row.text())
            val buttonTitle = clean(button?.attr("title")).lowercase()
            val confirmText = clean(
                form.selectFirst(".confirm-text")?.attr("value")
                    ?: form.attr("data-confirm-text"),
            )
            val lowerRow = rowText.lowercase()
            val unavailable = buttonDisabled || listOf(
                "min requirements not met", "not met", "insufficient", "not enough",
                "do not have enough",
            ).any { lowerRow.contains(it) || buttonTitle.contains(it) }

            var name = ""
            if (row.tagName() == "tr") {
                val cells = row.children().toList()
                    .filter { it.tagName() == "td" || it.tagName() == "th" }
                    .map { clean(it.text()) }
                name = cells.firstOrNull { cell ->
                    val lower = cell.lowercase()
                    cell.isNotBlank() &&
                        lower !in listOf("redeem", "proceed") &&
                        !lower.contains("redeem") &&
                        !lower.contains("requirements") &&
                        !lower.contains("insufficient") &&
                        !lower.contains("enough points") &&
                        !Regex("^[\\d.,]+$").matches(cell) &&
                        cell.length > 2
                }.orEmpty()
            }
            if (name.isBlank()) {
                name = rowText
                    .replace(Regex("(?i)\\bRedeem\\b"), " ")
                    .replace(Regex("(?i)\\bProceed\\b"), " ")
                    .let { if (amount.isNotBlank()) it.replaceFirst(Regex(Regex.escape(amount)), " ") else it }
                    .let { if (tradeId.isNotBlank()) it.replaceFirst(Regex(Regex.escape(tradeId)), " ") else it }
            }
            name = clean(name).take(80).ifBlank { "Seedbonus item #$tradeId" }
            val rawCost = amount.ifBlank {
                Regex("^[\\d.,]+").find(rowText)?.value.orEmpty()
            }
            val cost = rawCost.replace(Regex("\\.0+$"), "").trim()
            val fields = hiddenFields.toMutableList()
            if (button != null && !buttonDisabled && button.attr("name").isNotBlank() &&
                hiddenFields.none { it.first == button.attr("name") }
            ) {
                fields += button.attr("name") to button.attr("value")
            }
            val eligible = !unavailable && !hasFreeText && hiddenFields.isNotEmpty()
            val note = when {
                unavailable -> "Not available on your account right now."
                hasFreeText -> "Needs extra details — redeem on the website."
                hiddenFields.isEmpty() -> "Unrecognised shop form — open the website."
                else -> ""
            }
            items += SeedbonusShopItem(
                name = name,
                cost = if (cost.isNotBlank()) "$cost SB" else "",
                description = rowText.take(180),
                fields = fields,
                confirmText = confirmText,
                redeemable = eligible,
                note = note,
            )
        }
        return items.distinctBy { it.name + "|" + it.cost }
    }

    fun parseWatchlistSummaries(html: String): List<Pair<String, String>> {
        val doc = Jsoup.parse(html)
        return doc.select("li.wl-item").mapNotNull { item ->
            val link = item.selectFirst("a[href*=module=show]") ?: return@mapNotNull null
            val id = Regex("[?&]id=(\\d+)").find(link.attr("href"))?.groupValues?.getOrNull(1)
                ?: return@mapNotNull null
            val name = clean(link.text()).replace(Regex("\\s*\\(\\d+\\)\\s*$"), "").trim()
            id to name.ifBlank { "Watchlist" }
        }.distinctBy { it.first }
    }

    fun parseWatchlistItems(html: String, kind: Tbd.MediaKind): List<MediaItem> {
        val doc = Jsoup.parse(html)
        val tables = doc.select("table.watchlist-table")
        val items = mutableListOf<MediaItem>()
        tables.forEach { table ->
            table.select("a[href*='module=torrents'][href*='id=']").forEach { link ->
                val id = Regex("id=(\\d+)").find(link.attr("href"))?.groupValues?.getOrNull(1)
                    ?: return@forEach
                val title = clean(link.text()).ifEmpty {
                    link.selectFirst("img[alt]")?.attr("alt").orEmpty()
                }
                if (title.isEmpty()) return@forEach
                val row = link.closest("tr")
                val year = Regex("\\((\\d{4})\\)").find(row?.text().orEmpty())
                    ?.groupValues?.getOrNull(1).orEmpty()
                val poster = Tbd.absoluteUrl(
                    row?.selectFirst("img.pposter, img")?.let {
                        it.attr("data-src").ifBlank { it.attr("src") }
                    }.orEmpty(),
                )
                items += MediaItem(
                    id = id,
                    kind = kind,
                    title = title,
                    year = year,
                    posterUrl = poster,
                    genres = clean(row?.selectFirst(".mb-5")?.text()),
                    language = "",
                    rating = "",
                    stars = "",
                    plot = "",
                )
            }
        }
        return items.distinctBy { it.id }
    }

    private fun htmlBlockToText(element: Element?): String {
        if (element == null) return ""
        val copy = element.clone()
        copy.select("script, style").remove()
        copy.select("br").forEach { it.replaceWith(TextNode("\n")) }
        copy.select("p, div, li, tr, blockquote").forEach { it.appendText("\n") }
        val raw = copy.wholeText()
        return raw.lines()
            .joinToString("\n") { it.replace(Regex("[ \\t\\u00A0]+"), " ").trim() }
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    fun parseMailbox(html: String): List<MailThread> {
        val doc = Jsoup.parse(html)
        val threads = mutableListOf<MailThread>()
        doc.select(".listitem-container[data-thread-id]").forEach { container ->
            val id = container.attr("data-thread-id").trim()
            if (id.isEmpty()) return@forEach
            val item = container.selectFirst(".listitem") ?: container
            val sender = clean(item.selectFirst(".list-sender")?.text())
            val subject = clean(item.selectFirst(".list-subject")?.text()).ifBlank { "(no subject)" }
            val date = clean(item.selectFirst(".list-added")?.text())
            val unread = item.hasClass("unread") || item.hasClass("thread-unread") ||
                item.selectFirst(".unread, .text-bold, .tx-bold") != null
            val next = container.nextElementSibling()
            val view = if (next != null && next.hasClass("messageview")) next else null
            val messages = view?.select(".messageitem")?.map { message ->
                val senderText = clean(message.selectFirst(".message-sender")?.text())
                val mine = senderText.equals("You", ignoreCase = true) || message.hasClass("iwrote")
                MailMessage(
                    from = senderText.ifBlank { if (mine) "You" else "Member" },
                    mine = mine,
                    time = clean(message.selectFirst(".message-added")?.text()),
                    body = htmlBlockToText(message.selectFirst(".message-body")),
                )
            }.orEmpty()
            threads += MailThread(
                id = id,
                sender = sender,
                subject = subject,
                date = date,
                unread = unread,
                messages = messages,
            )
        }
        return threads
    }
}

// ---------------------------------------------------------------- session write helpers

private fun encodeQuery(value: String): String = URLEncoder.encode(value, "UTF-8")

internal fun mailboxUrl(query: String = ""): String {
    val base = Tbd.BASE + "/mailbox.php?inbox"
    return if (query.isBlank()) base else base + "&search=" + encodeQuery(query.trim())
}

internal suspend fun TbdSession.setTorrentBookmark(id: String, add: Boolean): ActionOutcome {
    val referer = Tbd.torrentDetailUrl(id)
    return if (add) {
        val html = postPage(
            "/bookmarks.php",
            listOf("task" to "bookmarkTorrent", "id" to id),
            referer,
        )
        val (flash, isError) = ParticipateParser.parseFlash(html)
        val nowBookmarked = html.contains("Unbookmark", ignoreCase = true)
        if (nowBookmarked && !isError) ActionOutcome(true, flash.ifBlank { "Bookmarked." })
        else ActionOutcome(
            false,
            flash.ifBlank { "Could not bookmark this torrent." },
        )
    } else {
        val body = postRaw(
            Tbd.AJAX_SCRIPTS,
            listOf("task" to "bookmarkTorrent", "id" to id),
            Tbd.BOOKMARKS_PAGE,
        )
        ParticipateParser.jsonOutcome(body, "Bookmark removed.")
    }
}

internal suspend fun TbdSession.thankTorrent(id: String): ActionOutcome {
    val body = postRaw("/ajthank.php", listOf("i" to id), Tbd.torrentDetailUrl(id))
    val json = runCatching { JSONObject(body.trim()) }.getOrNull()
        ?: return ParticipateParser.jsonOutcome(body, "Thanks sent.")
    val ok = json.optBoolean("success", false) || json.optString("success") == "1"
    val message = json.optString("message").trim().ifBlank {
        if (ok) "Thanks sent." else "Could not thank the uploader."
    }
    return ActionOutcome(ok, message)
}

internal suspend fun TbdSession.repTorrent(id: String): ActionOutcome {
    val body = postRaw("/ajaddrep.php", listOf("i" to id), Tbd.torrentDetailUrl(id))
    return ParticipateParser.jsonOutcome(body, "Reputation point added.")
}

internal suspend fun TbdSession.giftSeedbonus(id: String, amount: Int): ActionOutcome {
    val body = postRaw(
        "/ajgiftsb.php",
        listOf("t" to id, "a" to amount.toString()),
        Tbd.torrentDetailUrl(id),
    )
    val ok = body.contains("sbgift-success")
    val text = Jsoup.parse(body).text().replace(Regex("\\s+"), " ").trim()
    return ActionOutcome(
        success = ok,
        message = text.ifBlank { if (ok) "Gift sent." else "Could not send the gift." },
    )
}

internal suspend fun TbdSession.reportTorrent(
    id: String,
    reason: String,
    dupeLink: String,
    comment: String,
): ActionOutcome {
    val fields = mutableListOf(
        "report_type" to "torrent",
        "rcid" to id,
        "report_reason" to reason,
    )
    if (dupeLink.isNotBlank()) fields += "dupe_link" to dupeLink.trim()
    if (comment.isNotBlank()) fields += "report_comment" to comment.trim()
    val html = postPage("/report.php?success=1", fields, Tbd.torrentDetailUrl(id))
    val (flash, isError) = ParticipateParser.parseFlash(html)
    if (flash.isNotBlank()) return ActionOutcome(!isError, flash)
    return ActionOutcome(true, "Report submitted.")
}

internal suspend fun TbdSession.sendReseedRequest(id: String, bounty: String): ActionOutcome {
    val fields = mutableListOf(
        "task" to "sendReseedRequest",
        "torrent_id" to id,
    )
    if (bounty.isNotBlank()) fields += "reseed_bounty" to bounty.trim()
    val body = postRaw(Tbd.AJAX_SCRIPTS, fields, Tbd.torrentDetailUrl(id))
    val outcome = ParticipateParser.jsonOutcome(body, "Reseed request sent.")
    return outcome
}

internal suspend fun TbdSession.setSiteRating(icId: String, rating: Int, referer: String): ActionOutcome {
    val body = postRaw(
        Tbd.AJAX_SCRIPTS,
        listOf(
            "task" to "setMediaRating",
            "ic_id" to icId,
            "site_user_rating" to rating.toString(),
        ),
        referer,
    )
    val json = runCatching { JSONObject(body.trim()) }.getOrNull()
        ?: return ParticipateParser.jsonOutcome(body, "Rating saved.")
    val status = json.optString("status").trim()
    val ok = status == "1" || status == "2"
    if (!ok) {
        val message = listOf("message", "error", "msg").firstNotNullOfOrNull { key ->
            json.optString(key).takeIf { it.isNotBlank() }
        } ?: "The site rejected that rating (choose 10–100)."
        return ActionOutcome(false, message)
    }
    val avg = json.optString("currentRating").trim()
    val votes = json.optString("currentVotes").trim()
    val extra = buildString {
        if (avg.isNotBlank()) append(" Average ").append(avg)
        if (votes.isNotBlank()) append(" from ").append(votes).append(" votes")
        if (isNotEmpty()) append(".")
    }
    return ActionOutcome(true, (if (status == "2") "Rating updated." else "Rating added.") + extra)
}

internal suspend fun TbdSession.addToWatchlist(
    icId: String,
    wlId: String,
    newName: String,
    kind: Tbd.MediaKind,
    referer: String,
): ActionOutcome {
    val fields = mutableListOf(
        "module" to "addToWatchlist",
        "i_c_id" to icId,
        "isAjax" to "1",
    )
    if (wlId.isNotBlank()) fields += "wl_id" to wlId
    if (newName.isNotBlank()) fields += "new_wl_name" to newName.trim()
    val body = postRaw("/movie-tv-process.php", fields, referer)
    return ParticipateParser.jsonOutcome(body, "Added to watchlist.")
}

internal suspend fun TbdSession.createWatchlist(
    name: String,
    kind: Tbd.MediaKind,
    privacy: String,
): ActionOutcome {
    val referer = Tbd.watchlistsUrl(kind)
    val html = postPage(
        "/watchlists.php",
        listOf(
            "module" to "addNewWatchlist",
            "new_wl_name" to name.trim(),
            "wl_type" to if (kind == Tbd.MediaKind.MOVIE) "movie" else "series",
            "wl_privacy" to privacy,
        ),
        referer,
    )
    val (flash, isError) = ParticipateParser.parseFlash(html)
    if (flash.isNotBlank()) return ActionOutcome(!isError, flash)
    // A successful creation redirects to the new watchlist's own page.
    val ok = html.contains(name.trim(), ignoreCase = true) &&
        html.contains("watchlists.php?module=show", ignoreCase = true)
    return if (ok) ActionOutcome(true, "Watchlist created.")
    else ActionOutcome(false, "Could not create the watchlist.")
}

internal suspend fun TbdSession.postTorrentComment(
    torrentId: String,
    text: String,
    tagQuoted: Boolean,
    taggedUsers: String,
): ActionOutcome {
    val fields = mutableListOf(
        "action" to "create_comment",
        "type" to "torrent",
        "id" to torrentId,
        "comment_text" to text,
        "isAjax" to "1",
    )
    if (tagQuoted) fields += "tag_quoted_users" to "yes"
    if (taggedUsers.isNotBlank()) fields += "tagged_users" to taggedUsers.trim()
    val body = postRaw("/comments-process.php", fields, Tbd.torrentDetailUrl(torrentId))
    return ParticipateParser.jsonOutcome(body, "Comment posted.")
}

internal suspend fun TbdSession.postForumReply(
    topicId: String,
    text: String,
    tagQuoted: Boolean,
    followTopic: Boolean,
    taggedUsers: String,
): ActionOutcome {
    val fields = mutableListOf(
        "submit" to "reply",
        "topicid" to topicId,
        "reply_text" to text,
        "isAjax" to "1",
    )
    if (tagQuoted) fields += "tag_quoted_users" to "yes"
    if (followTopic) fields += "follow_topic" to "yes"
    if (taggedUsers.isNotBlank()) fields += "tagged_users" to taggedUsers.trim()
    val body = postRaw("/forums-process.php", fields, Tbd.forumTopicUrl(topicId))
    return ParticipateParser.jsonOutcome(body, "Reply posted.")
}

internal suspend fun TbdSession.createForumTopic(
    forumId: String,
    name: String,
    bodyText: String,
    notify: Boolean,
): ActionOutcome {
    val fields = mutableListOf(
        "submit" to "newtopic",
        "newtopicname" to name.trim(),
        "forumid" to forumId,
        "newtopicbody" to bodyText,
        "isAjax" to "1",
    )
    if (notify) fields += "is_notification_on" to "yes"
    val body = postRaw("/forums-process.php", fields, Tbd.forumUrl(forumId))
    return ParticipateParser.jsonOutcome(body, "Topic created.")
}

internal suspend fun TbdSession.previewBbcode(text: String): String {
    return postRaw(
        "/ajgetpreview.php",
        listOf("task" to "getPreview", "text" to text),
        Tbd.FORUMS_PAGE,
    )
}

internal suspend fun TbdSession.rateForumPost(topicId: String, postId: String): PostVoteResult {
    val body = postRaw(
        "/ajforums.php",
        listOf("task" to "rating", "postid" to postId, "rating" to "1"),
        Tbd.forumTopicUrl(topicId),
    )
    val json = runCatching { JSONObject(body.trim()) }.getOrNull()
    if (json != null) {
        val ok = json.optBoolean("success", false) || json.optString("success") == "1"
        val message = json.optString("message").trim().ifBlank {
            if (ok) "Vote counted." else "Could not vote on this post."
        }
        val likes = json.optString("newrating").trim()
        return PostVoteResult(ActionOutcome(ok, message), likes)
    }
    return PostVoteResult(ParticipateParser.jsonOutcome(body, "Vote counted."))
}

internal suspend fun TbdSession.toggleForumTopicTask(topicId: String, task: String): ActionOutcome {
    val body = postRaw(
        Tbd.AJAX_SCRIPTS,
        listOf("task" to task, "id" to topicId),
        Tbd.forumTopicUrl(topicId),
    )
    return ParticipateParser.jsonOutcome(
        body,
        if (task == "followForumTopic") "Follow setting updated." else "Bookmark setting updated.",
    )
}

internal suspend fun TbdSession.tagForumPost(postId: String, usernames: String): ActionOutcome {
    val html = postPage(
        "/forums-process.php",
        listOf("tagpostid" to postId, "tagstext" to usernames.trim(), "submit" to "tagpeople"),
        Tbd.FORUMS_PAGE,
    )
    val (flash, isError) = ParticipateParser.parseFlash(html)
    if (flash.isNotBlank()) return ActionOutcome(!isError, flash)
    return ActionOutcome(true, "Users tagged.")
}

internal suspend fun TbdSession.reportForumPost(
    forumId: String,
    postId: String,
    reason: String,
): ActionOutcome {
    val html = postPage(
        "/report.php?success=1",
        listOf("forumid" to forumId, "forumpost" to postId, "reason" to reason.trim()),
        Tbd.BASE + "/forums.php?action=viewtopic&topicid=$forumId",
    )
    val (flash, isError) = ParticipateParser.parseFlash(html)
    if (flash.isNotBlank()) return ActionOutcome(!isError, flash)
    return ActionOutcome(true, "Report submitted.")
}

internal suspend fun TbdSession.createRequest(
    name: String,
    category: String,
    details: String,
    bounty: String,
    expiry: String,
): ActionOutcome {
    val fields = mutableListOf(
        "module" to "addRequest",
        "request_name" to name.trim(),
        "request_category" to category,
        "request_details" to details.trim(),
        "request_bounty" to bounty.trim(),
        "request_expiry" to expiry,
    )
    val html = postPage("/requests.php", fields, Tbd.REQUESTS_PAGE)
    val (flash, isError) = ParticipateParser.parseFlash(html)
    if (flash.isNotBlank()) return ActionOutcome(!isError, flash)
    return ActionOutcome(true, "Request created.")
}

internal suspend fun TbdSession.requestPageAction(
    module: String,
    requestId: String,
    referer: String,
    extra: List<Pair<String, String>> = emptyList(),
    fallback: String,
): ActionOutcome {
    val fields = mutableListOf("module" to module, "request_id" to requestId)
    fields += extra
    val html = postPage("/requests.php", fields, referer)
    return ParticipateParser.flashOutcome(html, fallback)
}

internal suspend fun TbdSession.mailbox(query: String = ""): List<MailThread> {
    val html = getHtml(mailboxUrl(query))
    val (flash, isError) = ParticipateParser.parseFlash(html)
    if (isError) throw java.io.IOException(flash)
    return ParticipateParser.parseMailbox(html)
}

internal suspend fun TbdSession.requestFormOptions(): RequestFormOptions {
    val html = getHtml(Tbd.REQUESTS_PAGE + "?init=create-request")
    return ParticipateParser.parseRequestForm(html)
}

internal fun previewHtmlToText(html: String): String =
    Jsoup.parse(html).body().let { body ->
        body.select("br").forEach { it.replaceWith(TextNode("\n")) }
        body.select("p, div, li, blockquote").forEach { it.appendText("\n") }
        body.wholeText().lines().joinToString("\n") { it.trim() }
            .replace(Regex("\\n{3,}"), "\n\n").trim()
    }

internal suspend fun TbdSession.sendMail(to: String, subject: String, msg: String): ActionOutcome {
    val html = postPage(
        "/mailbox-process.php",
        listOf(
            "id" to "",
            "msg_task" to "compose",
            "sendto" to to.trim(),
            "subject" to subject.trim(),
            "msg" to msg,
        ),
        mailboxUrl(),
    )
    val (flash, isError) = ParticipateParser.parseFlash(html)
    if (flash.isNotBlank()) return ActionOutcome(!isError, flash)
    return ActionOutcome(true, "Message sent.")
}

internal suspend fun TbdSession.replyMail(threadId: String, msg: String): ActionOutcome {
    val html = postPage(
        "/mailbox-process.php",
        listOf(
            "replyToThread" to threadId,
            "msg_task" to "reply",
            "reply_text" to msg,
        ),
        mailboxUrl(),
    )
    val (flash, isError) = ParticipateParser.parseFlash(html)
    if (flash.isNotBlank()) return ActionOutcome(!isError, flash)
    return ActionOutcome(true, "Reply sent.")
}

internal suspend fun TbdSession.deleteMailThread(threadId: String): ActionOutcome {
    val body = postRaw(
        Tbd.AJAX_SCRIPTS,
        listOf("task" to "deleteMessageThread", "threads[]" to threadId),
        mailboxUrl(),
    )
    return ParticipateParser.jsonOutcome(body, "Thread deleted.")
}

internal suspend fun TbdSession.validatePmReceiver(username: String): PmCheck {
    val body = postRaw(
        Tbd.AJAX_SCRIPTS,
        listOf("task" to "validatePmReceiver", "receiver" to username.trim()),
        mailboxUrl(),
    )
    val json = runCatching { JSONObject(body.trim()) }.getOrNull()
    if (json != null) {
        val ok = json.optBoolean("success", false) || json.optString("success") == "1"
        val message = json.optString("message").trim()
        return PmCheck(username.trim(), ok, message.ifBlank { if (ok) "Username found." else "User not found." })
    }
    val outcome = ParticipateParser.jsonOutcome(body, "Username checked.")
    return PmCheck(username.trim(), outcome.success, outcome.message)
}

internal suspend fun TbdSession.redeemShopItem(fields: List<Pair<String, String>>): ActionOutcome {
    val before = runCatching {
        TbdParser.parseSeedbonus(getHtml(Tbd.SEEDBONUS_PAGE)).balance
    }.getOrDefault("")
    val html = postPage("/seedbonus.php", fields, Tbd.SEEDBONUS_PAGE)
    val (flash, isError) = ParticipateParser.parseFlash(html)
    if (flash.isNotBlank()) return ActionOutcome(!isError, flash)
    val after = runCatching {
        TbdParser.parseSeedbonus(html).balance
    }.getOrDefault("")
    return if (before.isNotBlank() && after.isNotBlank() && before != after) {
        ActionOutcome(true, "Redeemed.")
    } else {
        ActionOutcome(false, "The site did not confirm the redemption. Check your balance and history.")
    }
}

internal suspend fun TbdSession.zapHnr(torrentId: String, coupon: Boolean): ActionOutcome {
    val html = postPage(
        "/hnr-zap.php",
        listOf("torrentid" to torrentId, "submit" to if (coupon) "coupon" else "seedbonus"),
        Tbd.HNR_PAGE,
    )
    val (flash, isError) = ParticipateParser.parseFlash(html)
    if (isError) return ActionOutcome(false, flash)
    val stillListed = runCatching {
        ParticipateParser.parseHnrActions(getHtml(Tbd.hnrUrl())).first.containsKey(torrentId)
    }.getOrDefault(true)
    return when {
        !stillListed -> ActionOutcome(
            true,
            flash.ifBlank { if (coupon) "H&R zapped with a coupon." else "H&R zapped with Seedbonus." },
        )
        else -> ActionOutcome(
            false,
            flash.ifBlank { "The site did not accept the zap - the hit & run is still listed." },
        )
    }
}
