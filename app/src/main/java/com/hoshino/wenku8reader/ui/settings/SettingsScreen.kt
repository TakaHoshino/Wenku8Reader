package com.hoshino.wenku8reader.ui.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hoshino.wenku8reader.R
import com.hoshino.wenku8reader.Wenku8Application
import com.hoshino.wenku8reader.data.UpdateCenter
import com.hoshino.wenku8reader.di.AppContainer
import com.hoshino.wenku8reader.ui.AppViewModelProvider
import com.hoshino.wenku8reader.ui.components.ExpressiveScaffold
import com.hoshino.wenku8reader.ui.components.ExpressiveLargeTopAppBar
import com.hoshino.wenku8reader.ui.components.rememberExpressiveScrollBehavior
import com.hoshino.wenku8reader.ui.components.ExpressiveTopAppBar
import com.hoshino.wenku8reader.ui.components.SegmentedColumn
import com.hoshino.wenku8reader.ui.components.SegmentedListItem
import com.hoshino.wenku8reader.ui.update.UpdateDialogHost
import com.hoshino.wenku8reader.ui.navigation.PadListContentWidth
import com.hoshino.wenku8reader.ui.navigation.isPadWidth
import com.hoshino.wenku8reader.ui.miuix.LocalFloatingBarInset

/**
 * 设置页（主 Tab 之一）。参考 SukiSU-Ultra 的 SettingsMaterial：
 * surfaceBright 分组卡片（SegmentedColumn）+ 折叠大顶栏。
 *
 * **PiliPlus 模式（2026-09 起）**：本页只放「分类入口」，具体设置项在各分类的二级页
 * （`AppearanceSettingsPage` / `NetworkSettingsPage` / `UpdateSettingsPage` /
 * `ExperimentalSettingsPage` / `StorageSettingsPage`），参考 PiliPlus
 * `pages/setting/view.dart` 的「分类 + 副标题 + 箭头 → 二级页」结构。
 * MIUIX 风格有各自独立的分类页（`ui/miuix/`），两套 UI 不共用。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsPage(
    onOpenAppearance: () -> Unit,
    onOpenReading: () -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenUpdate: () -> Unit,
    onOpenExperimental: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenStorageSettings: () -> Unit,
    onOpenAccount: () -> Unit,
    vm: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val rs by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val version = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull()
    }

    // 更新检查（应用级单例）
    val updateCenter = remember(context) { context.appContainer.updateCenter }
    val updateState by updateCenter.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        updateCenter.notices.collect { msg -> android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show() }
    }
    // 可折叠大顶栏（M3 LargeFlexibleTopAppBar）：下滑收起为紧凑小顶栏。
    // Pad 双栏下不用外层大顶栏（「设置」标题由左栏自己绘制，与右栏页标题同行）。
    val pad = isPadWidth()
    val topBarScrollBehavior = rememberExpressiveScrollBehavior()
    ExpressiveScaffold(
        topBar = {
            if (!pad) {
                ExpressiveLargeTopAppBar(
                    title = stringResource(R.string.tab_settings),
                    scrollBehavior = topBarScrollBehavior,
                    windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                )
            }
        },
        contentWindowInsets = if (pad) {
            WindowInsets(0, 0, 0, 0)
        } else {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        },
        contentMaxWidth = if (pad) null else PadListContentWidth,
    ) { inner ->
        if (pad) {
            // Pad 宽屏双栏：左栏自带「设置」大标题，右侧以 embedded 模式内嵌所选分类页
            //（隐藏返回箭头、解除限宽；key(selected) 让切换分类时滚动位置重置）
            var selected by rememberSaveable { mutableStateOf(SETTINGS_CATEGORY_APPEARANCE) }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(inner),
            ) {
                Column(
                    modifier = Modifier
                        .width(300.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = stringResource(R.string.tab_settings),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 12.dp),
                    )
                    SettingsCategoryPane(
                        selected = selected,
                        onSelect = { selected = it },
                        accountLoginEnabled = rs.effectiveAccountLoginEnabled,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                // 分隔线
                Box(
                    Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .padding(vertical = 8.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant),
                )
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    key(selected) {
                        when (selected) {
                            SETTINGS_CATEGORY_APPEARANCE -> AppearanceSettingsPage(onBack = {}, embedded = true)
                            SETTINGS_CATEGORY_READING -> CustomizationScreen(onBack = {}, embedded = true)
                            SETTINGS_CATEGORY_NETWORK -> NetworkSettingsPage(onBack = {}, embedded = true)
                            SETTINGS_CATEGORY_UPDATE -> UpdateSettingsPage(onBack = {}, embedded = true)
                            SETTINGS_CATEGORY_STORAGE -> StorageSettingsPage(onBack = {}, embedded = true)
                            SETTINGS_CATEGORY_EXPERIMENTAL -> ExperimentalSettingsPage(onBack = {}, embedded = true)
                            SETTINGS_CATEGORY_ABOUT -> com.hoshino.wenku8reader.ui.about.AboutScreen(onBack = {}, embedded = true)
                            SETTINGS_CATEGORY_ACCOUNT -> {
                                if (rs.effectiveAccountLoginEnabled) {
                                    com.hoshino.wenku8reader.ui.account.AccountScreen(onBack = {}, embedded = true)
                                } else {
                                    // 账户开关关闭：与手机版一致，只读「内置账户」说明，不出现网站登录按钮
                                    Column(
                                        Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState()),
                                    ) {
                                        Spacer(Modifier.height(20.dp))
                                        AccountSection(rs = rs, vm = vm, onOpenAccount = {})
                                        Spacer(Modifier.height(24.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .nestedScroll(topBarScrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState()),
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                com.hoshino.wenku8reader.ui.components.LocalExpressivePageTitle provides stringResource(R.string.tab_settings),
            ) {
            // 账号（说明性） + 各分类入口
            AccountSection(rs = rs, vm = vm, onOpenAccount = onOpenAccount)
            CategoryEntriesSection(
                version = version,
                onOpenAppearance = onOpenAppearance,
                onOpenReading = onOpenReading,
                onOpenNetwork = onOpenNetwork,
                onOpenUpdate = onOpenUpdate,
                onOpenExperimental = onOpenExperimental,
                onOpenStorageSettings = onOpenStorageSettings,
                onOpenAbout = onOpenAbout,
            )
            }

            Spacer(Modifier.height(24.dp + LocalFloatingBarInset.current))
        }
        }
    }

    // 更新对话框（立即更新 / 稍后提醒 / 跳过该版本）
    UpdateDialogHost(
        state = updateState,
        currentVersionName = updateCenter.currentVersionName,
        onUpdate = updateCenter::download,
        onLater = updateCenter::later,
        onSkip = updateCenter::skip,
    )
}

/**
 * 分类入口分组（设置主页的核心）：每行 = 分类名 + 一句话说明 + 箭头，点击进对应二级页。
 * 顺序与 MIUIX 版保持一致，方便两套风格对照维护。
 */
