package com.hoshino.wenku8reader.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Material adaptive window classes, measured with the current app window rather than the display. */
internal enum class WindowWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED,
}

internal fun windowWidthClass(width: Dp): WindowWidthClass = when {
    width < 600.dp -> WindowWidthClass.COMPACT
    width < 840.dp -> WindowWidthClass.MEDIUM
    else -> WindowWidthClass.EXPANDED
}

internal val WindowWidthClass.usesSideNavigation: Boolean
    get() = this != WindowWidthClass.COMPACT

/**
 * Extra symmetric gutter needed to keep tablet reading lines from becoming uncomfortably wide.
 * The user-configured reader margins are added after this value.
 */
internal fun readerHorizontalGutter(
    windowWidth: Dp,
    maxTextWidth: Dp = 760.dp,
): Dp {
    if (windowWidth <= maxTextWidth) return 0.dp
    return (windowWidth - maxTextWidth) / 2
}

/** Pad landscape windows use a true facing-page spread; phones remain single-column. */
internal fun readerColumnCount(windowWidth: Dp): Int =
    if (windowWidth >= 840.dp) 2 else 1

/**
 * 宽屏（Pad）判定阈值，与 Material EXPANDED 窗口宽度类（≥840dp）一致。
 * 用当前窗口的配置宽度而不是物理屏幕，旋转/分屏后会自动更新。
 */
@Composable
internal fun isPadWidth(): Boolean = LocalConfiguration.current.screenWidthDp >= 840

/** Pad 宽屏下单栏列表/设置内容的舒适最大宽度：超出时水平居中，避免一行卡片被拉成通栏长条。 */
internal val PadListContentWidth: Dp = 840.dp

/** Pad 宽屏下探索页封面卡片尺寸（手机保持 104×146 封面的小卡）。 */
internal val PadCoverCardWidth: Dp = 140.dp
internal val PadCoverWidth: Dp = 132.dp
internal val PadCoverHeight: Dp = 184.dp

/**
 * 宽屏（Pad）下把内容限制在 [maxWidth] 内并水平居中；窄屏（手机）下行为与直接放入没有区别。
 * 仅约束宽度，高度占满父容器，内部 LazyColumn / verticalScroll 仍可正常滚动。
 */
@Composable
internal fun PadCenteredContent(
    modifier: Modifier = Modifier,
    maxWidth: Dp = PadListContentWidth,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .fillMaxHeight(),
            content = content,
        )
    }
}
