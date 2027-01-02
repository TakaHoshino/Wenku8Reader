package com.hoshino.wenku8reader.ui.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hoshino.wenku8reader.R
import com.hoshino.wenku8reader.ui.AppViewModelProvider
import com.hoshino.wenku8reader.ui.navigation.isPadWidth
import com.hoshino.wenku8reader.ui.settings.SettingsViewModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * MIUIX 设置主页——**只放分类入口**（PiliPlus 模式，参考其 `pages/setting/view.dart`：
 * 主页是「分类 + 副标题 + 箭头」的列表，具体设置项都在各分类的二级页）。
 *
 * 与 Material 版设置页完全独立（后者仍是单页内联分组，见 §5.6 的约定）。
 * 逻辑（设置读写、更新检查）复用同一个 [SettingsViewModel] 与 `UpdateCenter`。
 */
@Composable
fun MiuixSettingsPage(
    onOpenAppearance: () -> Unit,
    onOpenReading: () -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenUpdate: () -> Unit,
    onOpenStorageSettings: () -> Unit,
    onOpenExperimental: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenAccount: () -> Unit,
    vm: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val rs by vm.ui.collectAsStateWithLifecycle()
    if (isPadWidth()) {
        // Pad 宽屏双栏：不挂 MiuixPage 大顶栏——「设置」由左栏自己绘制，
        // 与右栏内嵌分类页的大标题保持在同一行（对齐小米平板真实设置）。
        var selected by androidx.compose.runtime.saveable.rememberSaveable {
            androidx.compose.runtime.mutableStateOf(MIUIX_SETTINGS_APPEARANCE)
        }
        Row(
            Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.surface)
                .statusBarsPadding(),
        ) {
            Column(
                Modifier
                    .width(300.dp)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = stringResource(R.string.tab_settings),
                    style = MiuixTheme.textStyles.title2,
                    color = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 26.dp, top = 20.dp, bottom = 8.dp),
                )
                MiuixSettingsCategoryPane(
                    selected = selected,
                    onSelect = { selected = it },
                    accountLoginEnabled = rs.effectiveAccountLoginEnabled,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Box(
                Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp)
                    .background(MiuixTheme.colorScheme.outline),
            )
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                androidx.compose.runtime.key(selected) {
                    when (selected) {
                        MIUIX_SETTINGS_ACCOUNT -> {
                            if (rs.effectiveAccountLoginEnabled) {
                                MiuixAccountPage(onBack = {}, embedded = true)
                            } else {
                                // 账户开关关闭：与手机版一致，只读「内置账户」说明，不出现网站登录按钮
                                Column(
                                    Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState()),
                                ) {
                                    Spacer(Modifier.height(20.dp))
                                    Column(Modifier.padding(horizontal = 16.dp)) {
                                        MiuixSection(title = stringResource(R.string.settings_section_account)) {
                                            MiuixRow(
                                                title = stringResource(R.string.settings_builtin_account),
                                                summary = stringResource(R.string.settings_account_builtin_desc),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        MIUIX_SETTINGS_APPEARANCE -> MiuixAppearancePage(onBack = {}, embedded = true)
                        MIUIX_SETTINGS_READING -> MiuixCustomizationPage(onBack = {}, embedded = true)
                        MIUIX_SETTINGS_NETWORK -> MiuixNetworkPage(onBack = {}, embedded = true)
                        MIUIX_SETTINGS_UPDATE -> MiuixUpdatePage(onBack = {}, embedded = true)
                        MIUIX_SETTINGS_STORAGE -> MiuixStoragePage(onBack = {}, embedded = true)
                        MIUIX_SETTINGS_EXPERIMENTAL -> MiuixExperimentalPage(onBack = {}, embedded = true)
                        MIUIX_SETTINGS_ABOUT -> MiuixAboutPage(onBack = {}, embedded = true)
                    }
                }
            }
        }
        return
    }
    MiuixPage(
        title = stringResource(R.string.tab_settings),
        // 设置页不放下载图标（下载入口在探索页/书架页已有）
        actions = { },
        contentMaxWidth = com.hoshino.wenku8reader.ui.navigation.PadListContentWidth,
    ) { inner ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(inner)
                // 卡片横向留白：此前没有这一层 padding，分组卡片直接贴到屏幕左右边缘
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(4.dp))
            MiuixSection(title = stringResource(R.string.settings_section_account)) {
                // 账户开关关闭（默认）时与引入本功能之前完全一致：只读说明行、不可点击
                if (!rs.effectiveAccountLoginEnabled) {
                    MiuixRow(
                        title = stringResource(R.string.settings_builtin_account),
                        summary = stringResource(R.string.settings_account_builtin_desc),
                    )
                } else {
                    // 开启后摘要随登录状态变化，点击进账户二级页
                    val username by vm.accountUsername.collectAsStateWithLifecycle()
                    MiuixArrowRow(
                        title = stringResource(R.string.settings_account_login),
                        summary = username?.let { stringResource(R.string.account_logged_in, it) }
                            ?: stringResource(R.string.account_tap_login),
                        onClick = onOpenAccount,
                    )
                }
            }
            Spacer(Modifier.height(13.dp))
            // 各分类入口（点击进二级页）
            MiuixSection {
                MiuixArrowRow(
                    title = stringResource(R.string.settings_section_appearance),
                    summary = stringResource(R.string.settings_category_appearance_summary),
                    icon = Icons.Filled.DarkMode,
                    iconColor = Color(0xFF5B7CFA),
                    onClick = onOpenAppearance,
                )
                MiuixRowDivider()
                MiuixArrowRow(
                    title = stringResource(R.string.settings_section_reading),
                    summary = stringResource(R.string.settings_category_reading_summary),
                    icon = Icons.Filled.Tune,
                    iconColor = Color(0xFF28C76F),
                    onClick = onOpenReading,
                )
                MiuixRowDivider()
                MiuixArrowRow(
                    title = stringResource(R.string.settings_section_network),
                    summary = stringResource(R.string.settings_category_network_summary),
                    icon = Icons.Filled.Public,
                    iconColor = Color(0xFF3482FF),
                    onClick = onOpenNetwork,
                )
                MiuixRowDivider()
                MiuixArrowRow(
                    title = stringResource(R.string.settings_section_update),
                    summary = stringResource(R.string.settings_category_update_summary),
                    icon = Icons.Filled.SystemUpdate,
                    iconColor = Color(0xFFFF8D28),
                    onClick = onOpenUpdate,
                )
                MiuixRowDivider()
                MiuixArrowRow(
                    title = stringResource(R.string.settings_section_storage),
                    summary = stringResource(R.string.settings_category_storage_summary),
                    icon = Icons.Filled.Storage,
                    iconColor = Color(0xFF00BFA5),
                    onClick = onOpenStorageSettings,
                )
                MiuixRowDivider()
                MiuixArrowRow(
                    title = stringResource(R.string.settings_section_experimental),
                    summary = stringResource(R.string.settings_category_experimental_summary),
                    icon = Icons.Filled.Animation,
                    iconColor = Color(0xFF9B59D0),
                    onClick = onOpenExperimental,
                )
                MiuixRowDivider()
                MiuixArrowRow(
                    title = stringResource(R.string.settings_section_about),
                    summary = stringResource(R.string.settings_category_about_summary),
                    icon = Icons.Filled.Info,
                    iconColor = Color(0xFFFF5B7F),
                    onClick = onOpenAbout,
                )
            }
            Spacer(Modifier.height(24.dp + LocalFloatingBarInset.current))
        }
    }

    // 更新弹窗由 `MainScaffold` 全局统一承载（MIUIX 下走 miuix WindowDialog），
    // 这里不再重复挂一个宿主——否则同一次更新会叠出两个弹窗。
}