@Composable
private fun CategoryEntriesSection(
    version: String?,
    onOpenAppearance: () -> Unit,
    onOpenReading: () -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenUpdate: () -> Unit,
    onOpenExperimental: () -> Unit,
    onOpenStorageSettings: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    SegmentedColumn(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
        items = listOf(
            {
                CategoryEntry(
                    icon = Icons.Filled.DarkMode,
                    title = stringResource(R.string.settings_section_appearance),
                    summary = stringResource(R.string.settings_category_appearance_summary),
                    onClick = onOpenAppearance,
                )
            },
            {
                CategoryEntry(
                    icon = Icons.Filled.Tune,
                    title = stringResource(R.string.settings_section_reading),
                    summary = stringResource(R.string.settings_category_reading_summary),
                    onClick = onOpenReading,
                )
            },
            {
                CategoryEntry(
                    icon = Icons.Filled.Public,
                    title = stringResource(R.string.settings_section_network),
                    summary = stringResource(R.string.settings_category_network_summary),
                    onClick = onOpenNetwork,
                )
            },
            {
                CategoryEntry(
                    icon = Icons.Filled.SystemUpdate,
                    title = stringResource(R.string.settings_section_update),
                    summary = stringResource(R.string.settings_category_update_summary),
                    onClick = onOpenUpdate,
                )
            },
            {
                CategoryEntry(
                    icon = Icons.Filled.Storage,
                    title = stringResource(R.string.settings_section_storage),
                    summary = stringResource(R.string.settings_category_storage_summary),
                    onClick = onOpenStorageSettings,
                )
            },
            {
                CategoryEntry(
                    icon = Icons.Filled.Animation,
                    title = stringResource(R.string.settings_section_experimental),
                    summary = stringResource(R.string.settings_category_experimental_summary),
                    onClick = onOpenExperimental,
                )
            },
            {
                CategoryEntry(
                    icon = Icons.Filled.Info,
                    title = stringResource(R.string.settings_section_about),
                    summary = stringResource(R.string.settings_category_about_summary),
                    onClick = onOpenAbout,
                )
            },
        ),
    )
}

