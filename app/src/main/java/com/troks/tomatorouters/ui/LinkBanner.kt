package com.troks.tomatorouters.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.troks.tomatorouters.data.Link
import com.troks.tomatorouters.data.LinkState
import com.troks.tomatorouters.data.RouterSession
import com.troks.tomatorouters.data.isNetworkError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Grows every time the app signs in to the router again by itself, so screens that failed load again. */
val LocalLinkEpoch = compositionLocalOf { 0 }

/**
 * Under the header: the connection to the router was lost (with Retry), or the phone may be back
 * home while the app still uses the external address.
 */
@Composable
fun LinkBanner(session: RouterSession, link: Link, toast: (String) -> Unit) {
    val s = LocalStrings.current
    val x = s.link
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var goingHome by remember { mutableStateOf(false) }

    // says which address took over
    val shown = remember { mutableStateOf(link.via) }
    LaunchedEffect(link.epoch) {
        if (link.epoch > 0 && link.via != shown.value) toast(if (link.via.remote) x.nowExternal else x.nowHome)
        shown.value = link.via
    }

    // reconnecting after it was lost keeps the banner in place (the spinner replaces the button)
    var wasLost by remember { mutableStateOf(false) }
    LaunchedEffect(link.state) {
        if (link.state == LinkState.LOST) wasLost = true
        if (link.state == LinkState.CONNECTED) wasLost = false
    }
    val lost = link.state == LinkState.LOST || (link.state == LinkState.RECONNECTING && wasLost)
    val stalled = rememberStalled(link.state)

    val onHome: () -> Unit = {
        goingHome = true
        scope.launch {
            try {
                session.goHome()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(s.errorPrefix + friendlyError(e, s))
            } finally {
                goingHome = false
            }
        }
    }

    AnimatedVisibility(lost || link.offerHome, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        Surface(
            color = if (lost) cs.errorContainer else cs.secondaryContainer,
            contentColor = if (lost) cs.onErrorContainer else cs.onSecondaryContainer,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
        ) {
            Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(if (lost) Icons.Outlined.WifiOff else Icons.Outlined.Home, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(if (lost) x.lost else x.maybeHome, style = MaterialTheme.typography.titleSmall)
                        val e = link.error
                        val more = when {
                            !lost -> null
                            // a refusal isn't retried by itself: say what it was
                            e != null && !isNetworkError(e) -> friendlyError(e, s)
                            !session.hasExternal -> x.noExternal
                            else -> x.retrying
                        }
                        if (more != null) Text(more, style = MaterialTheme.typography.bodySmall)
                    }
                    if (!lost) IconButton(onClick = session::dismissHome, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Outlined.Close, s.close, Modifier.size(18.dp))
                    }
                }
                Row(Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                    if (goingHome || (lost && link.state == LinkState.RECONNECTING)) {
                        MorphSpinner(size = 28.dp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                        // still reconnecting after 15 seconds: offer a retry as well
                        if (stalled && !goingHome) RetryPrompt(s.retry, session::retry)
                    } else {
                        if (link.offerHome) TextButton(onClick = onHome) { Text(x.useHome) }
                        if (lost) RetryPrompt(s.retry, session::retry)
                    }
                }
            }
        }
    }
}

class LinkStrings(
    val lost: String,
    val retrying: String,
    val noExternal: String,
    val maybeHome: String,
    val useHome: String,
    val nowExternal: String,
    val nowHome: String,
    val maybeApplied: String,
)

internal val LINK_HE = LinkStrings(
    lost = "החיבור לראוטר אבד",
    retrying = "האפליקציה ממשיכה לנסות להתחבר",
    noExternal = "האפליקציה ממשיכה לנסות. כדי להתחבר מחוץ לבית, הוסף כתובת חיצונית בפרופיל",
    maybeHome = "החיבור הוא דרך הכתובת החיצונית. חזרת הביתה?",
    useHome = "חזרה לחיבור ביתי",
    nowExternal = "מחובר עכשיו דרך הכתובת החיצונית",
    nowHome = "מחובר עכשיו דרך הכתובת הביתית",
    maybeApplied = "החיבור נפל באמצע הפעולה. בדוק אם השינוי בוצע לפני שמנסים שוב",
)

internal val LINK_EN = LinkStrings(
    lost = "Lost the connection to the router",
    retrying = "The app keeps trying to reconnect",
    noExternal = "The app keeps trying. To connect away from home, add an external address to the profile",
    maybeHome = "Connected through the external address. Back home?",
    useHome = "Use home connection",
    nowExternal = "Now connected through the external address",
    nowHome = "Now connected through the home address",
    maybeApplied = "The connection dropped in the middle. Check whether the change was applied before trying again",
)

internal val LINK_RU = LinkStrings(
    lost = "Связь с роутером потеряна",
    retrying = "Приложение пытается подключиться снова",
    noExternal = "Приложение пытается подключиться снова. Чтобы подключаться вне дома, добавьте внешний адрес в профиль",
    maybeHome = "Подключено через внешний адрес. Вы вернулись домой?",
    useHome = "Домашнее подключение",
    nowExternal = "Теперь подключено через внешний адрес",
    nowHome = "Теперь подключено через домашний адрес",
    maybeApplied = "Связь прервалась во время операции. Проверьте, применилось ли изменение, прежде чем повторять",
)

internal val LINK_AR = LinkStrings(
    lost = "انقطع الاتصال بالراوتر",
    retrying = "يواصل التطبيق محاولة الاتصال",
    noExternal = "يواصل التطبيق المحاولة. للاتصال من خارج المنزل، أضف عنواناً خارجياً إلى الملف الشخصي",
    maybeHome = "الاتصال عبر العنوان الخارجي. هل عدت إلى المنزل؟",
    useHome = "استخدام الاتصال المنزلي",
    nowExternal = "متصل الآن عبر العنوان الخارجي",
    nowHome = "متصل الآن عبر العنوان المنزلي",
    maybeApplied = "انقطع الاتصال أثناء العملية. تحقق مما إذا تم تطبيق التغيير قبل إعادة المحاولة",
)