// ------------------------------------------------------------------ //
// Pad 双栏设置：分类 ID + 左侧分类栏（HyperOS 观感：胶囊行 + 主色高亮）
// ------------------------------------------------------------------ //

private const val MIUIX_SETTINGS_ACCOUNT = "account"
private const val MIUIX_SETTINGS_APPEARANCE = "appearance"
private const val MIUIX_SETTINGS_READING = "reading"
private const val MIUIX_SETTINGS_NETWORK = "network"
private const val MIUIX_SETTINGS_UPDATE = "update"
private const val MIUIX_SETTINGS_STORAGE = "storage"
private const val MIUIX_SETTINGS_EXPERIMENTAL = "experimental"
private const val MIUIX_SETTINGS_ABOUT = "about"

/** 左侧分类栏的单行数据。 */
private data class MiuixSettingsCategoryItem(
    val id: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val label: String,
    /** 澎湃OS 设置主页风格的彩色圆角方块底色。 */
    val color: Color,
)

/**
 * Pad 双栏设置的左侧分类栏（对齐小米平板真实设置）：
 * 无卡片、无分隔线的纯列表，直接铺在页面背景上；
 * 每行「彩色圆角方块 + 白色图标」（配色同手机版设置主页）+ 分类名，
 * 选中行以主色浅底圆角高亮。
 */
