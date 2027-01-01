package com.hoshino.wenku8reader.ui.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hoshino.wenku8reader.data.BookListInfo
import com.hoshino.wenku8reader.data.formatBookDate
import com.hoshino.wenku8reader.data.formatBookWordCount
import com.hoshino.wenku8reader.ui.common.CoverImage
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** MIUIX 版统一书籍列表卡片，字段与 Material 版 [com.hoshino.wenku8reader.ui.components.BookListCard] 一致。 */
@Composable
fun MiuixBookListCard(
    book: BookListInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val clickableModifier = if (onLongClick != null) {
        modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
    } else {
        modifier.clickable(onClick = onClick)
    }
    Card(
        // 横向外边距由所在列表的 contentPadding 统一提供，这里只保留纵向间距：
        // 否则与已经带 16dp 内边距的列表（如 MIUIX 书架）叠加成 32dp，卡片看起来会比分组卡片窄一截。
        modifier = clickableModifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.surfaceContainer,
            contentColor = MiuixTheme.colorScheme.onSurfaceContainer,
        ),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 144.dp),
        ) {
            CoverImage(
                url = book.coverUrl,
                width = 96.dp,
                height = 144.dp,
                contentDescription = book.name,
                cornerRadius = 8.dp,
            )
            Spacer(Modifier.width(14.dp))
            Column(
                Modifier
                    .weight(1f)
                    .heightIn(min = 144.dp),
            ) {
                Text(
                    text = book.name,
                    style = MiuixTheme.textStyles.title3,
                    color = MiuixTheme.colorScheme.onSurfaceContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (book.author.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = book.author,
                        style = MiuixTheme.textStyles.footnote1,
                        // 作者用中性次要色，不再跟主题蓝状态图标混在一起（避免看成“作者认证”）
                        color = MiuixTheme.colorScheme.onSurfaceSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val date = formatBookDate(book.lastUpdate)
                val wordCount = formatBookWordCount(book.wordCount)
                if (date.isNotBlank() || wordCount.isNotBlank() || book.status.isNotBlank()) {
                    Spacer(Modifier.height(5.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (book.status.isNotBlank()) {
                            // 连载/完结用文字小胶囊表达（参照 SukiSU-Nova 的 StatusTag 思路）
                            MiuixStatusTag(book.status)
                        }
                        if (date.isNotBlank()) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.onSurfaceSecondary,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = date,
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                                maxLines = 1,
                            )
                        }
                        if (wordCount.isNotBlank()) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.onSurfaceSecondary,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = wordCount,
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
                if (book.description.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = book.description,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (footer != null) {
                    Spacer(Modifier.height(6.dp))
                    footer()
                }
            }
        }
    }
}

/** MIUIX 版标签预览卡片占位。 */
@Composable
fun MiuixBookListCardPlaceholder(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.surfaceContainer,
            contentColor = MiuixTheme.colorScheme.onSurfaceContainer,
        ),
    ) {
        Row(Modifier.fillMaxWidth()) {
            Box(
                Modifier
                    .size(width = 96.dp, height = 144.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MiuixTheme.colorScheme.surfaceContainerHighest),
            )
            Spacer(Modifier.width(14.dp))
            Column(
                Modifier
                    .weight(1f)
                    .height(144.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(0.72f)
                        .height(18.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainerHighest),
                )
                Box(
                    Modifier
                        .fillMaxWidth(0.42f)
                        .height(13.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainerHighest),
                )
                Box(
                    Modifier
                        .fillMaxWidth(0.88f)
                        .height(13.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainerHighest),
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainerHighest),
                )
            }
        }
    }
}

/** 书籍连载/完结文字胶囊：连载用主题色浅底，完结用中性灰底，弱于主按钮但一眼可读。 */
@Composable
private fun MiuixStatusTag(status: String) {
    val complete = status.contains("已完结") || status == "完结"
    val bg = if (complete) MiuixTheme.colorScheme.surfaceContainerHighest
        else MiuixTheme.colorScheme.primary.copy(alpha = 0.14f)
    val fg = if (complete) MiuixTheme.colorScheme.onSurfaceSecondary
        else MiuixTheme.colorScheme.primary
    Text(
        text = status,
        style = MiuixTheme.textStyles.footnote2,
        color = fg,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 1.dp),
    )
}
