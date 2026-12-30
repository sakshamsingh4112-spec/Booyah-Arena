package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.ui.platform.LocalContext
import java.util.Calendar
import com.example.util.FormatUtil
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CoinBucket
import com.example.data.MatchParticipantEntity
import com.example.data.MatchStatus
import com.example.data.ParticipantPayoutInput
import com.example.data.TournamentMatchEntity
import com.example.data.TournamentMode
import com.example.data.UserEntity
import com.example.ui.theme.BooyahFlame
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonSurfaceHigh
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val FREE_FIRE_MAPS = listOf("Bermuda", "Purgatory", "Kalahari", "Alpine", "Nexterra")

@Composable
private fun adminFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = TacticalCyan,
    unfocusedBorderColor = CarbonBorder,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = TacticalCyan,
    unfocusedLabelColor = TextSecondary,
    focusedContainerColor = CarbonSurfaceHigh,
    unfocusedContainerColor = CarbonSurfaceHigh,
)

@Composable
fun CreateMatchDialog(
    onDismiss: () -> Unit,
    onCreate: (
        title: String,
        mode: TournamentMode,
        mapName: String,
        maxSlots: Int,
        scheduledAtMillis: Long,
        roomId: String,
        roomPassword: String,
    ) -> Unit,
) {
    val context = LocalContext.current
    var selectedMode by remember { mutableStateOf(TournamentMode.BR_FULL_MAP) }
    var title by remember { mutableStateOf("${selectedMode.shortName} Match #1") }
    var selectedMap by remember { mutableStateOf("Bermuda") }
    var maxSlotsText by remember { mutableStateOf(selectedMode.defaultMaxSlots.toString()) }
    var scheduledMillis by remember { mutableStateOf(System.currentTimeMillis() + 2 * 3_600_000L) }
    var roomId by remember { mutableStateOf("") }
    var roomPassword by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(22.dp),
            color = CarbonSurface,
            border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.5f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Schedule New Match", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                Text("SELECT MODE (5 OPTIONS)", style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TournamentMode.entries) { mode ->
                        val active = mode == selectedMode
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    selectedMode = mode
                                    maxSlotsText = mode.defaultMaxSlots.toString()
                                    title = "${mode.shortName} Match"
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) BooyahFlame else CarbonSurfaceHigh,
                            border = BorderStroke(1.dp, if (active) BooyahFlame else CarbonBorder),
                        ) {
                            Text(
                                text = mode.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ChampionGold.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.35f)),
                ) {
                    Text(
                        text = selectedMode.rulesText,
                        style = MaterialTheme.typography.bodySmall,
                        color = ChampionGold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Match Title") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_match_title_input"),
                )

                Text("MAP", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FREE_FIRE_MAPS) { map ->
                        val active = map == selectedMap
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedMap = map },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) TacticalCyan else CarbonSurfaceHigh,
                            border = BorderStroke(1.dp, if (active) TacticalCyan else CarbonBorder),
                        ) {
                            Text(
                                text = map,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) ObsidianBg else TextPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = maxSlotsText,
                    onValueChange = { maxSlotsText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Total Slots") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )

                // Real Date & Time Pickers
                Text("MATCH DATE & TIME", style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CarbonSurfaceHigh,
                    border = BorderStroke(1.dp, CarbonBorder),
                ) {
                    Text(
                        text = FormatUtil.formatDateTime(scheduledMillis),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ChampionGold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = scheduledMillis }
                            DatePickerDialog(
                                context,
                                { _, year, month, day ->
                                    val updated = Calendar.getInstance().apply {
                                        timeInMillis = scheduledMillis
                                        set(Calendar.YEAR, year)
                                        set(Calendar.MONTH, month)
                                        set(Calendar.DAY_OF_MONTH, day)
                                    }
                                    scheduledMillis = updated.timeInMillis
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH),
                            ).show()
                        },
                        border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_pick_date_button"),
                    ) {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PICK DATE", style = MaterialTheme.typography.labelMedium, color = TacticalCyan)
                    }
                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = scheduledMillis }
                            TimePickerDialog(
                                context,
                                { _, hour, minute ->
                                    val updated = Calendar.getInstance().apply {
                                        timeInMillis = scheduledMillis
                                        set(Calendar.HOUR_OF_DAY, hour)
                                        set(Calendar.MINUTE, minute)
                                        set(Calendar.SECOND, 0)
                                    }
                                    scheduledMillis = updated.timeInMillis
                                },
                                cal.get(Calendar.HOUR_OF_DAY),
                                cal.get(Calendar.MINUTE),
                                false,
                            ).show()
                        },
                        border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_pick_time_button"),
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PICK TIME", style = MaterialTheme.typography.labelMedium, color = TacticalCyan)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = roomId,
                        onValueChange = { roomId = it },
                        label = { Text("Room ID (Opt)") },
                        singleLine = true,
                        colors = adminFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = roomPassword,
                        onValueChange = { roomPassword = it },
                        label = { Text("Password (Opt)") },
                        singleLine = true,
                        colors = adminFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                }

                Button(
                    onClick = {
                        val slots = maxSlotsText.toIntOrNull() ?: selectedMode.defaultMaxSlots
                        onCreate(title, selectedMode, selectedMap, slots, scheduledMillis, roomId, roomPassword)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BooyahFlame, contentColor = TextPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("admin_publish_match_button"),
                ) {
                    Text("PUBLISH MATCH LIVE", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun EditMatchDialog(
    match: TournamentMatchEntity,
    onDismiss: () -> Unit,
    onSave: (roomId: String, roomPassword: String, status: MatchStatus) -> Unit,
) {
    var roomId by remember { mutableStateOf(match.roomId) }
    var roomPassword by remember { mutableStateOf(match.roomPassword) }
    var status by remember { mutableStateOf(match.statusEnum) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CarbonSurface,
            border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.5f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Update Match & Room", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(match.title, style = MaterialTheme.typography.bodySmall, color = TacticalCyan)

                OutlinedTextField(
                    value = roomId,
                    onValueChange = { roomId = it },
                    label = { Text("Room ID") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = roomPassword,
                    onValueChange = { roomPassword = it },
                    label = { Text("Room Password") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("STATUS", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MatchStatus.entries) { s ->
                        val active = s == status
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { status = s },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) TacticalCyan else CarbonSurfaceHigh,
                            border = BorderStroke(1.dp, if (active) TacticalCyan else CarbonBorder),
                        ) {
                            Text(
                                text = s.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) ObsidianBg else TextPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(roomId, roomPassword, status) },
                        colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianBg),
                    ) {
                        Text("SAVE")
                    }
                }
            }
        }
    }
}

