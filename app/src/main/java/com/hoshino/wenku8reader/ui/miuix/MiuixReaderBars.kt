package com.hoshino.wenku8reader.ui.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hoshino.wenku8reader.R
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * MIUIX 阅读器顶栏（对照 Material 版 `ReaderTopBar`）：
 * 用 miuix `SmallTopAppBar`（HyperOS 顶栏字重、按压反馈与配色），不再渲染 Material `TopAppBar`。
 */
@Composable
internal fun MiuixReaderTopBar(title: String, onBack: () -> Unit) {
    SmallTopAppBar(
        title = title,
        navigationIcon = {
            MiuixIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                onClick = onBack,
            )
        },
    )
}

/**
 * MIUIX 阅读器底栏：HyperOS 阅读器常见的**悬浮圆角胶囊条**——
 * 左右「上一章 / 下一章」文字键，中间自动翻页（开启时主题蓝）/ 目录 / 设置图标。
 * 与 Material 版的全宽 M3 Surface 底栏分开实现，只共用回调。
 */
@Composable
internal fun MiuixReaderBottomBar(
    prevEnabled: Boolean,
    nextEnabled: Boolean,
    autoTurn: Boolean,
    onToggleAutoTurn: () -> Unit,
    onOpenToc: () -> Unit,
    onSettings: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(MiuixTheme.colorScheme.surfaceContainer)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                MiuixChapterText(
                    label = stringResource(R.string.reader_prev_chapter),
                    enabled = prevEnabled,
                    onClick = onPrev,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MiuixBarIconButton(
                    icon = if (autoTurn) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    description = stringResource(R.string.reader_auto_turn),
                    tint = if (autoTurn) MiuixTheme.colorScheme.primary
                    else MiuixTheme.colorScheme.onSurface,
                    onClick = onToggleAutoTurn,
                )
                MiuixBarIconButton(
                    icon = Icons.AutoMirrored.Filled.List,
                    description = stringResource(R.string.reader_toc),
                    tint = MiuixTheme.colorScheme.onSurface,
                    onClick = onOpenToc,
                )
                MiuixBarIconButton(
                    icon = Icons.Filled.Settings,
                    description = stringResource(R.string.reader_settings),
                    tint = MiuixTheme.colorScheme.onSurface,
                    onClick = onSettings,
                )
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                MiuixChapterText(
                    label = stringResource(R.string.reader_next_chapter),
                    enabled = nextEnabled,
                    onClick = onNext,
                )
            }
        }
    }
}

/** 不需要 tint 参数时也能调色的 miuix 图标按钮（[MiuixIconButton] 固定用默认色）。 */
@Composable
private fun MiuixBarIconButton(
    icon: ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun MiuixChapterText(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.body1,
            color = if (enabled) MiuixTheme.colorScheme.primary
            else MiuixTheme.colorScheme.onSurfaceSecondary,
        )
    }
}
