package com.hoshino.wenku8reader.data

import java.util.Locale

private val BOOK_DATE = Regex("(\\d{4})[-/.年](\\d{1,2})[-/.月](\\d{1,2})日?")

/** 列表卡片日期统一为截图里的 `yyyy/MM/dd`；无法识别的文本原样保留。 */
fun formatBookDate(raw: String): String {
    val value = raw.trim()
    if (value.isEmpty()) return ""
    val m = BOOK_DATE.find(value) ?: return value
    val year = m.groupValues[1].toIntOrNull() ?: return value
    val month = m.groupValues[2].toIntOrNull() ?: return value
    val day = m.groupValues[3].toIntOrNull() ?: return value
    return String.format(Locale.ROOT, "%04d/%02d/%02d", year, month, day)
}

/** 字数统一补一个“字”，已有单位文案时不重复追加。 */
fun formatBookWordCount(raw: String): String {
    val value = raw.trim()
    if (value.isEmpty()) return ""
    if (value.endsWith("字")) return value
    return "$value 字"
}
