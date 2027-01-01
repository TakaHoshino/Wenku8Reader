package com.hoshino.wenku8reader.data

import java.time.LocalDate

/** 网站偶尔返回旧缓存或空日期，不应撤回通知或误报更新。 */
internal fun updateDay(raw: String?): String? = runCatching {
    val normalized = raw?.trim().orEmpty()
    if (normalized.isEmpty()) return@runCatching null
    LocalDate.parse(formatBookDate(normalized).replace('/', '-')).toString()
}.getOrNull()

/**
 * 书架单本书的更新印章（持久化在 [com.hoshino.wenku8reader.data.local.ShelfUpdateStore]）。
 *
 * "更新"按**最后更新日期**比较（日期均为 `yyyy-MM-dd` 字符串，可直接按字典序比较）：
 * - [baseline]：首次观察到该书更新日期时的基线（优先取本地元数据里的旧日期），
 *   之后的"最近更新"列表以它为界——`latest > baseline` 才算确实更新过；
 * - [latest]：远程见过的最大更新日期；
 * - [seen]：用户在通知页看到过的最大日期；
 * - [unread]：`latest > seen`，红点数字按书的条数统计；
 * - [recentlyUpdated]：`latest > baseline`，通知页列表的准入条件。
 *
 * 首次记录（baseline 为空）直接把三者都设为当天：不追溯历史更新，避免升级当天
 * 书架里几百本"旧书"全部误报红点。
 */
internal data class ShelfUpdateStamp(
    val baseline: String = "",
    val latest: String = "",
    val seen: String = "",
    /** 判定为有更新后从目录接口补取的最新章节标题，卡片上强调展示；失败时留空。 */
    val latestTitle: String = "",
) {
    val unread: Boolean get() = latest.isNotEmpty() && seen.isNotEmpty() && latest > seen
    val recentlyUpdated: Boolean get() = baseline.isNotEmpty() && latest > baseline

    /** 用一次远程检查结果推进印章；无法解析成日期的值（失败、旧缓存、脏数据）一律忽略。 */
    fun record(day: String?): ShelfUpdateStamp {
        val normalized = updateDay(day) ?: return this
        return if (baseline.isEmpty()) {
            copy(baseline = normalized, latest = normalized, seen = normalized)
        } else {
            copy(latest = maxOf(latest, normalized))
        }
    }

    /** 用本地元数据里已有的旧日期初始化基线：远程一旦比它新，立刻能被识别为"更新"。 */
    fun seedBaseline(day: String?): ShelfUpdateStamp {
        val normalized = updateDay(day) ?: return this
        if (baseline.isNotEmpty()) return this
        return copy(
            baseline = normalized,
            latest = maxOf(latest, normalized),
            seen = if (seen.isEmpty()) normalized else seen,
        )
    }

    /** 打开通知页时调用：把已读水位推到最新，红点清零，但列表仍在（latest > baseline）。 */
    fun markSeen(): ShelfUpdateStamp = copy(seen = latest)

    /** 补充最新章节标题（只在有更新时调用一次目录接口；失败留空不影响日期语义）。 */
    fun withTitle(title: String): ShelfUpdateStamp =
        if (title.isBlank()) this else copy(latestTitle = title)
}
