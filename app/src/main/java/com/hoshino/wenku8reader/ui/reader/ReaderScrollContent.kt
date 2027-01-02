package com.hoshino.wenku8reader.ui.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hoshino.wenku8reader.R
import com.hoshino.wenku8reader.data.ChapterContent
import com.hoshino.wenku8reader.data.local.ReaderSettingsState
import com.hoshino.wenku8reader.ui.common.fontFamilyFor

/**
 * 滚动模式正文：**按段落懒加载**（不要退回"整章一个巨型 Text"）。
 *
 * 旧实现在一个 `verticalScroll` 的 Column 里渲染整章文本：章节越长，单次文本测量越大，
 * 且所有内容一次性组合。现在按段落切成 `LazyColumn` 的 item，只有视口附近的段落参与
 * 组合与测量，长章节的首帧与滚动都更稳。
 *
 * 段落列表由调用方用 [splitReaderParagraphs] 算好（纯函数、有单测），这里只负责渲染；
 * 文本整体套 [SelectionContainer]，让滚动模式也能长按选词/复制。插图走 [ReaderIllustration]，
 * 长按回调里把 URL 与序号交给页面去开全屏预览。
 *
 * 章节末尾追加「上一章 / 下一章」按钮：滚动模式没有分页模式那种"翻到最后一页自动带出
 * 下一章"的翻页手势，读到章末时需要显式的出口按钮。
 */
@Composable
internal fun ScrollContent(
    chapter: ChapterContent,
    paragraphs: List<String>,
    rs: ReaderSettingsState,
    textColor: Color,
    listState: LazyListState,
    paddingValues: PaddingValues,
    positionText: String,
    prevEnabled: Boolean,
    nextEnabled: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onImageClick: () -> Unit,
    onImageLongPress: (index: Int, url: String) -> Unit,
) {
    SelectionContainer {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = paddingValues,
        ) {
            item(key = "title") {
                Text(
                    text = chapter.title,
                    color = textColor,
                    fontFamily = fontFamilyFor(rs.fontFamily),
                    fontSize = (rs.fontSize + 4).sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = ((rs.fontSize + 4) * rs.lineSpacing).sp,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
            }
            itemsIndexed(paragraphs, key = { index, _ -> "p$index" }) { _, paragraph ->
                Text(
                    text = paragraph,
                    color = textColor,
                    fontFamily = fontFamilyFor(rs.fontFamily),
                    fontSize = rs.fontSize.sp,
                    fontWeight = FontWeight(rs.fontWeight),
                    lineHeight = (rs.fontSize * rs.lineSpacing).sp,
                )
            }
            if (chapter.images.isNotEmpty()) {
                item(key = "images_gap") { Spacer(Modifier.height(16.dp)) }
                itemsIndexed(chapter.images, key = { index, _ -> "img$index" }) { index, url ->
                    ReaderIllustration(
                        url = url,
                        onClick = onImageClick,
                        onLongPress = { onImageLongPress(index, url) },
                    )
                }
            }
            if (paragraphs.isEmpty() && chapter.images.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = stringResource(R.string.reader_no_content),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }
            }
            item(key = "position") {
                Text(
                    text = positionText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    textAlign = TextAlign.Center,
                )
            }
            item(key = "chapter_nav") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ChapterNavEndButton(
                        label = stringResource(R.string.reader_prev_chapter),
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        enabled = prevEnabled,
                        textColor = textColor,
                        onClick = onPrev,
                        modifier = Modifier.weight(1f),
                    )
                    ChapterNavEndButton(
                        label = stringResource(R.string.reader_next_chapter),
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        enabled = nextEnabled,
                        textColor = textColor,
                        onClick = onNext,
                        modifier = Modifier.weight(1f),
                        trailingIcon = true,
                    )
                }
            }
            item(key = "tail") { Spacer(Modifier.height(32.dp)) }
        }
    }
}

/**
 * 章末章节切换按钮：等宽并排，「上一章」图标在文字前、「下一章」图标在文字后（指向外侧）。
 * 配色由阅读器正文色 [textColor] 派生，而不是用 Material 主题色，保证纸色/夜间/图片背景
 * 主题下都与正文协调；不可用时整体降透明度并禁用点击。
 */
@Composable
private fun ChapterNavEndButton(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: Boolean = false,
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = textColor.copy(alpha = 0.08f),
            contentColor = textColor.copy(alpha = 0.90f),
            disabledContainerColor = textColor.copy(alpha = 0.04f),
            disabledContentColor = textColor.copy(alpha = 0.28f),
        ),
    ) {
        if (trailingIcon) {
            Text(label, fontSize = 14.sp, maxLines = 1)
            Spacer(Modifier.width(6.dp))
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        } else {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, fontSize = 14.sp, maxLines = 1)
        }
    }
}
