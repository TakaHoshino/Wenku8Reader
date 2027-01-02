package com.hoshino.wenku8reader.ui.easter

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hoshino.wenku8reader.ui.miuix.MiuixDialogButtons
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

/**
 * 隐藏小彩蛋：关于页 2 秒内连点版本号 7 次解锁「轻小说名句摘录」。
 * 不放进设置入口、不写入更新日志，只留给愿意随手多点两下的读者。
 */
data class LightNovelQuote(
    val text: String,
    val work: String,
    val speaker: String,
)

private val lightNovelQuotes = listOf(
    LightNovelQuote(
        "青春就是谎言，是邪恶。",
        "我的青春恋爱物语果然有问题",
        "比企谷八幡",
    ),
    LightNovelQuote(
        "温柔正确的人总是难以生存，因为这世界既不温柔，也不正确。",
        "我的青春恋爱物语果然有问题",
        "比企谷八幡",
    ),
    LightNovelQuote(
        "在虚构的故事当中寻求真实感的人，脑袋一定有问题。",
        "凉宫春日的忧郁",
        "阿虚",
    ),
    LightNovelQuote(
        "我对普通的人类没有兴趣。你们之中要是有外星人、未来人、异世界的人、超能力者，就尽管来找我吧！",
        "凉宫春日的忧郁",
        "凉宫春日",
    ),
    LightNovelQuote(
        "人只能自己救自己。",
        "物语系列",
        "忍野咩咩",
    ),
    LightNovelQuote(
        "这虽然是游戏，但可不是闹着玩的。",
        "刀剑神域",
        "茅场晶彦",
    ),
    LightNovelQuote(
        "这一次，一定要认真地活下去。",
        "无职转生 ～到了异世界就拿出真本事～",
        "鲁迪乌斯·格雷拉特",
    ),
    LightNovelQuote(
        "我想知道，『爱』是什么意思。",
        "紫罗兰永恒花园",
        "薇尔莉特·伊芙加登",
    ),
    LightNovelQuote(
        "不幸啊！",
        "魔法禁书目录",
        "上条当麻",
    ),
    LightNovelQuote(
        "我很好奇！",
        "冰菓（古典部系列）",
        "千反田爱瑠",
    ),
    LightNovelQuote(
        "不必做的事就不做，不得不做的事就简短地做。",
        "冰菓（古典部系列）",
        "折木奉太郎",
    ),
    LightNovelQuote(
        "世界并不美丽，却因此美丽得无与伦比。",
        "奇诺之旅",
        "卷首语",
    ),
    LightNovelQuote(
        "只要是活着的东西，就算是神也杀给你看！",
        "空之境界",
        "两仪式",
    ),
    LightNovelQuote(
        "吵死了！吵死了！吵死了！",
        "灼眼的夏娜",
        "夏娜",
    ),
    LightNovelQuote(
        "咱可是贤狼赫萝。",
        "狼与香辛料",
        "赫萝",
    ),
    LightNovelQuote(
        "龙与虎，自古以来就是一对。",
        "龙与虎",
        "逢坂大河",
    ),
)

private fun drawQuote(avoidText: String? = null): LightNovelQuote {
    val pool = lightNovelQuotes.filter { it.text != avoidText }
    return pool.random()
}

class EasterEggState internal constructor(private val context: Context) {
    var visible by mutableStateOf(false)
        private set
    var quote by mutableStateOf(lightNovelQuotes.random())
        private set

    private var taps = 0
    private var lastTapAt = 0L

    fun onVersionTap() {
        val now = System.currentTimeMillis()
        taps = if (now - lastTapAt <= 2000L) taps + 1 else 1
        lastTapAt = now
        when {
            taps >= 7 -> {
                taps = 0
                quote = drawQuote(quote.text)
                visible = true
            }
            taps >= 3 -> {
                Toast.makeText(
                    context,
                    "再点 ${7 - taps} 下，有书签掉出来……",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    fun redraw() {
        quote = drawQuote(quote.text)
    }

    fun dismiss() {
        visible = false
    }
}

@Composable
fun rememberEasterEggState(): EasterEggState {
    val context = LocalContext.current
    return remember { EasterEggState(context.applicationContext) }
}

/** 无涟漪的隐形点击区域，保持版本号外观与普通文本完全一致。 */
@Composable
fun Modifier.easterEggClick(egg: EasterEggState): Modifier = clickable(
    interactionSource = remember { MutableInteractionSource() },
    indication = null,
    onClick = egg::onVersionTap,
)

@Composable
fun EasterEggDialogHost(egg: EasterEggState, miuix: Boolean) {
    if (!egg.visible) return
    val quote = egg.quote
    val attribution = buildString {
        append("—— 《")
        append(quote.work)
        append("》")
        if (quote.speaker.isNotBlank()) {
            append(" · ")
            append(quote.speaker)
        }
    }

    if (miuix) {
        WindowDialog(
            show = true,
            title = "📖 轻小说名句摘录",
            onDismissRequest = egg::dismiss,
        ) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MiuixText(
                    text = "「${quote.text}」",
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onSurfaceContainer,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                MiuixText(
                    text = attribution,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    textAlign = TextAlign.Center,
                )
                MiuixDialogButtons(
                    confirmText = "再翻一句",
                    dismissText = "收下了",
                    onConfirm = egg::redraw,
                    onDismiss = egg::dismiss,
                )
            }
        }
    } else {
        AlertDialog(
            onDismissRequest = egg::dismiss,
            title = { Text("📖 轻小说名句摘录") },
            text = {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "「${quote.text}」",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = attribution,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = egg::redraw) { Text("再翻一句") }
            },
            dismissButton = {
                TextButton(onClick = egg::dismiss) { Text("收下了") }
            },
        )
    }
}