@Composable
private fun MiuixSettingsCategoryPane(
    selected: String,
    onSelect: (String) -> Unit,
    /** 「实验性 → 账户登录」开关状态：关闭时账户行变为只读「内置账户」，不可点击。 */
    accountLoginEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val accountItem = if (accountLoginEnabled) {
        MiuixSettingsCategoryItem(
            MIUIX_SETTINGS_ACCOUNT,
            Icons.Filled.AccountCircle,
            stringResource(R.string.settings_account_login),
            Color(0xFF3482FF),
        )
    } else {
        MiuixSettingsCategoryItem(
            MIUIX_SETTINGS_ACCOUNT,
            Icons.Filled.AccountCircle,
            stringResource(R.string.settings_builtin_account),
            Color(0xFF8E8E93),
        )
    }
    val items = listOf(
        accountItem,
        MiuixSettingsCategoryItem(
            MIUIX_SETTINGS_APPEARANCE,
            Icons.Filled.DarkMode,
            stringResource(R.string.settings_section_appearance),
            Color(0xFF5B7CFA),
        ),
        MiuixSettingsCategoryItem(
            MIUIX_SETTINGS_READING,
            Icons.Filled.Tune,
            stringResource(R.string.settings_section_reading),
            Color(0xFF28C76F),
        ),
        MiuixSettingsCategoryItem(
            MIUIX_SETTINGS_NETWORK,
            Icons.Filled.Public,
            stringResource(R.string.settings_section_network),
            Color(0xFF3482FF),
        ),
        MiuixSettingsCategoryItem(
            MIUIX_SETTINGS_UPDATE,
            Icons.Filled.SystemUpdate,
            stringResource(R.string.settings_section_update),
            Color(0xFFFF8D28),
        ),
        MiuixSettingsCategoryItem(
            MIUIX_SETTINGS_STORAGE,
            Icons.Filled.Storage,
            stringResource(R.string.settings_section_storage),
            Color(0xFF00BFA5),
        ),
        MiuixSettingsCategoryItem(
            MIUIX_SETTINGS_EXPERIMENTAL,
            Icons.Filled.Animation,
            stringResource(R.string.settings_section_experimental),
            Color(0xFF9B59D0),
        ),
        MiuixSettingsCategoryItem(
            MIUIX_SETTINGS_ABOUT,
            Icons.Filled.Info,
            stringResource(R.string.settings_section_about),
            Color(0xFFFF5B7F),
        ),
    )
    Column(
        modifier
            .padding(horizontal = 26.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items.forEach { item ->
            val isSelected = item.id == selected
            // 账户开关关闭时「内置账户」行不可点击（与手机版设置主页行为一致）
            val clickable = item.id != MIUIX_SETTINGS_ACCOUNT || accountLoginEnabled
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (isSelected) {
                            MiuixTheme.colorScheme.primary.copy(alpha = 0.14f)
                        } else {
                            Color.Transparent
                        },
                    )
                    .clickable(enabled = clickable) { onSelect(item.id) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MiuixRowIcon(item.icon, item.color)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = item.label,
                    style = MiuixTheme.textStyles.body1,
                    color = if (isSelected) {
                        MiuixTheme.colorScheme.primary
                    } else {
                        MiuixTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                )
            }
        }
    }
}
