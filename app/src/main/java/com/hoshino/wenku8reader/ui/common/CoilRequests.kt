package com.hoshino.wenku8reader.ui.common

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.hoshino.wenku8reader.data.Wenku8Hosts
import com.hoshino.wenku8reader.ui.components.shimmer

/**
 * 封面图片请求（非 Composable 版本，供列表预取等场景复用）。
 *
 * Referer 取自 [Wenku8Hosts.IMAGE_REFERER] 这一单一来源。
 * 地址经 [Wenku8Hosts.normalizeImageUrl] 统一升级为 HTTPS——站点页面给的是
 * `http://img.wenku8.com/...`，而应用默认禁止明文流量（networkSecurityConfig），
 * 原样请求会被系统直接拦截；这里是最后一道兜底，保证任何来源（含历史书架数据）
 * 的封面地址都不会因此加载失败。
 */
fun coverImageRequest(
    context: Context,
    url: String?,
    widthPx: Int,
    heightPx: Int,
    crossfade: Boolean = false,
): ImageRequest = ImageRequest.Builder(context)
    .data(
        url?.let(Wenku8Hosts::normalizeImageUrl)?.let {
            CronetImageRequest(it, Wenku8Hosts.IMAGE_REFERER)
        }
    )
    .size(widthPx, heightPx)
    .setHeader("Referer", Wenku8Hosts.IMAGE_REFERER)
    .apply { if (crossfade) crossfade(true) }
    .build()

/**
 * 带防盗链 Referer 的封面图片请求。
 * 通过 Coil 的 size 提示按目标尺寸解码（不放大、超尺寸降采样），
 * 避免列表滚动时每张封面都以原图全尺寸解码造成的卡顿与内存占用。
 *
 * 列表场景默认 [crossfade] = false：滚动时批量出现的图片若逐个播放淡入动画，
 * 会与滚动帧竞争主线程导致掉帧；仅在详情等单图场景按需开启。
 */
@Composable
fun rememberCoverRequest(
    url: String?,
    width: Dp,
    height: Dp,
    crossfade: Boolean = false,
): ImageRequest {
    val context = LocalContext.current
    val density = LocalDensity.current
    val w = with(density) { width.roundToPx() }
    val h = with(density) { height.roundToPx() }
    return remember(url, w, h, crossfade) {
        coverImageRequest(context, url, w, h, crossfade)
    }
}

/**
 * 带占位与加载动效的封面图：
 * - 加载中：`surfaceContainerHighest` 底色 + 骨架屏闪光扫过（[shimmer]），与全应用骨架屏同一节奏；
 * - 加载成功：淡入封面，占位消失（不额外做 crossfade 时直接呈现，避免滚动掉帧）；
 * - 加载失败 / 无封面地址：保留静态底色，不再闪光。
 *
 * 使用普通 [AsyncImage]（不用 SubcomposeAsyncImage），避免子组合开销影响列表滚动性能。
 */
@Composable
fun CoverImage(
    url: String?,
    width: Dp,
    height: Dp,
    contentDescription: String?,
    cornerRadius: Dp = 10.dp,
    crossfade: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(cornerRadius)
    // 只在「有地址且尚未加载出结果」时闪光；失败后保留静态底色，避免一直闪
    var loading by remember(url) { mutableStateOf(!url.isNullOrBlank()) }
    Box(
        modifier = modifier
            .size(width, height)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
        AsyncImage(
            model = rememberCoverRequest(url, width, height, crossfade),
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            onLoading = { loading = true },
            onSuccess = { loading = false },
            onError = { loading = false },
        )
        if (loading) {
            // 外层 Box 已按封面圆角裁剪，这里铺满即可（RectangleShape 不再重复裁剪）
            Box(Modifier.matchParentSize().shimmer(RectangleShape))
        }
    }
}
