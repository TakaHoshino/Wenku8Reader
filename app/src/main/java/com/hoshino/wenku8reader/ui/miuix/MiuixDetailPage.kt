package com.hoshino.wenku8reader.ui.miuix

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hoshino.wenku8reader.R
import com.hoshino.wenku8reader.data.BookInfo
import com.hoshino.wenku8reader.data.JobStatus
import com.hoshino.wenku8reader.data.local.DEFAULT_SHELF
import com.hoshino.wenku8reader.data.local.WENKU8_SHELF
import com.hoshino.wenku8reader.ui.AppViewModelProvider
import com.hoshino.wenku8reader.ui.common.CoverImage
import com.hoshino.wenku8reader.ui.components.SkeletonBlock
import com.hoshino.wenku8reader.ui.components.SkeletonHost
import com.hoshino.wenku8reader.ui.detail.DetailViewModel
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val DetailWideBreakpoint = 840.dp

/**
 * MIUIX 书籍详情页——与 Material 版（`ui/detail/DetailScreen.kt`）**完全独立**。
 *
 * 形态照 HyperOS：小标题顶栏（返回 + 收藏）+ 信息卡（封面 / 作者 / 分类 / 状态 / 字数 / 标签）
 * + 主操作按钮 + 离线下载卡 + 简介卡。全部用 miuix 组件与 `MiuixTheme` 排版；
 * 收藏反馈在这里用 Toast 提示（与 MIUIX 存储页的做法一致），不再挂 M3 的 SnackbarHost。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MiuixDetailPage(
    onBack: () -> Unit,
    onRead: (Int) -> Unit,
    onOpenAuthor: (String) -> Unit,
    onOpenTag: (String) -> Unit,
    onOpenToc: (Int) -> Unit,
    vm: DetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val jobs by vm.downloadJobs.collectAsStateWithLifecycle()
    val job = jobs[vm.bookId]
    val info = ui.book
    val busy = job != null &&
        (job.status == JobStatus.RUNNING || job.status == JobStatus.PENDING)

    val context = LocalContext.current
    // 多书架：收藏前选择目标书架；取消收藏前也要确认（并指出它当前在哪个书架）。
    // pickingForRemoval 区分这两件事——两者共用同一个弹窗（需求要求复用同一样式）。
    var showShelfPicker by remember { mutableStateOf(false) }
    var pickingForRemoval by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        vm.favoriteMessages.collect { message ->
            Toast.makeText(context, message.asString(context), Toast.LENGTH_SHORT).show()
        }
    }
    MiuixSubPage(
        title = info?.title ?: stringResource(R.string.detail_title_default),
        onBack = onBack,
        // 详情页宽屏走双栏布局，保持通栏不居中限宽
        contentMaxWidth = null,
        actions = {
            // 收藏：五角星（已收藏——本地或网站书架——为实心 + 主题色，未收藏为空心星）；
            // 站方书架可用时它是弹窗里的一个复选框，没有第二个按钮。
            // 这里不复用 MiuixIconButton 是因为需要按状态改 tint
            top.yukonga.miuix.kmp.basic.IconButton(
                // 多书架开启 → 弹窗里勾选书架；关闭开关时走原来的"点一下即刻收藏/移出"
                onClick = {
                    if (ui.multiShelfEnabled) {
                        pickingForRemoval = ui.favoriteActive
                        showShelfPicker = true
                    } else {
                        vm.toggleLocalFavorite()
                    }
                },
            ) {
                Icon(
                    imageVector = if (ui.favoriteActive) {
                        Icons.Filled.Star
                    } else {
                        Icons.Filled.StarBorder
                    },
                    contentDescription = stringResource(R.string.detail_favorite),
                    tint = if (ui.favoriteActive) {
                        MiuixTheme.colorScheme.primary
                    } else {
                        MiuixTheme.colorScheme.onBackground
                    },
                )
            }
        },
    ) { inner ->
        val book = info
        when {
            ui.loading && book == null -> MiuixDetailSkeleton(
                Modifier.fillMaxSize().padding(inner),
            )

            book == null -> MiuixEmptyState(
                title = ui.error?.asString(context) ?: stringResource(R.string.error_book_info),
                error = true,
                icon = Icons.Filled.ErrorOutline,
                actionText = stringResource(R.string.action_retry),
                onAction = { vm.load() },
                modifier = Modifier.fillMaxSize().padding(inner),
            )

            else -> BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .padding(inner)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                if (maxWidth >= DetailWideBreakpoint) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        MiuixDetailMainColumn(
                            book = book,
                            hasProgress = ui.hasProgress,
                            onRead = { onRead(vm.bookId) },
                            onOpenToc = { onOpenToc(vm.bookId) },
                            onOpenAuthor = onOpenAuthor,
                            onOpenTag = onOpenTag,
                            modifier = Modifier.weight(1.15f),
                        )
                        Column(
                            modifier = Modifier.weight(0.85f),
                            verticalArrangement = Arrangement.spacedBy(13.dp),
                        ) {
                            MiuixDetailDescriptionCard(
                                book = book,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            MiuixDownloadCard(
                                busy = busy,
                                status = job?.status,
                                progress = job?.progress ?: 0f,
                                filePath = job?.filePath,
                                error = job?.error,
                                onDownload = vm::download,
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(13.dp),
                    ) {
                        Spacer(Modifier.height(2.dp))
                        MiuixDetailMainColumn(
                            book = book,
                            hasProgress = ui.hasProgress,
                            onRead = { onRead(vm.bookId) },
                            onOpenToc = { onOpenToc(vm.bookId) },
                            onOpenAuthor = onOpenAuthor,
                            onOpenTag = onOpenTag,
                        )
                        MiuixDownloadCard(
                            busy = busy,
                            status = job?.status,
                            progress = job?.progress ?: 0f,
                            filePath = job?.filePath,
                            error = job?.error,
                            onDownload = vm::download,
                        )
                        MiuixDetailDescriptionCard(book = book)
                    }
                }
                Spacer(Modifier.height(24.dp + LocalFloatingBarInset.current))
            }
        }
    }

    if (showShelfPicker) {
        MiuixShelfPicker(
            title = stringResource(
                if (pickingForRemoval) R.string.shelf_picker_remove_title
                else R.string.shelf_picker_add_title,
            ),
            shelves = ui.shelves,
            // 收藏默认预勾选默认书架（不挑就直接进默认，沿用旧习惯）；
            // 但"只在网站书架里"的书不能预勾默认，否则点确定会顺手多出一个本地收藏
            initial = when {
                ui.inLocalLibrary -> ui.currentShelves
                ui.inSiteShelf -> emptySet()
                else -> setOf(DEFAULT_SHELF)
            },
            confirmLabel = stringResource(R.string.action_confirm),
            // 取消收藏：全部取消勾选 = 完全取消收藏，此时确认按钮改叫"取消收藏"
            emptyConfirmLabel = if (pickingForRemoval) {
                stringResource(R.string.shelf_picker_remove_title)
            } else {
                null
            },
            message = if (pickingForRemoval) stringResource(R.string.shelf_picker_remove_message) else null,
            // 站方书架就是这个弹窗里的一个复选框：勾选/取消会走真实的站点加入 / 移出请求
            siteShelfName = if (ui.siteShelfAvailable) WENKU8_SHELF else null,
            siteShelfInitial = ui.inSiteShelf,
            onDismiss = { showShelfPicker = false },
            onConfirm = { result ->
                showShelfPicker = false
                vm.applyFavorite(result.shelves, result.siteShelf)
            },
        )
    }
}

/**
 * MIUIX 详情页骨架：信息卡（封面 110×156 + 标题 / 作者 / 三行信息 + 标签）+ 主按钮 + 下载卡 + 简介卡。
 * 宽屏与真实页面一样按 1.15 : 0.85 双列排布；加载完成后内容在原位出现、不跳动。
 */
