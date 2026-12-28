package com.leplay.app

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Message
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/** Opens the membership page of a channel, given its channel URL. */
val LocalJoinOpener = staticCompositionLocalOf<(String?) -> Unit> { {} }

/**
 * Channel memberships. Joining involves a payment, so it always happens on
 * YouTube's own page ([JoinScreen]); this object only recognises where a
 * membership is offered and which videos are locked behind one.
 */
object Membership {
    private const val BUTTON_ID = "sponsorships-button"
    private const val BUTTON_ICON = "SPONSORSHIP_STAR"
    private const val LOCKED_OFFER = "sponsors_only_video"

    private val locked: MutableSet<String> = ConcurrentHashMap.newKeySet()

    fun isLocked(videoId: String?): Boolean = videoId != null && videoId in locked

    internal fun setLocked(videoId: String, value: Boolean) {
        if (value) locked.add(videoId) else locked.remove(videoId)
    }

    /**
     * True when a player response is refused for lack of a membership. Keyed
     * on the offer id: the human readable reason is localized (Indonesian
     * says "pelanggan", never "members").
     */
    internal fun isMembersOnlyRefusal(player: JSONObject): Boolean =
        player.optJSONObject("playabilityStatus")
            ?.optJSONObject("errorScreen")
            ?.optJSONObject("playerLegacyDesktopYpcOfferRenderer")
            ?.optString("offerId") == LOCKED_OFFER

    /** Label of the Join button in a channel page header, null when the channel has none. */
    internal fun channelJoinLabel(root: JSONObject): String? {
        var label: String? = null
        root.optJSONObject("header")?.forEachObject { o ->
            if (label == null && (o.optString("targetId") == BUTTON_ID || o.optString("iconName") == BUTTON_ICON)) {
                label = o.text("title") ?: o.text("text")
            }
        }
        return label
    }

    /** Label inside the watch page's `membershipButton`. */
    internal fun watchJoinLabel(button: JSONObject): String? {
        var label: String? = null
        button.forEachObject { o -> if (label == null) label = o.text("text") }
        return label
    }

    /** The channel's auto-generated members-only playlist. */
    internal fun videosPlaylistId(channelId: String): String? =
        channelId.takeIf { it.startsWith("UC") && it.length > 2 }?.let { "UUMO" + it.drop(2) }

    private val CHANNEL_PATH = Regex("""^https?://(?:www\.|m\.)?youtube\.com/(channel/UC[\w-]+|@[^/?#]+)""")

    fun joinUrl(channelUrl: String?): String? =
        channelUrl?.let { CHANNEL_PATH.find(it) }?.let { "https://www.youtube.com/${it.groupValues[1]}/join" }
}

private fun isWebScheme(uri: Uri) = uri.scheme.equals("https", true) || uri.scheme.equals("http", true)

/**
 * Hands an app link (bank or e-wallet confirmation) to its app. The page only
 * gets to pick a browsable activity: explicit components and selectors are
 * dropped so a link can't reach into non-public parts of other apps.
 */
private fun openAppLink(context: Context, uri: Uri): String? {
    val intent = runCatching {
        if (uri.scheme.equals("intent", true)) Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME)
        else Intent(Intent.ACTION_VIEW, uri)
    }.getOrNull() ?: return null
    val fallback = intent.getStringExtra("browser_fallback_url")?.takeIf { it.startsWith("https://") }
    intent.addCategory(Intent.CATEGORY_BROWSABLE)
    intent.component = null
    intent.selector = null
    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
    return try {
        context.startActivity(intent)
        null
    } catch (_: ActivityNotFoundException) {
        fallback
    } catch (_: SecurityException) {
        fallback
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun WebView.configureForCheckout(client: WebViewClient) {
    layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
    // The Google payment form is a cross-site frame that needs its own cookies.
    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
    settings.javaScriptEnabled = true
    settings.domStorageEnabled = true
    settings.allowFileAccess = false
    settings.allowContentAccess = false
    settings.setSupportMultipleWindows(true)
    settings.javaScriptCanOpenWindowsAutomatically = true
    settings.userAgentString = WebSettings.getDefaultUserAgent(context).replace("; wv", "")
    webViewClient = client
}

/** YouTube's own membership page for one channel, opened with the signed-in session. */
@Composable
fun JoinScreen(url: String, onClose: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current
    var host by remember { mutableStateOf("www.youtube.com") }
    var progress by remember { mutableStateOf(0) }
    val holder = remember { FrameLayout(context) }

    fun top(): WebView? = holder.getChildAt(holder.childCount - 1) as? WebView
    fun closePopup(view: WebView) {
        if (view.parent !== holder) return
        holder.removeView(view)
        view.destroy()
        top()?.url?.let { host = Uri.parse(it).host.orEmpty() }
    }

    BackHandler {
        val view = top()
        when {
            view != null && view.canGoBack() -> view.goBack()
            view != null && holder.childCount > 1 -> closePopup(view)
            else -> onClose()
        }
    }

    Column(Modifier.fillMaxSize().background(c.surface).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(c.surfaceContainerHigh).pressable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Close, I18n.t("close", "Close"), tint = c.onSurface) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    I18n.t("membership_title", "Channel membership"),
                    fontFamily = RoundedHeavy, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                // The live host, so it is always visible who is asking for payment details.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, null, tint = c.primary, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(host, color = c.onSurfaceVariant, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(c.surfaceContainerHigh).pressable {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Rounded.OpenInNew, I18n.t("open_in_browser", "Open in browser"), tint = c.onSurface, modifier = Modifier.size(20.dp)) }
        }
        if (progress in 1..99) LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
        AndroidView(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            factory = {
                val client = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        if (isWebScheme(request.url)) return false
                        openAppLink(context, request.url)?.let(view::loadUrl)
                        return true
                    }

                    override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                        if (view === top()) Uri.parse(url).host?.let { host = it }
                    }
                }
                val chrome = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView, newProgress: Int) {
                        if (view === top()) progress = newProgress
                    }

                    // Bank verification steps open in their own window.
                    override fun onCreateWindow(view: WebView, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message): Boolean {
                        val transport = resultMsg.obj as? WebView.WebViewTransport ?: return false
                        val popup = WebView(context)
                        popup.configureForCheckout(client)
                        popup.webChromeClient = this
                        holder.addView(popup)
                        transport.webView = popup
                        resultMsg.sendToTarget()
                        return true
                    }

                    override fun onCloseWindow(window: WebView) {
                        if (holder.childCount > 1) closePopup(window)
                    }
                }
                val page = WebView(context)
                page.configureForCheckout(client)
                page.webChromeClient = chrome
                holder.addView(page)
                Account.prepareWebSession { if (page.parent === holder) page.loadUrl(url) }
                holder
            },
            onRelease = {
                while (holder.childCount > 0) {
                    val view = holder.getChildAt(0) as WebView
                    holder.removeViewAt(0)
                    view.destroy()
                }
            },
        )
    }
}
