package com.hoshino.wenku8reader.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hoshino.wenku8reader.data.UpdateCenter
import com.hoshino.wenku8reader.data.Wenku8Client
import com.hoshino.wenku8reader.data.local.ReadingProgressStore
import com.hoshino.wenku8reader.data.local.AppStorageManager
import com.hoshino.wenku8reader.data.local.DefaultAccount
import com.hoshino.wenku8reader.data.local.AccountStore
import com.hoshino.wenku8reader.data.local.accountEnabledAfterShelfChange
import com.hoshino.wenku8reader.data.local.ReaderSettings
import com.hoshino.wenku8reader.data.local.ReaderSettingsState
import com.hoshino.wenku8reader.data.local.StorageBreakdown
import com.hoshino.wenku8reader.data.log.AppLogger
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 清理动作的结果：ViewModel 不持有 Context，因此只回传"发生了什么 + 释放了多少字节"，
 * 文案由 UI 层用字符串资源渲染（与 `UiText` 的既有约定一致）。
 */
data class CacheActionResult(
    val kind: Kind,
    val freedBytes: Long = 0L,
    val affectedBooks: Int = 0,
) {
    enum class Kind {
        /** 清理网页离线缓存 */
        HTML,

        /** 清理图片缓存 */
        IMAGES,

        /** 清理已下载的更新安装包 */
        UPDATE_PACKAGES,

        /** 清理 WebView 缓存与临时文件 */
        OTHER,

        /** 清理全部缓存 */
        ALL,

        /** 清理过期阅读记录 */
        READING_HISTORY,

        /** 清理诊断日志 */
        LOGS,
    }

    /** 是否确实有内容被清理（用于决定提示"已释放 X"还是"没有可清理的内容"）。 */
    val freedSomething: Boolean get() = freedBytes > 0L || affectedBooks > 0
}

