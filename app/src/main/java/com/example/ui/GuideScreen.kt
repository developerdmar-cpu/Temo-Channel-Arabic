package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.ChannelArabizer
import com.example.data.Dictionaries
import com.example.data.SelfTestCase
import com.example.data.TatweelStretcher
import com.example.data.ThemeMode
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.viewmodel.AppUiState

@Composable
fun GuideScreen(
    state: AppUiState,
    onThemeModeSelect: (ThemeMode) -> Unit,
    onUserDictChange: (String) -> Unit,
    onRunSelfTests: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var testInput by remember { mutableStateOf("") }

    val userDictMap = remember(state.userDictText) {
        ChannelArabizer.parseUserDictionaryText(state.userDictText)
    }

    val livePreview = remember(testInput, userDictMap, state.allowPhoneticFallback, state.tatweelLevel) {
        if (testInput.isBlank()) {
            null
        } else {
            val known = ChannelArabizer.arabizeKnown(testInput, userDictMap)
            if (known != null) {
                Triple(
                    TatweelStretcher.stretch(known, state.tatweelLevel.level),
                    "قاموس القنوات المشهورة",
                    emptyList<String>(),
                )
            } else {
                val auto = ChannelArabizer.autoArabize(
                    name = testInput,
                    userDict = userDictMap,
                    allowPhoneticFallback = state.allowPhoneticFallback,
                )
                Triple(
                    auto.arabicName?.let { TatweelStretcher.stretch(it, state.tatweelLevel.level) },
                    if (auto.arabicName != null) "إملاء القاموس التلقائي" else "كلمات غير معروفة (بدون تخمين)",
                    auto.unknownWords,
                )
            }
        }
    }

    val passedCount = state.selfTestResults.count { it.passed }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Developer Temo Signature Card
            item {
                DeveloperSignatureCard(
                    knownCount = Dictionaries.KNOWN_CHANNELS.size,
                    wordCount = Dictionaries.WORD_DICTIONARY.size,
                    userDictCount = userDictMap.size,
                )
            }

            // Theme Appearance Selector
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Brightness4,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "مظهر التطبيق",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ThemeMode.entries.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    selected = state.themeMode == mode,
                                    onClick = { onThemeModeSelect(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size),
                                    modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
                                ) {
                                    Text(mode.labelAr)
                                }
                            }
                        }
                    }
                }
            }

            // Live Arabization Tester & User Dictionary Editor
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Book,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column {
                                Text(
                                    text = "تجربة القاموس وقاموس كلماتك",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = "${Dictionaries.KNOWN_CHANNELS.size} قناة مشهورة • ${Dictionaries.WORD_DICTIONARY.size} كلمة • ${userDictMap.size} من إضافاتك",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        OutlinedTextField(
                            value = testInput,
                            onValueChange = { testInput = it },
                            label = { Text("جرّب تعريب أي اسم قناة") },
                            placeholder = { Text("مثال: MBC Masr أو AL SA3AA DRAMA") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("guide_tester_input"),
                        )
                        if (livePreview != null) {
                            val (arText, sourceLabel, unknowns) = livePreview
                            val testCat = ChannelArabizer.classify(testInput, arText ?: testInput)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = arText ?: "لم يتم التعريب (كلمات مجهولة)",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                        CategoryBadge(category = testCat, compact = true)
                                    }
                                    Text(
                                        text = if (unknowns.isNotEmpty()) {
                                            "$sourceLabel: ${unknowns.joinToString("، ")}"
                                        } else {
                                            sourceLabel
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = state.userDictText,
                            onValueChange = onUserDictChange,
                            label = { Text("قاموس كلماتك (سطر لكل كلمة: word=عربي)") },
                            placeholder = { Text("myword=كلمتي\nmy channel=قناتي") },
                            minLines = 4,
                            maxLines = 8,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("guide_user_dict_input"),
                        )
                    }
                }
            }

            // Built-in Self-Test Panel (12 assertions from Specification Section 6)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "الفحص الذاتي للمحرك",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = if (state.selfTestResults.isEmpty()) {
                                        "يتحقق من 12 اختبارًا للقاموس والتهجئة والتطويل وترميز UTF-16."
                                    } else {
                                        "نجح $passedCount من أصل ${state.selfTestResults.size} اختبارًا."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Button(
                            onClick = onRunSelfTests,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("run_self_tests_button"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تشغيل الفحص الذاتي (12 اختبار)")
                        }
                    }
                }
            }

            if (state.selfTestResults.isNotEmpty()) {
                items(state.selfTestResults, key = { it.name }) { tc ->
                    SelfTestRowCard(tc)
                }
            }

            // Samsung N5300 USB Transfer Guide
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Usb,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "خطوات التشغيل على سامسونج N5300",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        GuideStepRow(
                            number = "1",
                            title = "تصدير القنوات من نفس التلفزيون",
                            body = "وصّل فلاشة USB بالتلفزيون ← الإعدادات ← البث ← إعدادات الخبير ← نقل قائمة القنوات ← تصدير إلى USB.",
                        )
                        GuideStepRow(
                            number = "2",
                            title = "استيراد وتعديل الملف",
                            body = "انقل ملف القنوات (.zip) إلى الهاتف، افتحه داخل التطبيق، واضغط «طبّق التعريب والترتيب». تبقى قوائم المفضلة SRV_FAV ومعرّفات srvId كما هي.",
                        )
                        GuideStepRow(
                            number = "3",
                            title = "استيراد الملف الجديد",
                            body = "احفظ الملف الجديد على الفلاشة، وصّلها بنفس التلفزيون ← نقل قائمة القنوات ← استيراد من USB، ثم أعد تشغيل التلفزيون.",
                        )
                    }
                }
            }

            // Honest TV Limitations Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                            )
                            Text(
                                text = "ملاحظات صريحة حول تلفزيون سامسونج",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        Text(
                            text = "• لا يمكن لأي تطبيق تغيير نوع أو حجم أو وزن أو لون الخط داخل قوائم تلفزيون سامسونج؛ ميزة التطويل (ـ) تمد الحروف فقط وقد تؤثر على البحث الصوتي أو تقصّ الأسماء الطويلة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "• لا نستطيع ضمان قبول كل تلفزيون أو إصدار سوفتوير للملف المعدّل. صدّر الملف دائمًا من نفس التلفزيون واستورده لنفس التلفزيون (ملف 1290 قد لا يُقبل على 1400)، واحتفظ دائمًا بنسخة احتياطية.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "• الخصوصية: التطبيق بدون Firebase وبدون أي مفتاح API. كل ملفات القنوات وقواعد SQLite تُعالَج محليًا على هاتفك فقط. عند استخدام زر الترجمة المجانية تُرسل أسماء القنوات النصية فقط دون الملف أو قاعدة البيانات.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SelfTestRowCard(tc: SelfTestCase) {
    val accent = if (tc.passed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (tc.passed) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                contentDescription = if (tc.passed) "نجح" else "فشل",
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = tc.name,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = if (tc.passed) "النتيجة: ${tc.actual}" else "المتوقع: ${tc.expected} • الفعلي: ${tc.actual}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DeveloperSignatureCard(
    knownCount: Int,
    wordCount: Int,
    userDictCount: Int,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = EmeraldDeep,
        shadowElevation = 4.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF0A3D32),
                            EmeraldDeep,
                            Color(0xFF102420),
                        )
                    )
                )
                .padding(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF39C6AA).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Code,
                                contentDescription = "Developer Temo",
                                tint = Color(0xFFF0BC58),
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Column {
                                Text(
                                    text = "DEVELOPED BY",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                    ),
                                    color = Color(0xFF8FB8AF),
                                )
                                Text(
                                    text = "Developer Temo",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color(0xFFFFE1A6),
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.1f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tv,
                                contentDescription = null,
                                tint = Color(0xFF7CF0D6),
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "N5300",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = Color.White,
                            )
                        }
                    }
                }

                Text(
                    text = "تطبيق مخصص لتعريب وترتيب وتعديل ملفات قنوات تلفزيون سامسونج N5300 مع الحفاظ الكامل على معرّفات srvId وقوائم المفضلة SRV_FAV.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD0E3DF),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.08f),
                    ) {
                        Text(
                            text = "قنوات: $knownCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF9DF0DF),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.08f),
                    ) {
                        Text(
                            text = "كلمات: $wordCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF9DF0DF),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.08f),
                    ) {
                        Text(
                            text = "كلماتك: $userDictCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFDEA0),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideStepRow(
    number: String,
    title: String,
    body: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
