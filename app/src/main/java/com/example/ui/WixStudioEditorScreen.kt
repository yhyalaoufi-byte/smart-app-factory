package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.components.GradientActionButton
import com.example.ui.i18n.AppCopy
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.GlobalCurrency
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandPurple
import com.example.ui.theme.BrandPurpleDark
import com.example.ui.theme.BrandPurpleSoft

private data class WixBlockItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val enabled: Boolean = true
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WixStudioEditorScreen(
    language: AppLanguage,
    copy: AppCopy,
    currency: GlobalCurrency = GlobalCurrency.USD,
    onBack: () -> Unit,
    onPublishBuiltApp: (title: String, tagline: String, accentHex: String, features: List<String>, htmlCode: String) -> Unit
) {
    BackHandler { onBack() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var appTitle by remember { mutableStateOf("USA Business Studio") }
    var heroHeadline by remember { mutableStateOf("Fast Online Booking & Instant Checkout") }
    var accentHex by remember { mutableStateOf("#7C3AED") }
    var stripeLink by remember { mutableStateOf("https://buy.stripe.com/") }
    var paypalLink by remember { mutableStateOf("https://paypal.me/") }

    val blocks = remember(currency) {
        mutableStateListOf(
            WixBlockItem("hero", "Hero Banner & CTA", "Headline, value proposition & primary button", true),
            WixBlockItem("services", "Services & ${currency.label} (${currency.symbol}) Pricing", "Interactive service packages & instant quote", true),
            WixBlockItem("payments", "Stripe + PayPal + Apple Pay", "1-click Visa, Mastercard, Apple Pay checkout", true),
            WixBlockItem("chatbot", "24/7 AI Customer Chatbot", "Instant Q&A widget (100% localStorage private)", true),
            WixBlockItem("booking", "Booking & Contact Form", "Customer pickup/appointment request", true)
        )
    }

    var veloCode by remember {
        mutableStateOf(
            """
// Wix Velo Custom Logic
${'$'}w.onReady(function () {
  console.log('Wix Studio App Ready');
  var statusEl = document.getElementById('velo-status');
  if (statusEl) {
    statusEl.textContent = 'Live & Ready for Global Customers';
  }
});
            """.trimIndent()
        )
    }

    fun compileWixHtml(): String {
        val safeTitle = appTitle.replace("<", "").replace(">", "").ifBlank { "Wix Studio App" }
        val safeHero = heroHeadline.replace("<", "").replace(">", "")
        val safeStripe = stripeLink.trim().takeIf { it.startsWith("https://") } ?: "https://buy.stripe.com/"
        val safePaypal = paypalLink.trim().takeIf { it.startsWith("https://") } ?: "https://paypal.me/"
        val safeVelo = veloCode.replace("</script", "<\\/script")

        val sectionHtml = blocks.filter { it.enabled }.joinToString("\n") { block ->
            when (block.id) {
                "hero" -> """
                    <section class="card hero">
                      <span class="badge">100% Global Ready</span>
                      <h1>$safeTitle</h1>
                      <p>$safeHero</p>
                      <div id="velo-status" class="velo-note"></div>
                      <button class="btn primary" onclick="document.getElementById('checkout-sec')?.scrollIntoView({behavior:'smooth'})">Get Started Now</button>
                    </section>
                """.trimIndent()

                "services" -> """
                    <section class="card">
                      <h2>Services & ${currency.label} (${currency.symbol}) Packages</h2>
                      <div class="row"><span>Starter Package</span><strong>${currency.symbol}49</strong></div>
                      <div class="row"><span>Pro Service Package</span><strong>${currency.symbol}99</strong></div>
                      <div class="row"><span>VIP Priority</span><strong>${currency.symbol}199</strong></div>
                    </section>
                """.trimIndent()

                "payments" -> """
                    <section id="checkout-sec" class="card">
                      <h2>1-Click Checkout (Visa • Mastercard • Apple Pay)</h2>
                      <div class="pay-grid">
                        <a class="btn primary" href="$safeStripe" target="_blank" rel="noopener">Pay with Stripe / Apple Pay</a>
                        <a class="btn orange" href="$safePaypal" target="_blank" rel="noopener">Pay with PayPal</a>
                      </div>
                      <button class="btn outline" onclick="showToast('Order confirmed in ${currency.label}!')">Instant Demo Order (${currency.symbol}49)</button>
                    </section>
                """.trimIndent()

                "booking" -> """
                    <section class="card">
                      <h2>Book Appointment</h2>
                      <input id="cust-name" placeholder="Full Name" />
                      <input id="cust-phone" placeholder="Phone Number" />
                      <button class="btn primary" onclick="submitBooking()">Confirm Booking</button>
                    </section>
                """.trimIndent()

                else -> ""
            }
        }

        val chatbotEnabled = blocks.any { it.id == "chatbot" && it.enabled }
        val chatbotHtml = if (chatbotEnabled) {
            """
            <button id="chat-fab" class="chat-fab" onclick="toggleChat()">💬 24/7 AI Chat</button>
            <div id="chat-box" class="chat-box" style="display:none;">
              <div class="chat-head"><span>24/7 AI Customer Support</span><button onclick="toggleChat()">✕</button></div>
              <div id="chat-log" class="chat-log"></div>
              <div class="chat-input-row">
                <input id="chat-msg" placeholder="Ask about pricing, hours, or booking..." />
                <button class="btn primary" onclick="sendChat()">Send</button>
              </div>
            </div>
            """.trimIndent()
        } else {
            ""
        }

        val dirAttr = if (language.isRtl) "rtl" else "ltr"
        return """
            <!DOCTYPE html>
            <html lang="${language.code}" dir="$dirAttr">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
              <title>$safeTitle</title>
              <style>
                * { box-sizing: border-box; font-family: -apple-system, BlinkMacSystemFont, sans-serif; }
                body { margin: 0; padding: 16px; background: #FAF8FF; color: #1A1033; }
                .wrap { max-width: 520px; margin: 0 auto 80px; display: flex; flex-direction: column; gap: 14px; }
                .card { background: #fff; border: 1px solid #E4D9FF; border-radius: 18px; padding: 16px; box-shadow: 0 2px 10px rgba(76,29,149,0.06); }
                .hero { background: linear-gradient(135deg, #4C1D95, $accentHex); color: #fff; border: none; }
                .badge { display: inline-block; background: #F97316; color: #fff; padding: 4px 10px; border-radius: 99px; font-size: 12px; font-weight: 700; }
                h1, h2 { margin: 8px 0; }
                .row { display: flex; justify-content: space-between; padding: 10px 0; border-bottom: 1px solid #F2ECFF; }
                .btn { display: inline-block; width: 100%; text-align: center; text-decoration: none; padding: 12px; border-radius: 12px; font-weight: 700; border: none; cursor: pointer; margin-top: 8px; font-size: 14px; }
                .primary { background: $accentHex; color: #fff; }
                .orange { background: #F97316; color: #fff; }
                .outline { background: #F3E8FF; color: #4C1D95; }
                input { width: 100%; padding: 10px; border-radius: 10px; border: 1px solid #E4D9FF; margin-top: 8px; }
                .pay-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
                .velo-note { font-size: 12px; opacity: 0.9; margin: 6px 0; }
                .toast { position: fixed; top: 14px; left: 50%; transform: translateX(-50%); background: #10B981; color: #fff; padding: 10px 16px; border-radius: 99px; display: none; z-index: 99; }
                .chat-fab { position: fixed; bottom: 16px; right: 16px; background: #F97316; color: #fff; border: none; border-radius: 99px; padding: 12px 16px; font-weight: 700; box-shadow: 0 4px 14px rgba(0,0,0,0.2); cursor: pointer; }
                .chat-box { position: fixed; bottom: 72px; right: 16px; width: 300px; background: #fff; border: 1px solid #E4D9FF; border-radius: 16px; box-shadow: 0 8px 24px rgba(0,0,0,0.2); overflow: hidden; }
                .chat-head { background: #4C1D95; color: #fff; padding: 10px 12px; display: flex; justify-content: space-between; align-items: center; }
                .chat-head button { background: transparent; border: none; color: #fff; font-size: 16px; cursor: pointer; }
                .chat-log { height: 180px; overflow-y: auto; padding: 10px; font-size: 13px; display: flex; flex-direction: column; gap: 6px; }
                .msg-user { align-self: flex-end; background: #7C3AED; color: #fff; padding: 6px 10px; border-radius: 10px; }
                .msg-bot { align-self: flex-start; background: #F3E8FF; color: #1A1033; padding: 6px 10px; border-radius: 10px; }
                .chat-input-row { display: flex; gap: 6px; padding: 8px; border-top: 1px solid #F2ECFF; }
                .chat-input-row input { margin: 0; flex: 1; }
                .chat-input-row button { width: auto; margin: 0; padding: 8px 12px; }
              </style>
            </head>
            <body>
              <div id="toast" class="toast"></div>
              <main class="wrap">$sectionHtml</main>
              $chatbotHtml
              <script>
                var ${'$'}w = { onReady: function(fn) { document.addEventListener('DOMContentLoaded', fn); } };
                function showToast(msg) {
                  var t = document.getElementById('toast');
                  t.textContent = msg; t.style.display = 'block';
                  setTimeout(function(){ t.style.display = 'none'; }, 2500);
                }
                function submitBooking() {
                  var name = document.getElementById('cust-name')?.value || 'Guest';
                  showToast('Booking saved for ' + name);
                }
                var chatMessages = []; // Always starts EMPTY for Viewers
                function toggleChat() {
                  var box = document.getElementById('chat-box');
                  if (box) box.style.display = box.style.display === 'none' ? 'block' : 'none';
                }
                function renderChat() {
                  var log = document.getElementById('chat-log');
                  if (!log) return;
                  log.innerHTML = '';
                  chatMessages.forEach(function(m) {
                    var div = document.createElement('div');
                    div.className = m.role === 'user' ? 'msg-user' : 'msg-bot';
                    div.textContent = m.text;
                    log.appendChild(div);
                  });
                }
                function sendChat() {
                  var inp = document.getElementById('chat-msg');
                  var txt = (inp && inp.value || '').trim();
                  if (!txt) return;
                  chatMessages.push({ role: 'user', text: txt });
                  var reply = 'Thanks for messaging $safeTitle! We accept Visa, Mastercard, Apple Pay, Stripe & PayPal 24/7.';
                  if (txt.toLowerCase().includes('price') || txt.includes('${currency.symbol}') || txt.includes('$')) reply = 'Packages start at ${currency.symbol}49 ${currency.label} with instant Stripe or PayPal checkout.';
                  chatMessages.push({ role: 'bot', text: reply });
                  if (window.AppFactoryPrivacy) window.AppFactoryPrivacy.saveChat(chatMessages);
                  inp.value = '';
                  renderChat();
                }
              </script>
              <script>$safeVelo</script>
            </body>
            </html>
        """.trimIndent()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BrandPurpleDark,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("wix_studio_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = copy.backLabel
                        )
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.ViewQuilt,
                            contentDescription = null,
                            tint = BrandOrange,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(copy.wixStudioBtn, style = MaterialTheme.typography.titleMedium)
                    }
                },
                modifier = Modifier.statusBarsPadding()
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            SecondaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = BrandPurple
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.ViewQuilt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Drag & Drop")
                        }
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(copy.wixVeloLabel)
                        }
                    }
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (selectedTab == 0) {
                    OutlinedTextField(
                        value = appTitle,
                        onValueChange = { appTitle = it.take(60) },
                        label = { Text("App Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = heroHeadline,
                        onValueChange = { heroHeadline = it.take(120) },
                        label = { Text("Hero Headline") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("#7C3AED" to "Purple", "#F97316" to "Orange", "#0EA5E9" to "Ocean").forEach { (hex, name) ->
                            val selected = accentHex == hex
                            Surface(
                                color = if (selected) BrandPurpleSoft else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.5.dp, if (selected) BrandPurple else MaterialTheme.colorScheme.outline),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { accentHex = hex }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(name, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = stripeLink,
                            onValueChange = { stripeLink = it.take(200) },
                            label = { Text("Stripe Checkout URL") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = paypalLink,
                            onValueChange = { paypalLink = it.take(200) },
                            label = { Text("PayPal Link") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    blocks.forEachIndexed { index, block ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DragIndicator,
                                    contentDescription = null,
                                    tint = BrandPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(block.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        block.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (index > 0) {
                                            val item = blocks.removeAt(index)
                                            blocks.add(index - 1, item)
                                        }
                                    },
                                    enabled = index > 0,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up")
                                }
                                IconButton(
                                    onClick = {
                                        if (index < blocks.lastIndex) {
                                            val item = blocks.removeAt(index)
                                            blocks.add(index + 1, item)
                                        }
                                    },
                                    enabled = index < blocks.lastIndex,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down")
                                }
                                Switch(
                                    checked = block.enabled,
                                    onCheckedChange = { checked ->
                                        blocks[index] = block.copy(enabled = checked)
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Write custom Wix Velo JavaScript (\$w.onReady) injected directly into your live app:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                veloCode += "\nshowToast('20% US Launch Discount Active!');"
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("+ Promo Toast")
                        }
                        OutlinedButton(
                            onClick = {
                                veloCode += "\ndocument.body.style.borderTop = '6px solid #F97316';"
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("+ Brand Accent")
                        }
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = veloCode,
                            onValueChange = { veloCode = it.take(15_000) },
                            minLines = 10,
                            maxLines = 18,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface)
                                .testTag("wix_velo_code_input")
                        )
                    }
                }
            }

            Box(modifier = Modifier.padding(16.dp)) {
                GradientActionButton(
                    text = copy.buildButtonCta,
                    icon = Icons.Filled.RocketLaunch,
                    onClick = {
                        val enabledFeatures = blocks.filter { it.enabled }.map { it.title }
                        onPublishBuiltApp(
                            appTitle,
                            heroHeadline,
                            accentHex,
                            enabledFeatures,
                            compileWixHtml()
                        )
                    },
                    testTagName = "wix_studio_publish_button"
                )
            }
        }
    }
}
