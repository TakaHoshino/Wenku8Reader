package com.hoshino.wenku8reader.ui.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hoshino.wenku8reader.R
import com.hoshino.wenku8reader.data.UpdateCenter
import com.hoshino.wenku8reader.data.Wenku8Hosts
import com.hoshino.wenku8reader.data.local.ReaderSettingsState
import com.hoshino.wenku8reader.data.local.AccountSwitchAction
import com.hoshino.wenku8reader.data.local.accountSwitchAction
import com.hoshino.wenku8reader.ui.account.MirrorChangeDialog
import com.hoshino.wenku8reader.ui.components.ExpressiveSlider
import com.hoshino.wenku8reader.ui.components.SegmentedColumn
import com.hoshino.wenku8reader.ui.components.SegmentedDropdownItem
import com.hoshino.wenku8reader.ui.components.SegmentedListItem
import com.hoshino.wenku8reader.ui.components.SegmentedSwitchItem
import com.hoshino.wenku8reader.ui.theme.seedColorOptions
import com.hoshino.wenku8reader.ui.theme.UiStyle
import kotlinx.coroutines.delay

// ------------------------------------------------------------------ //
// 分组
// ------------------------------------------------------------------ //

/**
 * 账号分组。
 *
 * 两种形态由**实验性「账户登录」开关**决定：
 * - 关闭（默认）：与引入本功能之前**完全一致**——只读说明行、不可点击、原文案。
 *   此时应用全程使用内置共享账号取数，展示"未登录/某个用户名"这类可切换状态只会误导用户。
 * - 开启：摘要随登录状态变化（未登录 → 提示点击登录；已登录 → 显示用户名），点击进账户二级页。
 */
@Composable
internal fun AccountSection(
    rs: ReaderSettingsState,
    vm: SettingsViewModel,
    onOpenAccount: () -> Unit,
) {
    if (!rs.effectiveAccountLoginEnabled) {
        AccountInfoCard(
            headline = stringResource(R.string.settings_builtin_account),
            summary = stringResource(R.string.settings_account_builtin_desc),
        )
        return
    }
    val username by vm.accountUsername.collectAsStateWithLifecycle()
    SegmentedColumn(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
        title = stringResource(R.string.settings_section_account),
        items = listOf {
            SegmentedListItem(
                onClick = onOpenAccount,
                leadingContent = { Icon(Icons.Filled.AccountCircle, contentDescription = null) },
                headlineContent = { Text(stringResource(R.string.settings_account_login)) },
                supportingContent = {
                    val name = username
                    Text(
                        if (name == null) stringResource(R.string.account_tap_login)
                        else stringResource(R.string.account_logged_in, name),
                    )
                },
            )
        },
    )
}

/** 只读的账户说明卡（账户开关关闭时的形态）。 */
@Composable
private fun AccountInfoCard(headline: String, summary: String) {
    SegmentedColumn(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
        title = stringResource(R.string.settings_section_account),
        items = listOf {
            SegmentedListItem(
                leadingContent = { Icon(Icons.Filled.AccountCircle, contentDescription = null) },
                headlineContent = { Text(headline) },
                supportingContent = { Text(summary) },
            )
        },
    )
}

