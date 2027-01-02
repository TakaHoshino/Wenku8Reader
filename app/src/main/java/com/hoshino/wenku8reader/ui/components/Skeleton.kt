package com.hoshino.wenku8reader.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 骨架屏（Skeleton）基础设施。
 *
 * 设计目标：
 * - **一套闪光动效**：所有占位块共享同一条自左向右扫过的微光带（[shimmer]），
 *   同一屏里的占位块节奏一致，不会各闪各的；
 * - **与主题自适应**：占位色从 `MaterialTheme.colorScheme.onSurface` 推导
 *   （浅色主题叠低透明度黑、深色主题叠低透明度白，高光再叠一层白），
 *   AMOLED 纯黑、动态取色、MIUIX 映射色板下都成立，不写死任何色值；
 * - **只触发绘制、不触发重组**：动画进度通过 `drawBehind` 读取，
 *   每帧只重绘渐变，不重组布局（长列表滚动时不会掉帧）；
 * - **共享进度**：页面级骨架屏用 [SkeletonHost] 包一层，内部所有 [SkeletonBlock] 共用
 *   同一个无限动画；单张封面（[com.hoshino.wenku8reader.ui.common.CoverImage]）等
 *   独立场景没有宿主时自动回退到自己的动画。
 */

/** 共享的闪光进度（0f..1f 循环）；null 表示当前没有 [SkeletonHost]，由调用方自建。 */
private val LocalShimmerProgress = staticCompositionLocalOf<State<Float>?> { null }

/** 单次扫光时长（毫秒）。 */
private const val SHIMMER_DURATION_MS = 1400

/**
 * 页面级骨架屏宿主：启动一条共享的闪光动画，供内部所有 [SkeletonBlock] / [shimmer] 使用。
 * 页面进入加载态时包一层即可，离开加载态后动画自然销毁。
 *
 * [enabled] 为 false 时不启动动画、原样透传内容——用于「列表里可能同时存在骨架行与真实行」
 * 的场景（如标签页按行懒加载时），没有骨架可见就不额外跑帧循环。
 */
@Composable
fun SkeletonHost(
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    if (!enabled) {
        content()
        return
    }
    val transition = rememberInfiniteTransition(label = "skeleton_shimmer")
    val progress = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = SHIMMER_DURATION_MS, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "skeleton_shimmer_progress",
    )
    CompositionLocalProvider(LocalShimmerProgress provides progress, content = content)
}

/**
 * 骨架屏的底色与高光色：都由当前主题的 `onSurface` / `surface` 推导。
 * 浅色下高光用白色叠加（提亮），深色下用低透明度白色（微亮），保证两种主题都有流动感。
 */
@Composable
private fun shimmerColors(): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.5f
    val base = scheme.onSurface.copy(alpha = if (dark) 0.10f else 0.08f)
    val highlight = Color.White.copy(alpha = if (dark) 0.10f else 0.55f)
    return base to highlight
}

/**
 * 给任意组件加上骨架屏闪光底：先铺 [baseColor]，再叠一条自左向右扫过的 [highlightColor] 光带。
 * 裁剪到 [shape]，不影响组件自身内容。
 */
@Composable
fun Modifier.shimmer(
    shape: Shape = RoundedCornerShape(8.dp),
    baseColor: Color? = null,
    highlightColor: Color? = null,
): Modifier {
    val (defaultBase, defaultHighlight) = shimmerColors()
    val base = baseColor ?: defaultBase
    val highlight = highlightColor ?: defaultHighlight
    val shared = LocalShimmerProgress.current
    val progress: State<Float> = if (shared != null) {
        shared
    } else {
        rememberInfiniteTransition(label = "skeleton_fallback")
            .animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = SHIMMER_DURATION_MS, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "skeleton_fallback_progress",
            )
    }
    return this
        .clip(shape)
        .drawBehind {
            drawRect(base)
            val w = size.width
            if (w <= 0f) return@drawBehind
            // 光带宽度略大于组件宽度，保证小方块也能看到完整一次扫过
            val sweep = w * 1.1f
            val x = -sweep + (w + sweep) * progress.value
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, highlight, Color.Transparent),
                    start = Offset(x, 0f),
                    end = Offset(x + sweep, size.height * 0.2f),
                ),
            )
        }
}

/**
 * 骨架屏占位块：圆角矩形 + 闪光动效。
 * 传 [width] 时为固定宽度；不传则撑满可用宽度（列表里的标题/文本行）。
 */
@Composable
fun SkeletonBlock(
    height: Dp,
    modifier: Modifier = Modifier,
    width: Dp? = null,
    shape: Shape = RoundedCornerShape(6.dp),
) {
    val sized = if (width != null) {
        modifier.width(width).height(height)
    } else {
        // 宽度交给调用方的 modifier（`fillMaxWidth(0.6f)`、`weight(1f)` 等）
        modifier.height(height)
    }
    Box(sized.shimmer(shape))
}

/**
 * 纵向书籍卡片列表骨架：搜索中 / 标签书单 / 作者作品 / 书架更新通知共用。
 * 复用 [BookListCardPlaceholder]，尺寸与真实 [BookListCard] 一致，加载完成后逐张落位不跳动。
 */
@Composable
fun BookListSkeleton(
    modifier: Modifier = Modifier,
    count: Int = 5,
) {
    SkeletonHost {
        Column(modifier) {
            repeat(count) { BookListCardPlaceholder() }
        }
    }
}

/** Pad 宽屏书架的双列卡片骨架：与真实双列网格同构，加载完成后不跳动。 */
@Composable
fun BookListGridSkeleton(
    modifier: Modifier = Modifier,
    columns: Int = 2,
    rows: Int = 2,
) {
    SkeletonHost {
        Column(modifier.padding(horizontal = 8.dp)) {
            repeat(rows) {
                Row(Modifier.fillMaxWidth()) {
                    repeat(columns) {
                        BookListCardPlaceholder(
                            modifier = Modifier.weight(1f),
                            outerHorizontalPadding = 8.dp,
                        )
                    }
                }
            }
        }
    }
}
