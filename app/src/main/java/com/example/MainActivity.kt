package com.example

import android.content.Intent
import android.database.sqlite.SQLiteException
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import com.example.data.local.ChecklistItemEntity
import com.example.data.local.PartnerEntity
import com.example.data.local.QadhaRecordEntity
import com.example.data.local.ScheduleTurnEntity
import com.example.ui.QasmTab
import com.example.ui.QasmViewModel
import com.example.ui.components.AddManualQadhaDialog
import com.example.ui.components.ChecklistNoteDialog
import com.example.ui.components.PartnerEditorDialog
import com.example.ui.components.PostponeTurnDialog
import com.example.ui.components.QadhaDetailDialog
import com.example.ui.components.QasmBottomNavBar
import com.example.ui.components.QasmTopBar
import com.example.ui.components.SearchSchedulesSheet
import com.example.ui.components.SlotPickerDialog
import com.example.ui.components.TurnDetailBottomSheet
import com.example.ui.components.UsageGuideDialog
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.ChecklistScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RotationScreen
import com.example.ui.theme.QasmPlannerTheme
import com.example.ui.theme.QasmTheme
import com.example.util.DateUtils

private const val MAX_BACKUP_SIZE_BYTES = 10 * 1024 * 1024

private fun InputStream.readBackupText(): String {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(8 * 1024)
    var totalBytes = 0
    while (true) {
        val count = read(buffer)
        if (count < 0) break
        totalBytes += count
        if (totalBytes > MAX_BACKUP_SIZE_BYTES) {
            throw IOException("Ukuran file backup melebihi 10 MB.")
        }
        output.write(buffer, 0, count)
    }
    return String(output.toByteArray(), Charsets.UTF_8)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QasmPlannerTheme {
                QasmPlannerRoot()
            }
        }
    }
}