@Composable
private fun MiuixDetailSkeleton(modifier: Modifier = Modifier) {
    SkeletonHost {
        BoxWithConstraints(
            modifier = modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            if (maxWidth >= DetailWideBreakpoint) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        Modifier.weight(1.15f),
                        verticalArrangement = Arrangement.spacedBy(13.dp),
                    ) {
                        MiuixDetailInfoCardSkeleton()
                        MiuixDetailPrimaryButtonSkeleton()
                    }
                    Column(
                        Modifier.weight(0.85f),
                        verticalArrangement = Arrangement.spacedBy(13.dp),
                    ) {
                        MiuixDetailDescriptionSkeleton()
                        MiuixDownloadCardSkeleton()
                    }
                }
                Spacer(Modifier.height(24.dp))
            } else {
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(13.dp),
                ) {
                    MiuixDetailInfoCardSkeleton()
                    MiuixDetailPrimaryButtonSkeleton()
                    MiuixDownloadCardSkeleton()
                    MiuixDetailDescriptionSkeleton()
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun MiuixDetailInfoCardSkeleton() {
    MiuixSection {
        Row(Modifier.fillMaxWidth().padding(14.dp)) {
            SkeletonBlock(height = 156.dp, width = 110.dp, shape = RoundedCornerShape(12.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                SkeletonBlock(height = 20.dp, modifier = Modifier.fillMaxWidth(0.8f))
                Spacer(Modifier.height(10.dp))
                SkeletonBlock(height = 14.dp, modifier = Modifier.fillMaxWidth(0.45f))
                Spacer(Modifier.height(10.dp))
                SkeletonBlock(height = 13.dp, width = 100.dp)
                Spacer(Modifier.height(8.dp))
                SkeletonBlock(height = 13.dp, width = 84.dp)
                Spacer(Modifier.height(8.dp))
                SkeletonBlock(height = 13.dp, width = 92.dp)
            }
        }
        Row(
            Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(4) {
                SkeletonBlock(height = 24.dp, width = 44.dp, shape = RoundedCornerShape(percent = 50))
            }
        }
    }
}

@Composable
private fun MiuixDetailPrimaryButtonSkeleton() {
    SkeletonBlock(
        height = 52.dp,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
    )
}

@Composable
private fun MiuixDetailDescriptionSkeleton() {
    MiuixSection {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            SkeletonBlock(height = 14.dp, width = 64.dp)
            Spacer(Modifier.height(12.dp))
            repeat(4) { i ->
                SkeletonBlock(
                    height = 13.dp,
                    modifier = Modifier.fillMaxWidth(if (i == 3) 0.55f else 1f),
                )
                if (i < 3) Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun MiuixDownloadCardSkeleton() {
    MiuixSection {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            SkeletonBlock(height = 15.dp, width = 88.dp)
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                repeat(2) {
                    SkeletonBlock(
                        height = 44.dp,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MiuixDetailMainColumn(
    book: BookInfo,
    hasProgress: Boolean,
    onRead: () -> Unit,
    onOpenToc: () -> Unit,
    onOpenAuthor: (String) -> Unit,
    onOpenTag: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        MiuixDetailInfoCard(
            info = book,
            onOpenAuthor = onOpenAuthor,
            onOpenTag = onOpenTag,
        )

        // 主操作：HyperOS 主题蓝实心按钮（默认 Button 是灰底，会和下面的次按钮同权重）
        Button(
            onClick = onRead,
            colors = ButtonDefaults.buttonColorsPrimary(),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(
                    if (hasProgress) R.string.detail_continue_reading
                    else R.string.detail_start_reading,
                ),
            )
        }

        // 次操作：无底色文本按钮。miuix 的 TextButton 其实是灰底填充按钮，
        // 放在主按钮下面会看起来像第二个主按钮（两个灰块）。
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenToc)
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.detail_toc),
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.primary,
            )
        }

    }
}

@Composable
private fun MiuixDetailDescriptionCard(
    book: BookInfo,
    modifier: Modifier = Modifier,
) {
    MiuixSection(
        title = stringResource(R.string.detail_description),
        modifier = modifier,
    ) {
        Text(
            text = book.description.ifEmpty {
                stringResource(R.string.detail_no_description)
            },
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceContainer,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

/** 信息卡：封面 + 书名 / 作者 / 分类 / 状态 / 字数 + 标签流式排布。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MiuixDetailInfoCard(
    info: BookInfo,
    onOpenAuthor: (String) -> Unit,
    onOpenTag: (String) -> Unit,
) {
    MiuixSection {
        Row(Modifier.fillMaxWidth().padding(14.dp)) {
            CoverImage(
                url = info.coverUrl,
                width = 110.dp,
                height = 156.dp,
                contentDescription = stringResource(R.string.detail_cover),
                cornerRadius = 12.dp,
                crossfade = true,
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = info.title,
                    style = MiuixTheme.textStyles.title3,
                    color = MiuixTheme.colorScheme.onSurfaceContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                val hasAuthor = info.author.isNotBlank()
                Text(
                    text = stringResource(
                        R.string.detail_author,
                        info.author.ifEmpty { "-" },
                    ),
                    style = MiuixTheme.textStyles.body2,
                    color = if (hasAuthor) {
                        MiuixTheme.colorScheme.primary
                    } else {
                        MiuixTheme.colorScheme.onSurfaceSecondary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .let { if (hasAuthor) it.clickable { onOpenAuthor(info.author) } else it }
                        .padding(vertical = 2.dp),
                )
                DetailInfoLine(stringResource(R.string.detail_category, info.category.ifEmpty { "-" }))
                DetailInfoLine(stringResource(R.string.detail_status, info.status.ifEmpty { "-" }))
                DetailInfoLine(stringResource(R.string.detail_word_count, info.wordCount.ifEmpty { "-" }))
            }
        }
        if (info.tags.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                info.tags.forEach { tag ->
                    Text(
                        text = tag,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.12f))
                            .clickable { onOpenTag(tag) }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailInfoLine(text: String) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.footnote1,
        color = MiuixTheme.colorScheme.onSurfaceSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** 离线下载卡：TXT / EPUB 两个 miuix 按钮 + 任务状态/进度。 */
@Composable
private fun MiuixDownloadCard(
    busy: Boolean,
    status: JobStatus?,
    progress: Float,
    filePath: String?,
    error: String?,
    onDownload: (String) -> Unit,
) {
    MiuixSection(title = stringResource(R.string.detail_offline_download)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = { onDownload("txt") },
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.detail_format_txt)) }
                Button(
                    onClick = { onDownload("epub") },
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.detail_format_epub)) }
            }

            Card(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                cornerRadius = 12.dp,
                insideMargin = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 12.dp,
                    vertical = 10.dp,
                ),
                colors = CardDefaults.defaultColors(
                    color = MiuixTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MiuixTheme.colorScheme.onSurfaceContainer,
                ),
            ) {
                when (status) {
                    JobStatus.RUNNING -> Column {
                        LinearProgressIndicator(
                            progress = progress,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(6.dp))
                        DetailInfoLine(
                            stringResource(
                                R.string.detail_downloading,
                                (progress * 100).toInt(),
                            ),
                        )
                    }

                    JobStatus.PENDING -> DetailInfoLine(stringResource(R.string.detail_queued))

                    JobStatus.DONE -> Text(
                        text = stringResource(R.string.detail_saved, filePath ?: ""),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.primary,
                    )

                    JobStatus.FAILED -> Text(
                        text = stringResource(R.string.detail_failed, error ?: "-"),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.error,
                    )

                    JobStatus.CANCELLED -> Text(
                        text = stringResource(R.string.detail_cancelled),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.error,
                    )

                    null -> DetailInfoLine(stringResource(R.string.detail_download_hint))
                }
            }
        }
    }
}