@Composable
private fun CategoryEntry(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    summary: String,
    onClick: () -> Unit,
) {
    SegmentedListItem(
        onClick = onClick,
        leadingContent = { Icon(icon, contentDescription = null) },
        headlineContent = { Text(title) },
        supportingContent = { Text(summary) },
        trailingContent = {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        },
    )
}

// ------------------------------------------------------------------ //

/**
 * 分类二级页的公共骨架：大顶栏（带返回）+ 可滚动内容。
 *
 * [embedded] = true 时作为 Pad 双栏设置的右栏嵌入使用：不渲染顶栏（分类标题由本骨架
 * 以与左栏「设置」相同样式绘制在同一行高处）、隐藏返回箭头、解除 840dp 限宽。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryPageScaffold(
    title: String,
    onBack: () -> Unit,
    embedded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scrollBehavior = rememberExpressiveScrollBehavior()
    ExpressiveScaffold(
        topBar = {
            ExpressiveLargeTopAppBar(
                title = title,
                navigationIcon = {
                    if (!embedded) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                            )
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = if (embedded) {
            WindowInsets(0, 0, 0, 0)
        } else {
            WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
            )
        },
        contentMaxWidth = if (embedded) null else PadListContentWidth,
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(4.dp))
            androidx.compose.runtime.CompositionLocalProvider(
                com.hoshino.wenku8reader.ui.components.LocalExpressivePageTitle provides title,
            ) { content() }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** 外观与主题（含通用/触觉：都属于"观感"这一类）。 */
@Composable
fun AppearanceSettingsPage(
    onBack: () -> Unit,
    embedded: Boolean = false,
    vm: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val rs by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    CategoryPageScaffold(
        title = stringResource(R.string.settings_section_appearance),
        onBack = onBack,
        embedded = embedded,
    ) {
        AppearanceSection(rs = rs, vm = vm, context = context)
        if (!rs.dynamicColor) {
            ManualColorSection(rs = rs, vm = vm)
        }
        BottomBarSection(rs = rs, vm = vm)
        GeneralSection(rs = rs, vm = vm)
        if (rs.hapticsEnabled) {
            HapticsStrengthSection(rs = rs, vm = vm)
        }
    }
}

/** 网络（主站镜像切换）。 */
@Composable
fun NetworkSettingsPage(
    onBack: () -> Unit,
    embedded: Boolean = false,
    vm: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val rs by vm.ui.collectAsStateWithLifecycle()
    CategoryPageScaffold(
        title = stringResource(R.string.settings_section_network),
        onBack = onBack,
        embedded = embedded,
    ) {
        NetworkSection(rs = rs, vm = vm)
    }
}

