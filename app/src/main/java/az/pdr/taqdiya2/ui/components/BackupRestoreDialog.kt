package az.pdr.taqdiya2.ui.components

import android.appwidget.AppWidgetManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import az.pdr.taqdiya2.ui.theme.LocalReduceMotion
import az.pdr.taqdiya2.ui.theme.ambientCardBorder
import az.pdr.taqdiya2.ui.theme.tactilePressScale
import az.pdr.taqdiya2.ui.viewmodel.HomePrepUiState
import az.pdr.taqdiya2.util.BackupManager
import az.pdr.taqdiya2.util.WidgetSortHelper
import az.pdr.taqdiya2.widget.TaqdiyaPocketWidgetProvider
import az.pdr.taqdiya2.widget.TaqdiyaQuickActionsWidgetProvider
import az.pdr.taqdiya2.widget.TaqdiyaVendorBalanceWidgetProvider
import az.pdr.taqdiya2.widget.TaqdiyaWidgetProvider
import az.pdr.taqdiya2.widget.WidgetContracts
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BackupRestoreContent(
    uiState: HomePrepUiState,
    onExportBackupJson: suspend () -> String,
    onImportBackupJson: suspend (String) -> Result<String>,
    onNotifyMessage: (String) -> Unit,
    onUpdateWidgetBackgroundOpacity: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current

    var showPasteRestoreSection by remember { mutableStateOf(false) }
    var pastedBackupJson by remember { mutableStateOf("") }
    var pendingRestoreJsonForConfirmation by remember { mutableStateOf<String?>(null) }
    var autoBackupRefreshTick by remember { mutableStateOf(0) }
    val autoBackupInfo = remember(uiState.shoppingItems.size, uiState.vendorPayments.size, autoBackupRefreshTick) {
        BackupManager.getAutoBackupInfo(context)
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = onExportBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                    onNotifyMessage("تم حفظ ملف النسخة الاحتياطية في هاتفك بنجاح")
                } catch (e: Exception) {
                    onNotifyMessage("تعذر حفظ ملف النسخة الاحتياطية في الهاتف")
                }
            }
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val rawJson = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        } ?: ""
                    }
                    if (rawJson.isNotBlank()) {
                        pendingRestoreJsonForConfirmation = rawJson
                    } else {
                        onNotifyMessage("الملف المختار فارغ")
                    }
                } catch (e: Exception) {
                    onNotifyMessage("تعذر قراءة الملف المختار")
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Current Database Stats Summary Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            border = ambientCardBorder(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "محتويات كناشك المحفوظة حالياً:",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "• ${uiState.vendors.size} بائعين • ${uiState.dictionaryItems.size} سلعة في القاموس الذكي",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "• ${uiState.shoppingItems.size} أغراض في الجولة الحالية • ${uiState.priceHistory.size} سجل ثمن تاريخي",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "• ${uiState.archivedRounds.size} جولات مؤرشفة • الإعدادات والخصوصية",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Automatic Internal Rolling Backup Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auto_backup_status_card"),
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "الحفظ التلقائي الداخلي بالهاتف (مفعّل):",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                if (autoBackupInfo != null) {
                    val formattedTime = remember(autoBackupInfo.lastSavedAtMillis) {
                        SimpleDateFormat("yyyy/MM/dd - HH:mm", Locale.US)
                            .format(Date(autoBackupInfo.lastSavedAtMillis))
                    }
                    Text(
                        text = "آخر نسخة تلقائية محفوظة: $formattedTime",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val autoJson = BackupManager.readLatestAutoBackupJson(context)
                                if (!autoJson.isNullOrBlank()) {
                                    pendingRestoreJsonForConfirmation = autoJson
                                } else {
                                    onNotifyMessage("تعذر قراءة النسخة التلقائية")
                                }
                            },
                            modifier = Modifier
                                .weight(1.3f)
                                .heightIn(min = 48.dp)
                                .testTag("restore_auto_backup_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "استرجاع النسخة التلقائية",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val json = onExportBackupJson()
                                    withContext(Dispatchers.IO) {
                                        BackupManager.saveAutoBackup(context, json)
                                    }
                                    autoBackupRefreshTick++
                                    onNotifyMessage("تم تحديث النسخة التلقائية الداخلية الآن")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("force_auto_backup_now_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "حفظ الآن",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val json = onExportBackupJson()
                                withContext(Dispatchers.IO) {
                                    BackupManager.saveAutoBackup(context, json)
                                }
                                autoBackupRefreshTick++
                                onNotifyMessage("تم إنشاء النسخة التلقائية الداخلية بنجاح")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("create_first_auto_backup_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "إنشاء نسخة تلقائية داخلية الآن",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Confirmation Banner
        val confirmJson = pendingRestoreJsonForConfirmation
        val renderConfirmBanner: @Composable (String) -> Unit = { rawJson ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "تأكيد استرجاع النسخة الاحتياطية",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "سيتم استبدال البيانات الحالية ببيانات النسخة الاحتياطية المختارة. هل تريد المتابعة؟",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { pendingRestoreJsonForConfirmation = null },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("إلغاء")
                        }
                        Button(
                            onClick = {
                                scope.launch {
                                    val result = onImportBackupJson(rawJson)
                                    pendingRestoreJsonForConfirmation = null
                                    result.onSuccess { msg ->
                                        WidgetContracts.requestAllWidgetsUpdate(context)
                                        onNotifyMessage(msg)
                                        showPasteRestoreSection = false
                                        pastedBackupJson = ""
                                    }.onFailure { err ->
                                        onNotifyMessage(err.message ?: "تعذر استرجاع النسخة الاحتياطية")
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1.3f)
                                .heightIn(min = 48.dp)
                                .testTag("confirm_restore_backup_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "نعم، استرجع البيانات",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        if (reduceMotion) {
            if (confirmJson != null) renderConfirmBanner(confirmJson)
        } else {
            AnimatedVisibility(
                visible = confirmJson != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                confirmJson?.let { renderConfirmBanner(it) }
            }
        }

        // 1. Export Backup Section
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            border = ambientCardBorder(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Backup,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "تصدير نسخة احتياطية",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = {
                        val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        createDocumentLauncher.launch("taqdiya_backup_$dateStamp.json")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .tactilePressScale()
                        .testTag("export_backup_file_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(imageVector = Icons.Outlined.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "حفظ ملف النسخة (.json) في الهاتف",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val json = onExportBackupJson()
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("نسخة كناش التقدية", json))
                                onNotifyMessage("تم نسخ كود النسخة الاحتياطية الشاملة إلى الحافظة")
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("copy_backup_json_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "نسخ الكود",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val json = onExportBackupJson()
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "نسخة احتياطية - كناش التقدية")
                                    putExtra(Intent.EXTRA_TEXT, json)
                                }
                                context.startActivity(
                                    Intent.createChooser(sendIntent, "مشاركة النسخة الاحتياطية")
                                )
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("share_backup_json_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "إرسال واتساب",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // 2. Import / Restore Backup Section
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            border = ambientCardBorder(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "استرجاع نسخة احتياطية",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = {
                        openDocumentLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .tactilePressScale()
                        .testTag("import_backup_file_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(imageVector = Icons.Outlined.FolderOpen, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "اختيار ملف نسخة (.json) من الهاتف",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = { showPasteRestoreSection = !showPasteRestoreSection },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("toggle_paste_backup_section_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentPaste,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showPasteRestoreSection) {
                            "إخفاء خانة لصق الكود النصي"
                        } else {
                            "أو استرجاع عبر لصق كود النسخة"
                        },
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                val renderPasteFields: @Composable () -> Unit = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = pastedBackupJson,
                            onValueChange = { pastedBackupJson = it },
                            label = { Text("الصق كود النسخة الاحتياطية (JSON) هنا") },
                            minLines = 3,
                            maxLines = 5,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("paste_backup_json_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clipText = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                    if (clipText.isNotBlank()) {
                                        pastedBackupJson = clipText
                                    } else {
                                        onNotifyMessage("الحافظة فارغة حالياً")
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("paste_from_clipboard_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("لصق من الحافظة", fontWeight = FontWeight.Bold, maxLines = 1)
                            }

                            Button(
                                onClick = {
                                    if (pastedBackupJson.isNotBlank()) {
                                        pendingRestoreJsonForConfirmation = pastedBackupJson
                                    }
                                },
                                enabled = pastedBackupJson.isNotBlank(),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .heightIn(min = 48.dp)
                                    .testTag("submit_pasted_backup_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.tertiary
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("فحص واسترجاع", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }

                if (reduceMotion) {
                    if (showPasteRestoreSection) renderPasteFields()
                } else {
                    AnimatedVisibility(
                        visible = showPasteRestoreSection,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        renderPasteFields()
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))

        // 3. Home Screen Widgets Section
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            border = ambientCardBorder(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.tertiaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Widgets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "ودجتات الشاشة الرئيسية",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "شفافية خلفية الودجتات",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    val activeOpacity = WidgetSortHelper.normalizeOpacity(
                        uiState.appSettings.widgetBackgroundOpacity
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            100 to "100% صلب",
                            75 to "75%",
                            45 to "45%",
                            15 to "15% شفاف"
                        ).forEach { (pct, label) ->
                            val selected = activeOpacity == pct
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable { onUpdateWidgetBackgroundOpacity(pct) }
                                    .testTag("widget_opacity_$pct"),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = if (selected) {
                                    BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
                                } else {
                                    ambientCardBorder()
                                },
                                shape = RoundedCornerShape(11.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                val widgetOptions = listOf(
                    "الجيب والنواقص (4×3)" to TaqdiyaWidgetProvider::class.java,
                    "الجيب المصغّر (2×2)" to TaqdiyaPocketWidgetProvider::class.java,
                    "الاختصارات السريعة (4×2)" to TaqdiyaQuickActionsWidgetProvider::class.java,
                    "صرف البائعين (4×2)" to TaqdiyaVendorBalanceWidgetProvider::class.java
                )

                widgetOptions.forEachIndexed { idx, (title, providerClass) ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                        shape = RoundedCornerShape(13.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val appWidgetManager = AppWidgetManager.getInstance(context)
                                    val provider = ComponentName(context, providerClass)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appWidgetManager.isRequestPinAppWidgetSupported) {
                                        val pinned = appWidgetManager.requestPinAppWidget(provider, null, null)
                                        if (pinned) {
                                            onNotifyMessage("تم إرسال طلب تثبيت «$title» للشاشة الرئيسية")
                                        } else {
                                            onNotifyMessage("اضغط مطولاً على شاشة الهاتف الرئيسية واختر (التطبيقات المصغرة / Widgets) ثم التقدية")
                                        }
                                    } else {
                                        onNotifyMessage("اضغط مطولاً على شاشة الهاتف الرئيسية واختر (Widgets) ثم التقدية")
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("pin_home_widget_button_$idx"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.tertiary
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "تثبيت",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        WidgetContracts.requestAllWidgetsUpdate(context)
                        onNotifyMessage("تم تحديث بيانات جميع ودجتات الشاشة الرئيسية بنجاح")
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("refresh_home_widget_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "تحديث كل الودجتات الآن",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
fun BackupRestoreDialog(
    uiState: HomePrepUiState,
    onExportBackupJson: suspend () -> String,
    onImportBackupJson: suspend (String) -> Result<String>,
    onNotifyMessage: (String) -> Unit,
    onUpdateWidgetBackgroundOpacity: (Int) -> Unit = {},
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .padding(vertical = 18.dp),
        containerColor = MaterialTheme.colorScheme.background,
        title = {
            Text(
                text = "النسخ الاحتياطي وودجت الشاشة",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            BackupRestoreContent(
                uiState = uiState,
                onExportBackupJson = onExportBackupJson,
                onImportBackupJson = onImportBackupJson,
                onNotifyMessage = onNotifyMessage,
                onUpdateWidgetBackgroundOpacity = onUpdateWidgetBackgroundOpacity
            )
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق")
            }
        }
    )
}