class SettingsViewModel(
    private val readerSettings: ReaderSettings,
    private val client: Wenku8Client,
    private val progressStore: ReadingProgressStore,
    private val accountStore: AccountStore,
    private val storage: AppStorageManager,
    private val updateCenter: UpdateCenter,
    private val logger: AppLogger,
) : ViewModel() {

    val ui: StateFlow<ReaderSettingsState> = readerSettings.flow

    // ---- 存储占用 ----

    private val _storageStats = MutableStateFlow(StorageBreakdown())
    val storageStats: StateFlow<StorageBreakdown> = _storageStats.asStateFlow()

    /** 清理动作结果（一次性提示）。 */
    private val _cacheResults = MutableSharedFlow<CacheActionResult>(extraBufferCapacity = 4)
    val cacheResults: SharedFlow<CacheActionResult> = _cacheResults.asSharedFlow()

    /** 网页离线缓存的分类明细（home/book/chapter/tag/...）。 */
    private val _cacheSizes = MutableStateFlow<Map<String, Long>>(emptyMap())
    val cacheSizes: StateFlow<Map<String, Long>> = _cacheSizes.asStateFlow()

    /** 日志导出结果：成功 = 已生成的 zip 文件，失败 = 原因；由 UI 拉起分享面板 / 提示。 */
    private val _logExport = MutableSharedFlow<Result<File>>(extraBufferCapacity = 1)
    val logExport: SharedFlow<Result<File>> = _logExport.asSharedFlow()

    /**
     * 导出日志压缩包（打包当前设置作为排查上下文）。
     *
     * 在 IO 线程执行：要读日志文件并写 zip。生成位置是 `cacheDir/log_exports/`，
     * 与 `file_paths.xml` 的 `log_exports` 对应；ViewModel 不碰 Intent，分享由页面负责。
     */
    fun exportLogs() {
        viewModelScope.launch(Dispatchers.IO) {
            val rs = readerSettings.flow.value
            val result = logger.exportZip(
                linkedMapOf(
                    "主站镜像" to rs.primaryMirror,
                    "UI 风格" to rs.uiStyle,
                    "应用语言" to rs.appLanguage,
                    "多书架" to if (rs.multiShelfEnabled) "开启" else "关闭",
                    "账户登录" to if (rs.accountLoginEnabled) "开启" else "关闭",
                    "更新通道" to "${rs.updateChannel} / ${rs.updateSource}",
                    "网页缓存上限" to "${rs.cacheMaxMb} MB",
                ),
            )
            // 导出后日志多了一条记录，顺手刷新占用
            _storageStats.value = storage.stats()
            _logExport.emit(result)
        }
    }

    /** 清理滚动日志与已导出的日志包；之后的请求仍会正常产生新日志。 */
    fun clearLogs() {
        viewModelScope.launch(Dispatchers.IO) {
            // 直接取日志文件的真实字节数（AppLogger.totalBytes），避免目录统计口径偏差导致“已释放 0 B”
            val freed = logger.totalBytes()
            logger.clear()
            _storageStats.value = storage.stats()
            _cacheResults.emit(
                CacheActionResult(
                    kind = CacheActionResult.Kind.LOGS,
                    freedBytes = freed,
                )
            )
        }
    }

    init {
        refreshStorageStats()
    }

    /**
     * 刷新存储统计与网页缓存分类明细。
     *
     * 全部在 IO 线程：要遍历 cacheDir/dataDir（Coil 缓存与 WebView 数据目录可能有上万个文件），
     * 放在主线程会直接卡住设置页滚动。
     */
    fun refreshStorageStats() {
        viewModelScope.launch(Dispatchers.IO) {
            val breakdown = storage.stats()
            val categories = client.cacheStats()
            _storageStats.value = breakdown
            _cacheSizes.value = categories
        }
    }

    /** 刷新磁盘缓存分类大小（兼容旧调用点）。 */
    fun refreshCacheSizes() = refreshStorageStats()

    fun clearCache(category: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val before = client.htmlCacheSize()
            client.clearCache(category)
            val freed = (before - client.htmlCacheSize()).coerceAtLeast(0L)
            _cacheSizes.value = client.cacheStats()
            _storageStats.value = storage.stats()
            _cacheResults.emit(CacheActionResult(kind = CacheActionResult.Kind.HTML, freedBytes = freed))
        }
    }

    /** 清理图片缓存（Coil 磁盘 + 内存）。 */
    fun clearImageCache() {
        viewModelScope.launch(Dispatchers.IO) {
            val freed = storage.clearImageCache()
            _storageStats.value = storage.stats()
            _cacheResults.emit(CacheActionResult(CacheActionResult.Kind.IMAGES, freed))
        }
    }

    /** 清理已下载的更新安装包。 */
    fun clearUpdatePackages() {
        viewModelScope.launch(Dispatchers.IO) {
            val freed = storage.clearUpdatePackages()
            _storageStats.value = storage.stats()
            _cacheResults.emit(CacheActionResult(CacheActionResult.Kind.UPDATE_PACKAGES, freed))
        }
    }

    /** 清理 WebView 缓存与临时文件。 */
    fun clearOtherCaches() {
        viewModelScope.launch(Dispatchers.IO) {
            val freed = storage.clearWebViewCache() + storage.clearTempFiles()
            _storageStats.value = storage.stats()
            _cacheResults.emit(CacheActionResult(CacheActionResult.Kind.OTHER, freed))
        }
    }

    /**
     * 清理全部缓存：网页离线缓存 + 缓存目录（图片、更新包、WebView、临时文件）。
     *
     * 更新正在下载时跳过安装包目录（文件句柄仍指向它，删掉会让下载写出已删除的文件）。
     */
    fun clearAllCaches() {
        viewModelScope.launch(Dispatchers.IO) {
            val preserveUpdate = updateCenter.state.value.downloading
            val htmlBefore = client.htmlCacheSize()
            val cacheFreed = storage.clearCacheDir(preserveUpdatePackage = preserveUpdate)
            client.clearCache(null)
            val htmlFreed = (htmlBefore - client.htmlCacheSize()).coerceAtLeast(0L)
            _cacheSizes.value = client.cacheStats()
            _storageStats.value = storage.stats()
            _cacheResults.emit(
                CacheActionResult(CacheActionResult.Kind.ALL, cacheFreed + htmlFreed),
            )
        }
    }

    /** 清理过期阅读记录（默认保留最近 30 天有阅读的书）。 */
    fun cleanupReadingHistory(keepDays: Int = ReadingProgressStore.DEFAULT_KEEP_DAYS) {
        viewModelScope.launch(Dispatchers.IO) {
            val removed = progressStore.cleanupStale(keepDays)
            _storageStats.value = storage.stats()
            _cacheResults.emit(
                CacheActionResult(
                    kind = CacheActionResult.Kind.READING_HISTORY,
                    affectedBooks = removed,
                ),
            )
        }
    }

    fun setCacheMaxMb(mb: Int) {
        readerSettings.setCacheMaxMb(mb)
        // 立即按新上限裁剪（否则要等下一次写入才生效）
        viewModelScope.launch(Dispatchers.IO) {
            client.applyCacheLimit()
            _storageStats.value = storage.stats()
            _cacheSizes.value = client.cacheStats()
        }
    }

    fun setDarkMode(mode: String) = readerSettings.setDarkMode(mode)
    fun setDynamicColor(enabled: Boolean) = readerSettings.setDynamicColor(enabled)
    fun setSeedColor(color: Long) = readerSettings.setSeedColor(color)
    fun setAmoled(enabled: Boolean) = readerSettings.setAmoled(enabled)
    fun setExpressiveMotion(enabled: Boolean) = readerSettings.setExpressiveMotion(enabled)
    fun setExperimentalEnabled(enabled: Boolean) = readerSettings.setExperimentalEnabled(enabled)
    fun setUiStyle(style: String) = readerSettings.setUiStyle(style)
    fun setFloatingBottomBar(enabled: Boolean) = readerSettings.setFloatingBottomBar(enabled)
    fun setBottomBarGlass(enabled: Boolean) = readerSettings.setBottomBarGlass(enabled)
    /**
     * 多书架开关：关掉它时**账户开关跟随关闭**（规则见 `AccountOps.accountEnabledAfterShelfChange`）。
     *
     * 只改开关，不动登录态数据——Cookie、激活账户名都保留，重新开启即恢复原状。
     * 联动放在这里是因为两套 UI 的开关都经它，只有一处需要维护。
     */
    fun setMultiShelfEnabled(enabled: Boolean) {
        readerSettings.setMultiShelfEnabled(enabled)
        val accountOn = readerSettings.flow.value.accountLoginEnabled
        readerSettings.setAccountLoginEnabled(accountEnabledAfterShelfChange(accountOn, enabled))
    }
    /** 账户开关（实验性）：开启时若多书架未开，UI 会先弹前置依赖确认，见 `AccountOps`。 */
    fun setAccountLoginEnabled(enabled: Boolean) = readerSettings.setAccountLoginEnabled(enabled)
    /** 前置依赖确认框点「确定」：多书架与账户登录一起打开。 */
    fun enableAccountLoginWithMultiShelf() {
        readerSettings.setMultiShelfEnabled(true)
        readerSettings.setAccountLoginEnabled(true)
    }

    /**
     * 当前登录的用户账户名（null = 未登录用户账户）。
     *
     * 设置页的账户分区摘要用它。这里只读存储里的"激活账户"标记、不额外回调会话：
     * 会话一旦失效，`Wenku8Client.ensureLoggedIn()` 回落内置账号时会把这个标记清掉，
     * 所以标记本身就是最终状态（最多滞后到下一次网络请求）。
     */
    val accountUsername: StateFlow<String?> = accountStore.observe()
        .map { it.activeUsername }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    fun setHapticsEnabled(enabled: Boolean) = readerSettings.setHapticsEnabled(enabled)
    fun setHapticsStrength(value: Int) = readerSettings.setHapticsStrength(value)
    fun setCheckUpdatesOnStartup(enabled: Boolean) = readerSettings.setCheckUpdatesOnStartup(enabled)
    fun setUpdateChannel(channel: String) = readerSettings.setUpdateChannel(channel)
    fun setUpdateSource(source: String) = readerSettings.setUpdateSource(source)
    fun setAppLanguage(language: String) = readerSettings.setAppLanguage(language)

    /** 切换主站镜像：清空旧域 Cookie 与 cf_clearance，并用内置账号在新主域重新登录。 */
    /** 等待用户确认的镜像切换（仅在"当前是用户账户登录"时才会有值）。 */
    private val _pendingMirror = MutableStateFlow<String?>(null)
    val pendingMirror: StateFlow<String?> = _pendingMirror.asStateFlow()

    /**
     * 请求切换主镜像。
     *
     * Cookie 不跨域，换镜像必然要重新登录。若当前登录的是**用户账户**，先弹确认框
     * （见 `MirrorChangeDialog`），确认后按"退出该账户 → 用内置账号在新域登录"处理，
     * 保证阅读与探索无感续用；内置账号会话则直接切换，行为与本功能引入之前完全一致。
     */
    fun setPrimaryMirror(url: String) {
        if (url == readerSettings.flow.value.primaryMirror) return
        viewModelScope.launch {
            val stored = accountStore.read()
            val userLoggedIn = stored.activeUsername != null &&
                withContext(Dispatchers.IO) { client.isLoggedIn() }
            if (userLoggedIn) _pendingMirror.value = url else switchPrimaryMirror(url)
        }
    }

    /** 确认框点「确定」：退出用户账户并切到新镜像。 */
    fun confirmPrimaryMirrorChange() {
        val url = _pendingMirror.value ?: return
        _pendingMirror.value = null
        viewModelScope.launch {
            // 与"退出登录"同一套语义：先清激活标记，再切域清 Cookie、用内置账号登录
            accountStore.setActive(null)
            switchPrimaryMirror(url)
        }
    }

    fun dismissPrimaryMirrorChange() {
        _pendingMirror.value = null
    }

    private suspend fun switchPrimaryMirror(url: String) {
        readerSettings.setPrimaryMirror(url)
        withContext(Dispatchers.IO) {
            client.clearCookies()
            if (DefaultAccount.USERNAME.isNotBlank()) {
                runCatching { client.login(DefaultAccount.USERNAME, DefaultAccount.PASSWORD) }
            }
        }
    }

    fun setReaderBackgroundLight(color: Long) = readerSettings.setReaderBackgroundLight(color)
    fun setReaderTextColorLight(color: Long) = readerSettings.setReaderTextColorLight(color)
    fun setReaderBackgroundDark(color: Long) = readerSettings.setReaderBackgroundDark(color)
    fun setReaderTextColorDark(color: Long) = readerSettings.setReaderTextColorDark(color)
    fun setBackgroundImage(path: String?) = readerSettings.setBackgroundImage(path)
    fun setFontFamily(key: String) = readerSettings.setFontFamily(key)
    fun setFontSize(size: Int) = readerSettings.setFontSize(size)
    fun setFontWeight(weight: Int) = readerSettings.setFontWeight(weight)
    fun setLineSpacing(spacing: Float) = readerSettings.setLineSpacing(spacing)
    fun setTraditionalChinese(enabled: Boolean) = readerSettings.setTraditionalChinese(enabled)
}