/** 更新（启动检查 / 通道 / 更新源 / 手动检查）。 */
@Composable
fun UpdateSettingsPage(
    onBack: () -> Unit,
    embedded: Boolean = false,
    vm: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val rs by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val version = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull()
    }
    val updateCenter = remember(context) { context.appContainer.updateCenter }
    LaunchedEffect(Unit) {
        updateCenter.notices.collect { msg ->
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    CategoryPageScaffold(
        title = stringResource(R.string.settings_section_update),
        onBack = onBack,
        embedded = embedded,
    ) {
        UpdateSection(rs = rs, vm = vm, version = version, updateCenter = updateCenter)
    }
}

/** 实验性（实验性总开关与账户状态；悬浮底栏/液态玻璃已移至外观分类）。 */
@Composable
fun ExperimentalSettingsPage(
    onBack: () -> Unit,
    embedded: Boolean = false,
    vm: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val rs by vm.ui.collectAsStateWithLifecycle()
    CategoryPageScaffold(
        title = stringResource(R.string.settings_section_experimental),
        onBack = onBack,
        embedded = embedded,
    ) {
        ExperimentalSection(rs = rs, vm = vm)
    }
}

// ------------------------------------------------------------------ //
// 顶栏 / 缓存管理
// ------------------------------------------------------------------ //


/**
 * 递归解包 ContextWrapper 找宿主 Activity。
 *
 * `LocalContext` 通常是 Activity，但在预览/测试或被包装的 Context 场景下不是，
 * 直接 `as? Activity` 会静默失败（语言切换后既不重建也无提示）。
 */
internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** 应用级单例容器：设置页需要直接读更新中心与网络客户端（二者由 Application 持有）。 */
private val Context.appContainer: AppContainer
    get() = (applicationContext as Wenku8Application).container

// ------------------------------------------------------------------ //
// Pad 双栏设置：分类 ID + 左侧分类栏
// ------------------------------------------------------------------ //

private const val SETTINGS_CATEGORY_ACCOUNT = "account"
private const val SETTINGS_CATEGORY_APPEARANCE = "appearance"
private const val SETTINGS_CATEGORY_READING = "reading"
private const val SETTINGS_CATEGORY_NETWORK = "network"
private const val SETTINGS_CATEGORY_UPDATE = "update"
private const val SETTINGS_CATEGORY_STORAGE = "storage"
private const val SETTINGS_CATEGORY_EXPERIMENTAL = "experimental"
private const val SETTINGS_CATEGORY_ABOUT = "about"

/** 左侧分类栏的单行数据。 */
private data class SettingsCategoryItem(
    val id: String,
    val icon: ImageVector,
    val label: String,
    val summary: String,
)

/**
 * Pad 双栏设置的左侧分类栏（对齐 Pixel 平板设置的导航面板）：
 * 搜索式宽列 + 「标题 + 一句话摘要」的行，选中态用 secondaryContainer 圆角胶囊高亮，
 * 高亮行撑满整列宽度。
 */
@Composable
private fun SettingsCategoryPane(
    selected: String,
    onSelect: (String) -> Unit,
    /** 「实验性 → 账户登录」开关状态：关闭时账户行变为只读「内置账户」，不可点击。 */
    accountLoginEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val accountItem = if (accountLoginEnabled) {
        SettingsCategoryItem(
            SETTINGS_CATEGORY_ACCOUNT,
            Icons.Filled.AccountCircle,
            stringResource(R.string.settings_account_login),
            stringResource(R.string.account_tap_login),
        )
    } else {
        SettingsCategoryItem(
            SETTINGS_CATEGORY_ACCOUNT,
            Icons.Filled.AccountCircle,
            stringResource(R.string.settings_builtin_account),
            stringResource(R.string.settings_account_builtin_desc),
        )
    }
    val items = listOf(
        accountItem,
        SettingsCategoryItem(
            SETTINGS_CATEGORY_APPEARANCE,
            Icons.Filled.DarkMode,
            stringResource(R.string.settings_section_appearance),
            stringResource(R.string.settings_category_appearance_summary),
        ),
        SettingsCategoryItem(
            SETTINGS_CATEGORY_READING,
            Icons.Filled.Tune,
            stringResource(R.string.settings_section_reading),
            stringResource(R.string.settings_category_reading_summary),
        ),
        SettingsCategoryItem(
            SETTINGS_CATEGORY_NETWORK,
            Icons.Filled.Public,
            stringResource(R.string.settings_section_network),
            stringResource(R.string.settings_category_network_summary),
        ),
        SettingsCategoryItem(
            SETTINGS_CATEGORY_UPDATE,
            Icons.Filled.SystemUpdate,
            stringResource(R.string.settings_section_update),
            stringResource(R.string.settings_category_update_summary),
        ),
        SettingsCategoryItem(
            SETTINGS_CATEGORY_STORAGE,
            Icons.Filled.Storage,
            stringResource(R.string.settings_section_storage),
            stringResource(R.string.settings_category_storage_summary),
        ),
        SettingsCategoryItem(
            SETTINGS_CATEGORY_EXPERIMENTAL,
            Icons.Filled.Animation,
            stringResource(R.string.settings_section_experimental),
            stringResource(R.string.settings_category_experimental_summary),
        ),
        SettingsCategoryItem(
            SETTINGS_CATEGORY_ABOUT,
            Icons.Filled.Info,
            stringResource(R.string.settings_section_about),
            stringResource(R.string.settings_category_about_summary),
        ),
    )
    Column(
        modifier
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items.forEach { item ->
            val isSelected = item.id == selected
            // 账户开关关闭时「内置账户」行不可点击（与手机版 AccountSection 行为一致）
            val clickable = item.id != SETTINGS_CATEGORY_ACCOUNT || accountLoginEnabled
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        if (isSelected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            Color.Transparent
                        },
                    )
                    .clickable(enabled = clickable) { onSelect(item.id) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    item.icon,
                    contentDescription = null,
                    tint = if (isSelected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        item.label,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                    )
                    Text(
                        item.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

