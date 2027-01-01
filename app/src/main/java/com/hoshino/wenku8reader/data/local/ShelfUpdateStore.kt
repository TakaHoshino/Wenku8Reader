package com.hoshino.wenku8reader.data.local

import android.content.Context
import com.hoshino.wenku8reader.data.ShelfUpdateStamp
import org.json.JSONObject

/**
 * 书架更新通知的持久化状态：每本书的 [ShelfUpdateStamp] + 上次全量检查时间。
 *
 * 通知红点/已读状态属于用户数据，应用卸载前都要保留；SharedPreferences 单文件
 * JSON 足够（书架量级几百本，整包读写 < 100KB），不值得引入 DataStore。
 */
class ShelfUpdateStore(context: Context) {

    private val prefs = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    internal fun loadStamps(): Map<Int, ShelfUpdateStamp> {
        val raw = prefs.getString(KEY_STAMPS, null)?.takeIf { it.isNotBlank() } ?: return emptyMap()
        return decodeStamps(raw)
    }

    /** 全量覆写。写入是低频操作（每次检查的落盘以秒计），整包 JSON 足够。 */
    internal fun saveStamps(stamps: Map<Int, ShelfUpdateStamp>) {
        prefs.edit().putString(KEY_STAMPS, encodeStamps(stamps)).apply()
    }

    fun lastCheckAt(): Long = prefs.getLong(KEY_LAST_CHECK_AT, 0L)

    fun setLastCheckAt(atMillis: Long) {
        prefs.edit().putLong(KEY_LAST_CHECK_AT, atMillis).apply()
    }

    companion object {
        private const val FILE_NAME = "shelf_updates"
        private const val KEY_STAMPS = "stamps"
        private const val KEY_LAST_CHECK_AT = "last_check_at"

        /** JSON 编解码暴露给单元测试（纯 JVM org.json 可用）。 */
        internal fun encodeStamps(stamps: Map<Int, ShelfUpdateStamp>): String {
            val root = JSONObject()
            stamps.keys.sorted().forEach { id ->
                val stamp = stamps.getValue(id)
                root.put(
                    id.toString(),
                    JSONObject()
                        .put("baseline", stamp.baseline)
                        .put("latest", stamp.latest)
                        .put("seen", stamp.seen)
                        .put("latestTitle", stamp.latestTitle),
                )
            }
            return root.toString()
        }

        internal fun decodeStamps(raw: String): Map<Int, ShelfUpdateStamp> = runCatching {
            val root = JSONObject(raw)
            buildMap {
                for (key in root.keys()) {
                    val id = key.toIntOrNull() ?: continue
                    val item = root.optJSONObject(key) ?: continue
                    put(
                        id,
                        ShelfUpdateStamp(
                            baseline = item.optString("baseline"),
                            latest = item.optString("latest"),
                            seen = item.optString("seen"),
                            latestTitle = item.optString("latestTitle"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyMap())
    }
}
