package com.hoshino.wenku8reader.data.local

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 设置状态在 DataStore 里的编解码单测。
 *
 * 为什么值得单独测：`ReaderSettingsState` 有 40 个字段，`writeAll` / `toState` 是两份手写的
 * 长清单。少写一行的后果不是崩溃，而是**该设置重启后被静默重置**——正是这次迁移最需要
 * 避免的事故。往返测试能把它变成一条失败的断言。
 *
 * 注意：新增字段时请同步更新下面「全字段往返」用例里的取值，否则新字段的遗漏不会被发现。
 */
class ReaderSettingsCodecTest {

    @Test
    fun `experimental master does not gate ui style multi shelf or floating bar`() {
        val state = ReaderSettingsState(
            experimentalEnabled = false,
            uiStyle = "miuix",
            multiShelfEnabled = true,
            accountLoginEnabled = true,
            floatingBottomBar = true,
            bottomBarGlass = true,
        )

        assertEquals("miuix", state.effectiveUiStyle)
        assertTrue(state.effectiveMultiShelfEnabled)
        assertFalse(state.effectiveAccountLoginEnabled)
        // 悬浮底栏与液态玻璃已转为正式设置：不受实验性总开关约束，只看自身开关
        assertTrue(state.effectiveFloatingBottomBar)
        assertTrue(state.effectiveBottomBarGlass)

        val barDisabled = state.copy(floatingBottomBar = false, bottomBarGlass = false)
        assertFalse(barDisabled.effectiveFloatingBottomBar)
        assertFalse(barDisabled.effectiveBottomBarGlass)
    }

    @Test
    fun `空存储读出全套默认值`() {
        assertEquals(ReaderSettingsState(), emptyPreferences().toState())
    }

    @Test
    fun `多书架开关默认关闭`() {
        // 产品要求：实验性功能必须默认关闭，老用户升级后书架页与收藏行为不得有任何变化
        assertFalse(emptyPreferences().toState().multiShelfEnabled)
        // 账户登录同样默认关闭（它依赖多书架，默认连入口都不该出现）
        assertFalse(emptyPreferences().toState().accountLoginEnabled)
    }

    @Test
    fun `每个字段都能原样往返`() {
        // 每一项都取与默认值不同的值——只要有字段没被 writeAll 写进去（或写错键），
        // 读回来就会退化成默认值，下面的断言立刻失败。
        val state = ReaderSettingsState(
            darkMode = "dark",
            dynamicColor = false,
            seedColor = 0xFF123456L,
            amoled = true,
            // 必须是合法镜像：读取时会把已下线/未知主站回落到默认值（见下面的专项用例）
            primaryMirror = "https://www.wenku8.net",
            backgroundMode = "image",
            readerBackgroundLight = 0xFFF0F0F0L,
            readerTextColorLight = 0xFF111111L,
            readerBackgroundDark = 0xFF0A0A0AL,
            readerTextColorDark = 0xFFEEEEEEL,
            backgroundImagePath = "/sdcard/bg.png",
            fontFamily = "serif",
            fontSize = 26,
            fontWeight = 700,
            lineSpacing = 2.4f,
            traditionalChinese = true,
            scrollMode = true,
            volumeKeyTurnPage = false,
            autoNextChapter = true,
            pageTurnDirection = false,
            autoTurnInterval = 42,
            clickTurnPage = false,
            hapticsEnabled = false,
            hapticsStrength = 88,
            checkUpdatesOnStartup = false,
            updateChannel = "beta",
            updateSource = "gh_proxy",
            appLanguage = "zh-TW",
            cacheMaxMb = 256,
            expressiveMotion = false,
            experimentalEnabled = true,
            uiStyle = "miuix",
            floatingBottomBar = false,
            bottomBarGlass = false,
            multiShelfEnabled = true,
            accountLoginEnabled = true,
            autoPadding = false,
            topPadding = 1,
            bottomPadding = 2,
            leftPadding = 3,
            rightPadding = 4,
        )

        val restored = mutablePreferencesOf().apply { writeAll(state) }.toState()

        assertEquals(state, restored)
    }

    @Test
    fun `没有自定义背景图时不写入该键`() {
        val state = ReaderSettingsState(backgroundImagePath = null)
        val prefs = mutablePreferencesOf().apply { writeAll(state) }
        assertNull(prefs[stringPreferencesKey("bg_image")])
        assertEquals(state, prefs.toState())
    }

    @Test
    fun `越界数值读取时就地夹紧`() {
        val prefs = mutablePreferencesOf(
            intPreferencesKey("haptics_strength") to 999,
            intPreferencesKey("cache_max_mb") to 1,
        )
        val state = prefs.toState()
        assertEquals(100, state.hapticsStrength)
        assertEquals(10, state.cacheMaxMb)
    }

    @Test
    fun `已下线的镜像在读取时回落到默认主站`() {
        // 2026-10 实测 www.wenku8.com 的证书是 s1.n9z.net（主机名不匹配），已从镜像清单移除。
        // 老用户设置里可能还残留这个值，读取时必须回落，否则每次冷启动都会白等一次 TLS 失败。
        val prefs = mutablePreferencesOf(
            stringPreferencesKey("primary_mirror") to "https://www.wenku8.com",
        )
        assertEquals(ReaderSettingsState.DEFAULT_MIRROR, prefs.toState().primaryMirror)
    }

    @Test
    fun `写入设置不会清掉迁移标记`() {
        // 迁移标记与设置项同住一个 Preferences；全量覆盖写入若把它抹掉，
        // 每次启动都会重跑一次旧数据迁移。
        val prefs = mutablePreferencesOf(booleanPreferencesKey("migrated_from_prefs") to true)

        prefs.writeAll(ReaderSettingsState(fontSize = 22))

        assertEquals(true, prefs[booleanPreferencesKey("migrated_from_prefs")])
    }
}