@Composable
private fun QasmPlannerRoot(vm: QasmViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // Modal states
    var editingPartnerPair by remember { mutableStateOf<Pair<PartnerEntity?, Int>?>(null) }
    var editingRotationSlotIndex by remember { mutableStateOf<Int?>(null) }
    var turnDetailSheetTarget by remember { mutableStateOf<ScheduleTurnEntity?>(null) }
    var postponeDialogPair by remember { mutableStateOf<Pair<ScheduleTurnEntity, Boolean>?>(null) }
    var qadhaDetailTarget by remember { mutableStateOf<QadhaRecordEntity?>(null) }
    var showAddManualQadha by remember { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var showUsageGuide by remember { mutableStateOf(false) }
    var editingChecklistItem by remember { mutableStateOf<ChecklistItemEntity?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showRestoreBackupConfirm by remember { mutableStateOf(false) }

    val createBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                try {
                    val backupJson = vm.exportBackup()
                    withContext(Dispatchers.IO) {
                        val output = context.contentResolver.openOutputStream(uri)
                            ?: throw IOException("Lokasi penyimpanan tidak dapat dibuka.")
                        output.bufferedWriter(Charsets.UTF_8).use { it.write(backupJson) }
                    }
                    vm.showMessage("Backup berhasil disimpan.")
                } catch (error: IOException) {
                    vm.showMessage("Backup gagal disimpan: ${error.message ?: "lokasi tidak dapat diakses"}")
                } catch (error: IllegalArgumentException) {
                    vm.showMessage("Data backup tidak valid: ${error.message ?: "periksa kembali data"}")
                } catch (error: SQLiteException) {
                    vm.showMessage("Data perangkat gagal dibaca untuk backup.")
                }
            }
        }
    }
    val restoreBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                try {
                    val backupJson = withContext(Dispatchers.IO) {
                        val input = context.contentResolver.openInputStream(uri)
                            ?: throw IOException("File backup tidak dapat dibuka.")
                        input.use { it.readBackupText() }
                    }
                    vm.restoreBackup(backupJson)
                } catch (error: IOException) {
                    vm.showMessage("File backup gagal dibaca: ${error.message ?: "periksa akses file"}")
                } catch (error: IllegalArgumentException) {
                    vm.showMessage(error.message ?: "File backup tidak valid. Data saat ini tetap aman.")
                } catch (error: SQLiteException) {
                    vm.showMessage("Pemulihan gagal saat menyimpan data. Data sebelumnya tetap aman.")
                }
            }
        }
    }

    // Back press on secondary tabs returns cleanly to Kalender
    BackHandler(enabled = state.activeTab != QasmTab.CALENDAR) {
        vm.selectTab(QasmTab.CALENDAR)
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.clearSnackbar()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            when (state.activeTab) {
                QasmTab.CALENDAR -> QasmTopBar(
                    title = "QasmPlanner",
                    showLogo = true,
                    actions = {
                        IconButton(
                            onClick = { showUsageGuide = true },
                            modifier = Modifier.testTag("topbar_help_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.HelpOutline,
                                contentDescription = "Buka panduan penggunaan",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(
                            onClick = { showSearchSheet = true },
                            modifier = Modifier.testTag("topbar_search_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Cari jadwal",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(
                            onClick = { vm.selectTab(QasmTab.PROFILE) },
                            modifier = Modifier.testTag("topbar_profile_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountCircle,
                                contentDescription = "Buka profil",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                )
                QasmTab.ROTATION -> QasmTopBar(
                    title = "Pengaturan Rotasi (Maks 4)",
                    showBack = true,
                    onBack = { vm.selectTab(QasmTab.CALENDAR) },
                )
                QasmTab.CHECKLIST -> QasmTopBar(
                    title = "Checklist Pamit & Safar",
                    showBack = true,
                    onBack = { vm.selectTab(QasmTab.CALENDAR) },
                )
                QasmTab.PROFILE -> QasmTopBar(
                    title = "Pasangan & Pengingat",
                    showBack = true,
                    onBack = { vm.selectTab(QasmTab.CALENDAR) },
                )
            }
        },
        bottomBar = {
            QasmBottomNavBar(
                activeTab = state.activeTab,
                pendingQadhaCount = state.pendingQadhaRecords.size,
                onSelectTab = vm::selectTab,
            )
        },
    ) { innerPadding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            Crossfade(
                targetState = state.activeTab,
                animationSpec = tween(durationMillis = 220),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                label = "qasm_tab_transition",
            ) { tab ->
                when (tab) {
                    QasmTab.CALENDAR -> CalendarScreen(
                        state = state,
                        onPrevMonth = vm::prevMonth,
                        onNextMonth = vm::nextMonth,
                        onJumpJan2027 = vm::jumpToJan2027,
                        onTurnClick = { turn ->
                            vm.selectTurn(turn)
                            turnDetailSheetTarget = turn
                        },
                        onOpenChecklistForTurn = { turn ->
                            vm.selectTurn(turn, alsoOpenChecklist = true)
                        },
                        onMarkPostponedClick = { turn ->
                            if (turn.status == ScheduleTurnEntity.TURN_STATUS_POSTPONED) {
                                vm.restoreTurn(turn)
                            } else {
                                postponeDialogPair = turn to false
                            }
                        },
                        onPartnerLegendClick = { partner, slotOrder ->
                            editingPartnerPair = partner to slotOrder
                        },
                    )

                    QasmTab.ROTATION -> RotationScreen(
                        state = state,
                        onSlotClick = { idx -> editingRotationSlotIndex = idx },
                        onAddSlotClick = {
                            val firstActive = state.activePartners.firstOrNull()?.id
                            if (firstActive != null) vm.addDraftSlot(firstActive)
                        },
                        onAddFourthPartnerClick = {
                            editingPartnerPair = null to 4
                        },
                        onApplyPattern = vm::applyRotationPattern,
                        onQadhaClick = { record -> qadhaDetailTarget = record },
                        onOpenPostponeDialog = {
                            val target = state.selectedTurn ?: state.turns.firstOrNull()
                            if (target != null) postponeDialogPair = target to true
                        },
                        onSelectFairnessWindow = vm::setFairnessWindow,
                        onOpenAddQadhaDialog = { showAddManualQadha = true },
                    )

                    QasmTab.CHECKLIST -> ChecklistScreen(
                        state = state,
                        onSelectChecklistTurn = vm::selectChecklistTurn,
                        onToggleItem = vm::toggleChecklistItem,
                        onEditItemNote = { item -> editingChecklistItem = item },
                        onNextAdvice = vm::nextAdvice,
                        onCompleteTransition = vm::completeTransition,
                    )

                    QasmTab.PROFILE -> ProfileScreen(
                        state = state,
                        onEditPartner = { partner, slot -> editingPartnerPair = partner to slot },
                        onTogglePartnerActive = vm::togglePartnerActive,
                        onUpdateReminder = vm::updateReminder,
                        onUpdateReminderSound = vm::updateReminderSound,
                        onUpdateReminderSoundVolume = vm::updateReminderSoundVolume,
                        onTriggerTestReminder = vm::triggerTestReminder,
                        onCreateBackup = {
                            createBackupLauncher.launch("QasmPlanner-Backup.json")
                        },
                        onRestoreBackup = { showRestoreBackupConfirm = true },
                        onShareSchedule = {
                            val shareText = vm.buildShareSummaryText()
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Jadwal QasmPlanner")
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Bagikan Jadwal Qasm"))
                        },
                        onRequestResetData = { showResetConfirm = true },
                    )
                }
            }
        }
    }

    // Dialogs & Modal Bottom Sheets
    editingPartnerPair?.let { (existing, slotOrder) ->
        PartnerEditorDialog(
            existing = existing,
            slotOrder = slotOrder,
            canDelete = state.partners.size > 1,
            showAddToRotationOption = existing == null,
            onDismiss = { editingPartnerPair = null },
            onSave = { name, city, colorKey, active, nafkah, dep, note, addToRot ->
                vm.savePartner(
                    existingId = existing?.id,
                    slotOrder = existing?.slotOrder ?: slotOrder,
                    name = name,
                    city = city,
                    colorKey = colorKey,
                    isActive = active,
                    defaultNafkahNote = nafkah,
                    defaultDepartureTime = dep,
                    note = note,
                    alsoAddToRotation = addToRot,
                )
            },
            onDelete = vm::deletePartner,
        )
    }

    editingRotationSlotIndex?.let { idx ->
        val currentPartnerId = state.rotationDraftPartnerIds.getOrNull(idx) ?: return@let
        SlotPickerDialog(
            slotIndex = idx,
            totalSlots = state.rotationDraftPartnerIds.size,
            currentPartnerId = currentPartnerId,
            activePartners = state.activePartners,
            onDismiss = { editingRotationSlotIndex = null },
            onPickPartner = { partnerId -> vm.setDraftSlotPartner(idx, partnerId) },
            onMoveSlot = { toIdx -> vm.moveDraftSlot(idx, toIdx) },
            onRemoveSlot = { vm.removeDraftSlot(idx) },
        )
    }

    turnDetailSheetTarget?.let { target ->
        TurnDetailBottomSheet(
            turn = target,
            partners = state.partners,
            onDismiss = { turnDetailSheetTarget = null },
            onSaveDetail = { nights, dep, partnerId, note ->
                vm.updateTurnDetail(target, nights, dep, partnerId, note)
            },
            onOpenChecklist = { vm.selectTurn(target, alsoOpenChecklist = true) },
            onOpenPostpone = { postponeDialogPair = target to false },
            onRestore = { vm.restoreTurn(target) },
        )
    }

    postponeDialogPair?.let { (target, allowSelection) ->
        val upcoming = remember(state.turns) {
            val anchor = DateUtils.ROTATION_START_JAN_2027.toEpochDay()
            state.turns.filter {
                it.startDateEpochDay >= anchor &&
                    it.status != ScheduleTurnEntity.TURN_STATUS_POSTPONED
            }.take(8)
        }
        PostponeTurnDialog(
            targetTurn = target,
            availableTurns = upcoming,
            partners = state.partners,
            allowTurnSelection = allowSelection,
            onDismiss = { postponeDialogPair = null },
            onConfirm = { turn, reason, addToQadha, repId ->
                vm.markTurnPostponed(turn, reason, addToQadha, repId)
            },
        )
    }

    qadhaDetailTarget?.let { record ->
        val upcoming = remember(state.turns) {
            val anchor = DateUtils.ROTATION_START_JAN_2027.toEpochDay()
            state.turns.filter { it.startDateEpochDay >= anchor }.take(6)
        }
        QadhaDetailDialog(
            record = record,
            partner = state.partnerMap[record.partnerId],
            upcomingTurns = upcoming,
            partnerMap = state.partnerMap,
            onDismiss = { qadhaDetailTarget = null },
            onMarkCompleted = { vm.markQadhaCompleted(record) },
            onScheduleToTurn = { turnId -> vm.scheduleQadhaOnTurn(record, turnId) },
            onDelete = { vm.deleteQadha(record) },
        )
    }

    if (showAddManualQadha) {
        AddManualQadhaDialog(
            partners = state.partners,
            defaultDateEpochDay = DateUtils.ROTATION_START_JAN_2027.toEpochDay(),
            onDismiss = { showAddManualQadha = false },
            onSave = vm::addManualQadha,
        )
    }

    if (showSearchSheet) {
        SearchSchedulesSheet(
            query = state.searchQuery,
            onQueryChange = vm::setSearchQuery,
            turns = state.turns,
            partnerMap = state.partnerMap,
            onSelectTurn = { turn ->
                val d = DateUtils.civilFromDays(turn.startDateEpochDay)
                vm.jumpToMonth(d.year, d.month)
                vm.selectTurn(turn)
                turnDetailSheetTarget = turn
            },
            onDismiss = { showSearchSheet = false },
        )
    }

    if (showUsageGuide) {
        UsageGuideDialog(onDismiss = { showUsageGuide = false })
    }

    editingChecklistItem?.let { item ->
        ChecklistNoteDialog(
            item = item,
            onDismiss = { editingChecklistItem = null },
            onSave = { newSubtitle -> vm.updateChecklistSubtitle(item, newSubtitle) },
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = QasmTheme.colors.cardSurface,
            title = { Text("Reset Data ke Contoh Awal?") },
            text = {
                Text(
                    text = "Semua perubahan jadwal, pasangan, dan catatan qadha lokal akan dikembalikan ke konfigurasi awal Subang, Bekasi, dan Bandung mulai Januari 2027.",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.resetAllData()
                        showResetConfirm = false
                    },
                ) {
                    Text("Reset", color = QasmTheme.colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Batal") }
            },
        )
    }

    if (showRestoreBackupConfirm) {
        AlertDialog(
            onDismissRequest = { showRestoreBackupConfirm = false },
            containerColor = QasmTheme.colors.cardSurface,
            title = { Text("Pulihkan Backup?") },
            text = {
                Text(
                    text = "Data pasangan, jadwal, catatan, dan pengaturan di perangkat akan diganti dengan isi file backup. " +
                        "Pemulihan hanya diterapkan jika file valid.",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRestoreBackupConfirm = false
                        restoreBackupLauncher.launch(arrayOf("application/json", "text/json"))
                    },
                ) {
                    Text("Pilih File")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreBackupConfirm = false }) { Text("Batal") }
            },
        )
    }
}