private data class EditablePayoutRow(
    val participantId: Long,
    val userId: Long,
    val playerName: String,
    val freeFireUid: String,
    val slotNumber: Int,
    val placementText: String,
    val killsText: String,
    val isMostKill: Boolean,
    val coinsText: String,
)

@Composable
fun MatchResultsDialog(
    match: TournamentMatchEntity,
    participants: List<MatchParticipantEntity>,
    onDismiss: () -> Unit,
    onSubmit: (List<ParticipantPayoutInput>) -> Unit,
) {
    val rows = remember(participants) {
        mutableStateListOf<EditablePayoutRow>().apply {
            participants.forEach { p ->
                add(
                    EditablePayoutRow(
                        participantId = p.id,
                        userId = p.userId,
                        playerName = p.playerName,
                        freeFireUid = p.freeFireUid,
                        slotNumber = p.slotNumber,
                        placementText = if (p.placement > 0) p.placement.toString() else "",
                        killsText = if (p.kills > 0) p.kills.toString() else "0",
                        isMostKill = p.isMostKill,
                        coinsText = if (p.coinsAwarded > 0) p.coinsAwarded.toString() else "0",
                    ),
                )
            }
        }
    }

    fun calculateRowCoins(row: EditablePayoutRow): Int {
        val kills = row.killsText.toIntOrNull() ?: 0
        val place = row.placementText.toIntOrNull() ?: 0
        return when (match.modeEnum) {
            TournamentMode.BR_FULL_MAP -> kills * match.perKillReward
            TournamentMode.BR_HIGH_ENTRY -> kills * match.perKillReward
            TournamentMode.BR_SURVIVAL -> {
                val placeReward = when (place) {
                    1 -> match.firstPrize
                    2 -> match.secondPrize
                    3 -> match.thirdPrize
                    else -> 0
                }
                val mkReward = if (row.isMostKill) match.mostKillReward else 0
                placeReward + mkReward
            }
            TournamentMode.CS_4V4 -> if (place == 1) match.winReward else 0
            TournamentMode.CS_1V1_HEADSHOT -> if (place == 1) match.winReward else 0
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            shape = RoundedCornerShape(22.dp),
            color = CarbonSurface,
            border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.55f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Match Results & Payouts", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("${match.title} (${match.modeEnum.displayName})", style = MaterialTheme.typography.bodySmall, color = ChampionGold)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                Text(
                    text = match.modeEnum.rulesText,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )

                if (rows.isEmpty()) {
                    Text(
                        text = "No players have joined this match yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(vertical = 20.dp),
                    )
                } else {
                    OutlinedButton(
                        onClick = {
                            for (i in rows.indices) {
                                val r = rows[i]
                                rows[i] = r.copy(coinsText = calculateRowCoins(r).toString())
                            }
                        },
                        border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("auto_calculate_payouts_button"),
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("AUTO-CALCULATE COINS FROM RULES", style = MaterialTheme.typography.labelLarge, color = ChampionGold)
                    }

                    rows.forEachIndexed { idx, row ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CarbonSurfaceHigh,
                            border = BorderStroke(1.dp, CarbonBorder),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "#${row.slotNumber} ${row.playerName}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary,
                                    )
                                    Text("UID: ${row.freeFireUid}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = row.placementText,
                                        onValueChange = { v ->
                                            rows[idx] = row.copy(placementText = v.filter(Char::isDigit).take(2))
                                        },
                                        label = { Text("Rank") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        colors = adminFieldColors(),
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedTextField(
                                        value = row.killsText,
                                        onValueChange = { v ->
                                            rows[idx] = row.copy(killsText = v.filter(Char::isDigit).take(2))
                                        },
                                        label = { Text("Kills") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        colors = adminFieldColors(),
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedTextField(
                                        value = row.coinsText,
                                        onValueChange = { v ->
                                            rows[idx] = row.copy(coinsText = v.filter(Char::isDigit).take(6))
                                        },
                                        label = { Text("Coins") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        colors = adminFieldColors(),
                                        modifier = Modifier.weight(1.2f),
                                    )
                                }
                                if (match.modeEnum == TournamentMode.BR_SURVIVAL) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = row.isMostKill,
                                            onCheckedChange = { checked ->
                                                rows[idx] = row.copy(isMostKill = checked)
                                            },
                                            colors = CheckboxDefaults.colors(checkedColor = ChampionGold),
                                        )
                                        Text(
                                            text = "Most Kills Reward (+${match.mostKillReward} coins)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ChampionGold,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = CarbonBorder)

                    Button(
                        onClick = {
                            val inputs = rows.map { r ->
                                ParticipantPayoutInput(
                                    participantId = r.participantId,
                                    userId = r.userId,
                                    placement = r.placementText.toIntOrNull() ?: 0,
                                    kills = r.killsText.toIntOrNull() ?: 0,
                                    isMostKill = r.isMostKill,
                                    coinsToAward = r.coinsText.toIntOrNull() ?: 0,
                                )
                            }
                            onSubmit(inputs)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("submit_match_payouts_button"),
                    ) {
                        Text("CREDIT WINNING COINS & COMPLETE", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun AdjustUserCoinsDialog(
    user: UserEntity,
    onDismiss: () -> Unit,
    onConfirm: (amount: Int, isAdd: Boolean, bucket: CoinBucket, reason: String) -> Unit,
) {
    var amountText by remember { mutableStateOf("") }
    var isAdd by remember { mutableStateOf(true) }
    var bucketIndex by remember { mutableIntStateOf(0) } // 0 = Deposit, 1 = Winning
    var reason by remember { mutableStateOf("") }

    val bucket = if (bucketIndex == 0) CoinBucket.DEPOSIT else CoinBucket.WINNING
    val parsedAmount = amountText.toIntOrNull() ?: 0

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CarbonSurface,
            border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.5f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Adjust Coins: ${user.name}", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(
                    "Deposit: ${user.depositBalance}  •  Winning: ${user.winningBalance}  •  Total: ${user.totalBalance}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ChampionGold,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { isAdd = true },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isAdd) EmeraldWin else CarbonSurfaceHigh,
                        border = BorderStroke(1.dp, if (isAdd) EmeraldWin else CarbonBorder),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("ADD (+)", style = MaterialTheme.typography.labelLarge, color = if (isAdd) ObsidianBg else TextPrimary)
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { isAdd = false },
                        shape = RoundedCornerShape(10.dp),
                        color = if (!isAdd) CrimsonAlert else CarbonSurfaceHigh,
                        border = BorderStroke(1.dp, if (!isAdd) CrimsonAlert else CarbonBorder),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("DEDUCT (-)", style = MaterialTheme.typography.labelLarge, color = if (!isAdd) ObsidianBg else TextPrimary)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { bucketIndex = 0 },
                        shape = RoundedCornerShape(10.dp),
                        color = if (bucketIndex == 0) TacticalCyan else CarbonSurfaceHigh,
                        border = BorderStroke(1.dp, if (bucketIndex == 0) TacticalCyan else CarbonBorder),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("DEPOSIT", style = MaterialTheme.typography.labelMedium, color = if (bucketIndex == 0) ObsidianBg else TextPrimary)
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { bucketIndex = 1 },
                        shape = RoundedCornerShape(10.dp),
                        color = if (bucketIndex == 1) ChampionGold else CarbonSurfaceHigh,
                        border = BorderStroke(1.dp, if (bucketIndex == 1) ChampionGold else CarbonBorder),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("WINNING", style = MaterialTheme.typography.labelMedium, color = if (bucketIndex == 1) ObsidianBg else TextPrimary)
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit).take(6) },
                    label = { Text("Coins Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_coin_amount_input"),
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason (Optional)") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm(parsedAmount, isAdd, bucket, reason) },
                        enabled = parsedAmount > 0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isAdd) EmeraldWin else CrimsonAlert,
                            contentColor = ObsidianBg,
                        ),
                        modifier = Modifier.testTag("admin_confirm_coin_adjust_button"),
                    ) {
                        Text(if (isAdd) "ADD COINS" else "DEDUCT COINS")
                    }
                }
            }
        }
    }
}
