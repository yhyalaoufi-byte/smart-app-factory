package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.AppCopy
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandPurple
import com.example.ui.theme.BrandPurpleDark
import com.example.ui.theme.BrandPurpleSoft

private data class PolicySection(val title: String, val body: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicyScreen(
    copy: AppCopy,
    language: AppLanguage,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val introBanner = when (language) {
        AppLanguage.AR -> "ضمان خصوصية ١٠٠٪: تبقى المحادثات وحالة التطبيقات في تخزين الجهاز المحلي (localStorage) فقط، مع عزل تام بين الزائر والمالك."
        AppLanguage.FR -> "Confidentialité 100% : les discussions restent strictement dans le stockage local (localStorage) de chaque appareil, sans base partagée."
        AppLanguage.ES -> "Privacidad 100% garantizada: las sesiones de chat permanecen solo en el almacenamiento local del dispositivo (localStorage), con inicio vacío para visitantes."
        AppLanguage.DE -> "100% Datenschutzgarantie: Chats bleiben ausschließlich im lokalen Gerätespeicher (localStorage), mit leerem Besucher-Start und verstecktem Admin-Bereich."
        AppLanguage.TR -> "%100 Gizlilik Garantisi: Sohbetler yalnızca cihazdaki localStorage içinde saklanır, Ziyaretçi sohbeti boş başlar ve Yönetici paneli şifreyle gizlidir."
        AppLanguage.HI -> "100% गोपनीयता गारंटी: चैट केवल डिवाइस के localStorage में रहते हैं, विज़िटर चैट खाली शुरू होता है और एडमिन पैनल पासवर्ड से छिपा रहता है।"
        AppLanguage.EN -> "100% Privacy Guarantee: chat sessions stay strictly in device-local storage (localStorage) only, with empty Viewer starts and password-hidden Admin controls."
    }

    val sections = when (language) {
        AppLanguage.AR -> listOf(
            PolicySection(
                "١. تخزين محلي فقط (localStorage) بدون قاعدة بيانات مشتركة",
                "جميع المحادثات وحالة الجلسات داخل التطبيقات المولّدة تُحفظ محلياً على جهاز كل مستخدم فقط، ولا تُرفع إلى أي قاعدة بيانات مشتركة."
            ),
            PolicySection(
                "٢. معرّف فريد لكل زائر ومحادثة فارغة عند الفتح",
                "يتم توليد معرّف UUID فريد لكل زائر (crypto.randomUUID)، وتُحفظ محادثته تحت معرّفه فقط. عند فتح التطبيق في وضع الزائر تبدأ المحادثة فارغة دائماً."
            ),
            PolicySection(
                "٣. عزل سجل المالك وإخفاء لوحة التحكم بكلمة مرور",
                "سجل المالك يُحفظ تحت ownerId ولا يُحمّل أبداً للزوار. لوحة المالك مخفية تماماً ولا تظهر إلا بعد إدخال كلمة مرور المالك المشفّرة محلياً."
            ),
            PolicySection(
                "٤. منع جلب محادثات المستخدمين الآخرين",
                "لا يقوم التطبيق مطلقاً بطلب أو عرض سجل محادثات أي مستخدم آخر."
            ),
            PolicySection(
                "٥. التحكّم في بياناتك والتصدير",
                "يمكنك مسح سجل المالك المحلي أو حذف تطبيقاتك أو تنزيل ملفات HTML ومشاركتها في أي وقت وبأمرك المباشر."
            )
        )

        AppLanguage.FR -> listOf(
            PolicySection(
                "1. Stockage local uniquement (sans base de chat partagée)",
                "Les discussions et l'état des applications générées restent exclusivement dans le stockage local (localStorage) de chaque appareil."
            ),
            PolicySection(
                "2. Identifiant unique UUID & chat vide pour les visiteurs",
                "Chaque visiteur reçoit un userId unique via crypto.randomUUID(). En mode Visiteur, le chat démarre toujours vide."
            ),
            PolicySection(
                "3. Isolation du propriétaire & Panneau Admin masqué",
                "L'historique du propriétaire est isolé sous ownerId et n'est jamais chargé pour les visiteurs. Le panneau Admin est masqué derrière un mot de passe chiffré localement."
            ),
            PolicySection(
                "4. Aucun accès à l'historique d'autres utilisateurs",
                "L'application ne récupère ni n'affiche jamais l'historique de discussion d'autres utilisateurs."
            ),
            PolicySection(
                "5. Contrôle total des données",
                "Vous pouvez effacer l'historique local, supprimer vos applications ou exporter vos fichiers HTML à tout moment."
            )
        )

        AppLanguage.ES -> listOf(
            PolicySection(
                "1. Solo almacenamiento local (sin base de chat compartida)",
                "Todos los chats y estados de las apps generadas se guardan estrictamente en el localStorage de cada dispositivo y nunca en una base de chat compartida."
            ),
            PolicySection(
                "2. UUID único por visitante y chat vacío al abrir",
                "Cada visitante recibe un userId único mediante crypto.randomUUID(). En modo Visitante, el chat siempre comienza VACÍO."
            ),
            PolicySection(
                "3. Aislamiento del propietario y Panel Admin oculto",
                "El historial del propietario se guarda solo bajo ownerId y nunca se carga para visitantes. El botón Admin está oculto detrás de una contraseña cifrada."
            ),
            PolicySection(
                "4. Cero lectura de chats de otros usuarios",
                "La aplicación nunca consulta, obtiene ni muestra el historial de chat de ningún otro usuario."
            ),
            PolicySection(
                "5. Control total de datos y exportación",
                "Puedes borrar tu chat, eliminar todos tus datos locales o exportar tus archivos HTML y códigos QR en cualquier momento."
            )
        )

        AppLanguage.DE -> listOf(
            PolicySection(
                "1. Nur lokaler Speicher (keine geteilte Chat-Datenbank)",
                "Alle Chats und App-Zustände bleiben ausschließlich im localStorage jedes Geräts und werden nie in einer gemeinsamen Chat-Datenbank gespeichert."
            ),
            PolicySection(
                "2. Eindeutige Besucher-UUID & leerer Chat beim Öffnen",
                "Jeder Besucher erhält eine eindeutige userId über crypto.randomUUID(). Im Besuchermodus startet der Chat immer LEER."
            ),
            PolicySection(
                "3. Eigentümer-Isolation & passwortgeschütztes Admin-Panel",
                "Der Verlauf des Eigentümers liegt nur unter ownerId und wird für Besucher nie geladen. Der Admin-Button bleibt bis zur Passworteingabe verborgen."
            ),
            PolicySection(
                "4. Kein Zugriff auf fremde Chats & eigener Cloud-Bereich",
                "Deine Apps werden isoliert unter /users/{userId}/apps gespeichert. Andere Nutzer können weder deine Apps noch deine Chats abrufen."
            ),
            PolicySection(
                "5. Volle Datenkontrolle & Export",
                "Du kannst deinen lokalen Verlauf löschen, deine Apps entfernen oder jederzeit eigenständige HTML-/QR-Pakete exportieren."
            )
        )

        AppLanguage.TR -> listOf(
            PolicySection(
                "1. Yalnızca Cihaz İçi localStorage (Paylaşılan Sohbet Veritabanı Yok)",
                "Tüm sohbetler ve uygulama durumları yalnızca kullanıcının kendi cihazındaki localStorage içinde tutulur ve asla ortak bir sohbet veritabanına gönderilmez."
            ),
            PolicySection(
                "2. Benzersiz Ziyaretçi UUID & Boş Sohbet Başlangıcı",
                "Her ziyaretçiye crypto.randomUUID() ile benzersiz bir userId atanır. Ziyaretçi modunda açılışta sohbet her zaman BOŞ başlar."
            ),
            PolicySection(
                "3. Sahip İzolasyonu & Şifreyle Gizlenen Yönetici Paneli",
                "Sahip geçmişi yalnızca ownerId altında tutulur ve Ziyaretçilere asla yüklenmez. Yönetici düğmesi sahip şifresi girilene kadar gizlenir."
            ),
            PolicySection(
                "4. Kullanıcılar Arası Sıfır Okuma & Özel Alan",
                "Uygulamalarınız yalnızca /users/{userId}/apps altında saklanır. Başka kullanıcıların sohbetleri veya uygulamaları asla getirilemez."
            ),
            PolicySection(
                "5. Tam Veri Kontrolü & Dışa Aktarma",
                "İstediğiniz zaman yerel geçmişi temizleyebilir, uygulamalarınızı silebilir veya HTML/QR paketlerini dışa aktarabilirsiniz."
            )
        )

        AppLanguage.HI -> listOf(
            PolicySection(
                "1. केवल डिवाइस localStorage (कोई साझा चैट डेटाबेस नहीं)",
                "सभी चैट और जेनरेट किए गए ऐप का डेटा केवल प्रत्येक डिवाइस के localStorage में रहता है और कभी भी साझा चैट डेटाबेस में नहीं जाता।"
            ),
            PolicySection(
                "2. यूनिक विज़िटर UUID और लोड पर खाली चैट",
                "प्रत्येक विज़िटर को crypto.randomUUID() से एक अनोखा userId मिलता है। विज़िटर मोड में चैट हमेशा खाली शुरू होता है।"
            ),
            PolicySection(
                "3. ओनर आइसोलेशन और पासवर्ड-सुरक्षित एडमिन पैनल",
                "ओनर इतिहास केवल ownerId के अंतर्गत सुरक्षित रहता है और विज़िटर को कभी नहीं दिखाया जाता। एडमिन बटन पासवर्ड सत्यापन के बाद ही दिखता है।"
            ),
            PolicySection(
                "4. अन्य उपयोगकर्ताओं का डेटा कभी नहीं पढ़ा जाता",
                "आपके ऐप केवल /users/{userId}/apps के निजी स्पेस में सेव होते हैं। कोई अन्य उपयोगकर्ता आपके ऐप या चैट नहीं देख सकता।"
            ),
            PolicySection(
                "5. पूर्ण डेटा नियंत्रण और एक्सपोर्ट",
                "आप कभी भी स्थानीय इतिहास मिटा सकते हैं, अपने ऐप हटा सकते हैं या HTML व QR कोड एक्सपोर्ट कर सकते हैं।"
            )
        )

        AppLanguage.EN -> listOf(
            PolicySection(
                "1. Device-Only localStorage (No Shared Chat Database)",
                "All chats and generated app runtime states are stored strictly in each device's localStorage and are never saved to or fetched from a shared chat database."
            ),
            PolicySection(
                "2. Unique Visitor UUID & Empty Chat on Viewer Load",
                "Each visitor is assigned a unique userId via crypto.randomUUID(), and chats are saved strictly under that ID. When loaded as a Viewer, the chat always starts EMPTY."
            ),
            PolicySection(
                "3. Owner Isolation & Password-Hidden Admin Panel",
                "Owner history is stored under ownerId only and is never loaded for Viewers. The Admin Panel button is completely hidden unless the Owner password is verified."
            ),
            PolicySection(
                "4. Zero Cross-User History Reads",
                "The application never queries, fetches, or displays another user's chat history."
            ),
            PolicySection(
                "5. Full Data Control & Export",
                "You can clear local owner history, delete your apps, or export standalone HTML/QR bundles at any time."
            )
        )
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
                            .testTag("privacy_back_button")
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
                            imageVector = Icons.Filled.PrivacyTip,
                            contentDescription = null,
                            tint = BrandOrange,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = copy.privacyPolicy,
                            style = MaterialTheme.typography.titleLarge
                        )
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = BrandPurpleSoft,
                    border = BorderStroke(1.dp, BrandPurple.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = null,
                            tint = BrandPurple,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = introBanner,
                            style = MaterialTheme.typography.titleSmall,
                            color = BrandPurpleDark
                        )
                    }
                }

                sections.forEach { section ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = section.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = section.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