/** 外观分组：界面语言、深色模式、纯黑模式、动态取色。 */
@Composable
internal fun AppearanceSection(
    rs: ReaderSettingsState,
    vm: SettingsViewModel,
    context: Context,
) {
    val darkModeOptions = listOf(
        "system" to R.string.settings_dark_system,
        "light" to R.string.settings_dark_light,
        "dark" to R.string.settings_dark_dark,
    )
    val darkModeLabels = darkModeOptions.map { (_, res) -> stringResource(res) }
    // 界面语言（切换后重建 Activity 使 attachBaseContext 生效）
    val languageOptions = listOf(
        "system" to R.string.settings_language_system,
        "zh-CN" to R.string.settings_language_simplified,
        "zh-TW" to R.string.settings_language_traditional,
    )
    val styles = UiStyle.entries
    SegmentedColumn(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
        title = stringResource(R.string.settings_section_appearance),
        items = listOf(
            {
                SegmentedDropdownItem(
                    icon = Icons.Filled.Animation,
                    title = stringResource(R.string.settings_ui_style),
                    summary = stringResource(R.string.settings_ui_style_summary),
                    items = styles.map { style ->
                        stringResource(
                            when (style) {
                                UiStyle.MATERIAL3 -> R.string.settings_ui_style_material3
                                UiStyle.MIUIX -> R.string.settings_ui_style_miuix
                            },
                        )
                    },
                    selectedIndex = styles.indexOf(UiStyle.fromKey(rs.uiStyle)).coerceAtLeast(0),
                    onItemSelected = { index -> vm.setUiStyle(styles[index].key) },
                )
            },
            {
                SegmentedDropdownItem(
                    icon = Icons.Filled.Language,
                    title = stringResource(R.string.settings_language),
                    summary = stringResource(R.string.settings_language_summary),
                    items = languageOptions.map { (_, res) -> stringResource(res) },
                    selectedIndex = languageOptions.indexOfKey(rs.appLanguage),
                    onItemSelected = { index ->
                        val lang = languageOptions[index].first
                        if (lang != rs.appLanguage) {
                            vm.setAppLanguage(lang)
                            // LocalContext 在预览/测试或被包装时不是 Activity，直接强转会静默失败
                            // （语言不生效也没有提示），故递归解包 ContextWrapper 找宿主 Activity。
                            context.findActivity()?.recreate()
                        }
                    },
                )
            },
            {
                SegmentedDropdownItem(
                    icon = Icons.Filled.DarkMode,
                    title = stringResource(R.string.settings_dark_mode),
                    summary = stringResource(R.string.settings_dark_mode_summary),
                    items = darkModeLabels,
                    selectedIndex = darkModeOptions.indexOfKey(rs.darkMode),
                    onItemSelected = { index ->
                        vm.setDarkMode(darkModeOptions[index].first)
                    },
                )
            },
            {
                SegmentedSwitchItem(
                    icon = Icons.Filled.DarkMode,
                    title = stringResource(R.string.settings_amoled),
                    summary = stringResource(R.string.settings_amoled_summary),
                    checked = rs.amoled,
                    onCheckedChange = vm::setAmoled,
                )
            },
            {
                SegmentedSwitchItem(
                    icon = Icons.Filled.Palette,
                    title = stringResource(R.string.settings_dynamic_color),
                    summary = stringResource(R.string.settings_dynamic_color_summary),
                    checked = rs.dynamicColor,
                    onCheckedChange = vm::setDynamicColor,
                )
            },
            {
                SegmentedSwitchItem(
                    icon = Icons.Filled.Animation,
                    title = stringResource(R.string.settings_expressive_motion),
                    summary = stringResource(R.string.settings_expressive_motion_summary),
                    checked = rs.expressiveMotion,
                    onCheckedChange = vm::setExpressiveMotion,
                )
            },
        ),
    )
}

/** 手动取色分组（仅在关闭动态取色时展示；色值取自 theme 层的单一来源 [seedColorOptions]）。 */
@Composable
internal fun ManualColorSection(
    rs: ReaderSettingsState,
    vm: SettingsViewModel,
) {
    SegmentedColumn(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
        title = stringResource(R.string.settings_manual_color),
        items = listOf {
            SegmentedListItem(
                headlineContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        seedColorOptions.forEach { color ->
                            ColorDot(
                                color = Color(color),
                                selected = rs.seedColor == color,
                                onClick = { vm.setSeedColor(color) },
                            )
                        }
                    }
                },
            )
        },
    )
}

/** 底栏分组（外观分类下的正式设置）：悬浮底栏与底栏液态玻璃（MD3 与 MIUIX 均生效）。 */
@Composable
internal fun BottomBarSection(
    rs: ReaderSettingsState,
    vm: SettingsViewModel,
) {
    SegmentedColumn(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
        title = stringResource(R.string.settings_section_bottom_bar),
        items = listOf(
            {
                SegmentedSwitchItem(
                    icon = Icons.Filled.Tune,
                    title = stringResource(R.string.settings_floating_bottom_bar),
                    summary = stringResource(R.string.settings_floating_bottom_bar_summary),
                    checked = rs.floatingBottomBar,
                    onCheckedChange = vm::setFloatingBottomBar,
                )
            },
            {
                SegmentedSwitchItem(
                    icon = Icons.Filled.Palette,
                    title = stringResource(R.string.settings_bottom_bar_glass),
                    summary = stringResource(R.string.settings_bottom_bar_glass_summary),
                    checked = rs.bottomBarGlass,
                    enabled = rs.floatingBottomBar,
                    onCheckedChange = vm::setBottomBarGlass,
                )
            },
        ),
    )
}

