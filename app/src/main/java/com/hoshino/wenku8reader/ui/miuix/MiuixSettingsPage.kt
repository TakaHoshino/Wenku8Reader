package com.hoshino.wenku8reader.ui.miuix

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hoshino.wenku8reader.R
import com.hoshino.wenku8reader.ui.AppViewModelProvider
import com.hoshino.wenku8reader.ui.settings.SettingsViewModel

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
    MiuixPage(
        title = stringResource(R.string.tab_settings),
        // 设置页不放下载图标（下载入口在探索页/书架页已有）
        actions = { },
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
