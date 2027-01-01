package com.hoshino.wenku8reader.data

import com.hoshino.wenku8reader.data.local.ShelfUpdateStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 书架更新印章（按日期比较）的推进/已读语义与持久化编解码。 */
class ShelfUpdateStampTest {

    @Test
    fun updateDayNormalizesCommonSiteFormatsAndRejectsGarbage() {
        assertEquals("2026-12-30", updateDay("2026-12-30"))
        assertEquals("2026-12-30", updateDay("2026/12/30"))
        assertNull(updateDay(""))
        assertNull(updateDay("未知"))
        assertNull(updateDay(null))
        assertNull(updateDay("1970-13-99"))
    }

    @Test
    fun firstRecordSeedsBaselineWithoutUnread() {
        val stamp = ShelfUpdateStamp().record("2026-12-30")
        assertEquals("2026-12-30", stamp.baseline)
        assertEquals("2026-12-30", stamp.latest)
        assertFalse(stamp.unread)
        assertFalse(stamp.recentlyUpdated)
    }

    @Test
    fun localBaselineDetectsRemoteUpdateAsUnread() {
        // 新书入架时用本地元数据日期种基线；远程更新后应立刻判为未读
        val seeded = ShelfUpdateStamp().seedBaseline("2026-01-01")
        val recorded = seeded.record("2026-06-01")
        assertTrue(recorded.unread)
        assertTrue(recorded.recentlyUpdated)
        assertEquals("2026-01-01", recorded.baseline)
        assertEquals("2026-06-01", recorded.latest)
    }

    @Test
    fun recordKeepsLatestMaxAndIgnoresStaleCacheDays() {
        val stamp = ShelfUpdateStamp(baseline = "2026-01-01", latest = "2026-06-01", seen = "2026-06-01")
        val stale = stamp.record("2025-12-01")
        assertEquals("2026-06-01", stale.latest)
        assertFalse(stale.unread)
        // 网站偶发的旧缓存/空值不应撤回任何状态
        assertEquals(stale, stale.record(null).record("").record("垃圾"))
    }

    @Test
    fun markSeenClearsUnreadButKeepsInRecentList() {
        val stamp = ShelfUpdateStamp(baseline = "2026-01-01", latest = "2026-06-01", seen = "2026-01-01")
        assertTrue(stamp.unread)
        val seen = stamp.markSeen()
        assertFalse(seen.unread)
        assertTrue(seen.recentlyUpdated)
    }

    @Test
    fun withTitleFillsChapterTitleAndIgnoresBlank() {
        val stamp = ShelfUpdateStamp(baseline = "2026-01-01", latest = "2026-06-01", seen = "2026-01-01")
        val titled = stamp.withTitle("第101话 决意")
        assertEquals("第101话 决意", titled.latestTitle)
        // 空标题（目录请求失败）不改状态
        assertEquals(titled, titled.withTitle("  "))
    }

    @Test
    fun stampsRoundTripThroughStoreCodec() {
        val stamps = mapOf(
            1 to ShelfUpdateStamp(
                baseline = "2026-01-01", latest = "2026-06-01", seen = "2026-06-01",
                latestTitle = "第101话 决意",
            ),
            2345 to ShelfUpdateStamp(),
            7 to ShelfUpdateStamp(baseline = "2026-03-03", latest = "2026-03-03", seen = "2026-03-03"),
        )
        assertEquals(stamps, ShelfUpdateStore.decodeStamps(ShelfUpdateStore.encodeStamps(stamps)))
    }

    @Test
    fun decodeToleratesMalformedPayload() {
        assertEquals(emptyMap<Int, ShelfUpdateStamp>(), ShelfUpdateStore.decodeStamps("not json"))
        assertEquals(emptyMap<Int, ShelfUpdateStamp>(), ShelfUpdateStore.decodeStamps(""))
        // 非数字键被忽略
        assertEquals(
            mapOf(3 to ShelfUpdateStamp(latest = "2026-02-02")),
            ShelfUpdateStore.decodeStamps("""{"abc":{"latest":"x"},"3":{"latest":"2026-02-02"}}"""),
        )
    }
}