/** 实验性分组：实验性总开关与账户登录（悬浮底栏/液态玻璃已移至「外观 → 底栏」）。 */
@Composable
internal fun ExperimentalSection(
    rs: ReaderSettingsState,
    vm: SettingsViewModel,
) {
    // 账户登录的前置依赖确认框（多书架未开时点账户开关才会出现）
    var askShelfPrerequisite by remember { mutableStateOf(false) }
    var showExperimentalConfirm by remember { mutableStateOf(false) }
    var experimentalCountdown by remember { mutableIntStateOf(5) }
    LaunchedEffect(showExperimentalConfirm) {
        if (!showExperimentalConfirm) return@LaunchedEffect
        experimentalCountdown = 5
        while (experimentalCountdown > 0) {
            delay(1000)
            experimentalCountdown--
        }
    }
    SegmentedColumn(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
        title = stringResource(R.string.settings_section_experimental),
        items = listOf(
            {
                SegmentedSwitchItem(
                    icon = Icons.Filled.Animation,
                    title = stringResource(R.string.settings_experimental_master),
                    summary = stringResource(R.string.settings_experimental_master_summary),
                    checked = rs.experimentalEnabled,
                    onCheckedChange = { enable ->
                        if (enable) {
                            experimentalCountdown = 5
                            showExperimentalConfirm = true
                        } else {
                            vm.setExperimentalEnabled(false)
                        }
                    },
                )
            },
            {
                // 账户登录：同样是通用实验功能，且**依赖多书架**。
                // 点在"多书架未开"时先弹前置依赖确认；状态机在 AccountOps 里（有单测）。
                SegmentedSwitchItem(
                    icon = Icons.Filled.AccountCircle,
                    title = stringResource(R.string.settings_account_login_unavailable),
                    summary = stringResource(R.string.settings_account_login_summary),
                    // 当前版本不可用：固定显示关闭且禁用，不可点开
                    checked = false,
                    enabled = false,
                    onCheckedChange = {},
                )
            },
            // 悬浮底栏与液态玻璃已移至正式设置「外观 → 底栏」（BottomBarSection）。
        ),
    )

    if (showExperimentalConfirm) {
        AlertDialog(
            onDismissRequest = { showExperimentalConfirm = false },
            title = { Text(stringResource(R.string.settings_experimental_confirm_title)) },
            text = { Text(stringResource(R.string.settings_experimental_confirm_message)) },
            confirmButton = {
                TextButton(
                    enabled = experimentalCountdown == 0,
                    onClick = {
                        showExperimentalConfirm = false
                        vm.setExperimentalEnabled(true)
                    },
                ) {
                    Text(
                        if (experimentalCountdown > 0) {
                            stringResource(
                                R.string.settings_experimental_confirm_wait,
                                experimentalCountdown,
                            )
                        } else {
                            stringResource(R.string.settings_experimental_confirm_action)
                        },
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showExperimentalConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (askShelfPrerequisite) {
        AlertDialog(
            onDismissRequest = { askShelfPrerequisite = false },
            title = { Text(stringResource(R.string.account_dep_title)) },
            text = { Text(stringResource(R.string.account_dep_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        askShelfPrerequisite = false
                        // 两个开关一起打开
                        vm.enableAccountLoginWithMultiShelf()
                    },
                ) { Text(stringResource(R.string.action_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { askShelfPrerequisite = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

/** 通用分组：触觉反馈总开关。 */
@Composable
internal fun GeneralSection(
    rs: ReaderSettingsState,
    vm: SettingsViewModel,
) {
    SegmentedColumn(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
        title = stringResource(R.string.settings_section_general),
        items = listOf(
            {
                SegmentedSwitchItem(
                    icon = Icons.AutoMirrored.Filled.LibraryBooks,
                    title = stringResource(R.string.settings_multi_shelf),
                    summary = stringResource(R.string.settings_multi_shelf_summary),
                    checked = rs.multiShelfEnabled,
                    onCheckedChange = vm::setMultiShelfEnabled,
                )
            },
            {
                SegmentedSwitchItem(
                    icon = Icons.Filled.Vibration,
                    title = stringResource(R.string.settings_haptics),
                    summary = stringResource(R.string.settings_haptics_summary),
                    checked = rs.hapticsEnabled,
                    onCheckedChange = vm::setHapticsEnabled,
                )
            },
        ),
    )
}

/** 振动强度分组（仅在开启触觉反馈时展示）。 */
@Composable
internal fun HapticsStrengthSection(
    rs: ReaderSettingsState,
    vm: SettingsViewModel,
) {
    SegmentedColumn(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
        title = stringResource(R.string.settings_haptics_strength_title),
        items = listOf {
            SegmentedListItem(
                headlineContent = {
                    Column(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                stringResource(R.string.settings_haptics_strength),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                "${rs.hapticsStrength}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        ExpressiveSlider(
                            value = rs.hapticsStrength.toFloat(),
                            onValueChange = { vm.setHapticsStrength(it.toInt()) },
                            valueRange = 0f..100f,
                        )
                    }
                },
            )
        },
    )
}

/** 网络分组：主站镜像切换（清单来自单一来源 [Wenku8Hosts.MIRRORS]）。 */
@Composable
internal fun NetworkSection(
    rs: ReaderSettingsState,
    vm: SettingsViewModel,
) {
    SegmentedColumn(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
        title = stringResource(R.string.settings_section_network),
        items = listOf {
            SegmentedDropdownItem(
                icon = Icons.Filled.Public,
                title = stringResource(R.string.settings_primary_mirror),
                summary = stringResource(R.string.settings_primary_mirror_summary),
                items = Wenku8Hosts.MIRRORS,
                selectedIndex = Wenku8Hosts.MIRRORS.indexOfKey(rs.primaryMirror),
                onItemSelected = { index -> vm.setPrimaryMirror(Wenku8Hosts.MIRRORS[index]) },
            )
        },
    )
    // 切换镜像会退出当前登录的用户账户（Cookie 不跨域）——有用户账户时先确认
    MirrorChangeDialog(vm = vm)
}

/** 更新分组：启动检查、更新通道、更新源、手动检查。 */
@Composable
internal fun UpdateSection(
    rs: ReaderSettingsState,
    vm: SettingsViewModel,
    version: String?,
    updateCenter: UpdateCenter,
) {
    val updateChannelOptions = listOf(
        "stable" to R.string.settings_update_channel_stable,
        "beta" to R.string.settings_update_channel_beta,
    )
    val updateSourceOptions = listOf(
        "github" to R.string.settings_update_source_github,
        "gh_proxy" to R.string.settings_update_source_ghproxy,
    )
    SegmentedColumn(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
        title = stringResource(R.string.settings_section_update),
        items = listOf(
            {
                SegmentedSwitchItem(
                    icon = Icons.Filled.SystemUpdate,
                    title = stringResource(R.string.settings_check_on_startup),
                    summary = stringResource(R.string.settings_check_on_startup_summary),
                    checked = rs.checkUpdatesOnStartup,
                    onCheckedChange = vm::setCheckUpdatesOnStartup,
                )
            },
            {
                SegmentedDropdownItem(
                    icon = Icons.Filled.Tune,
                    title = stringResource(R.string.settings_update_channel),
                    summary = stringResource(R.string.settings_update_channel_summary),
                    items = updateChannelOptions.map { (_, res) -> stringResource(res) },
                    selectedIndex = updateChannelOptions.indexOfKey(rs.updateChannel),
                    onItemSelected = { index -> vm.setUpdateChannel(updateChannelOptions[index].first) },
                )
            },
            {
                SegmentedDropdownItem(
                    icon = Icons.Filled.CloudDownload,
                    title = stringResource(R.string.settings_update_source),
                    summary = stringResource(R.string.settings_update_source_summary),
                    items = updateSourceOptions.map { (_, res) -> stringResource(res) },
                    selectedIndex = updateSourceOptions.indexOfKey(rs.updateSource),
                    onItemSelected = { index -> vm.setUpdateSource(updateSourceOptions[index].first) },
                )
            },
            {
                SegmentedListItem(
                    leadingContent = { Icon(Icons.Filled.Refresh, contentDescription = null) },
                    headlineContent = { Text(stringResource(R.string.settings_check_update)) },
                    supportingContent = {
                        Text(stringResource(R.string.settings_version, version ?: "-"))
                    },
                    onClick = { updateCenter.check(manual = true) },
                )
            },
        ),
    )
}

// 分类二级页（PiliPlus 模式）

@Composable
private fun ColorDot(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(color)
            .border(2.dp, borderColor, CircleShape)
            .clickable(onClick = onClick),
    )
}
