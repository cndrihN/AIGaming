package com.cndrih.aigaming.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cndrih.aigaming.data.SportsEventData
import com.cndrih.aigaming.domain.Sport

private val FieldText = Color.White
private val FieldMuted = Color(0xFFAAAAAA)
private val FieldBorder = Color(0xFF303030)
private val FieldGreen = Color(0xFF39E75F)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyzeEventBottomSheet(
    onDismiss: () -> Unit,
    onSubmit: (SportsEventData) -> Unit
) {
    var sportName by rememberSaveable { mutableStateOf(Sport.FOOTBALL.name) }
    var eventName by rememberSaveable { mutableStateOf("") }
    var competition by rememberSaveable { mutableStateOf("") }
    var eventTime by rememberSaveable { mutableStateOf("") }
    var venue by rememberSaveable { mutableStateOf("") }
    var participants by rememberSaveable { mutableStateOf("") }
    var dataSource by rememberSaveable { mutableStateOf("") }
    var sourceReference by rememberSaveable { mutableStateOf("") }
    var dataSnapshot by rememberSaveable { mutableStateOf("") }
    var validationMessage by rememberSaveable { mutableStateOf("") }

    val sport = Sport.entries.firstOrNull { it.name == sportName } ?: Sport.FOOTBALL
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = FieldText,
        unfocusedTextColor = FieldText,
        focusedBorderColor = FieldGreen,
        unfocusedBorderColor = FieldBorder,
        focusedLabelColor = FieldGreen,
        unfocusedLabelColor = FieldMuted,
        cursorColor = FieldGreen
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF171717)
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp).padding(bottom = 30.dp)
        ) {
            Text("Analyse sports data", color = FieldText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(
                "Submit an event snapshot. The selected OpenAI-compatible model will analyse these facts before any prediction is displayed.",
                color = FieldMuted, fontSize = 11.sp, lineHeight = 16.sp,
                modifier = Modifier.padding(top = 5.dp, bottom = 14.dp)
            )

            Text("SPORT", color = FieldGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)) {
                listOf(Sport.HORSE_RACING, Sport.HOUND_RACING).forEach { item ->
                    FilterChip(selected = sport == item, onClick = { sportName = item.name }, label = { Text(item.label, fontSize = 10.sp) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                listOf(Sport.RUGBY_LEAGUE, Sport.RUGBY_UNION, Sport.FOOTBALL).forEach { item ->
                    FilterChip(selected = sport == item, onClick = { sportName = item.name }, label = { Text(item.label, fontSize = 10.sp) })
                }
            }

            FormField(eventName, { eventName = it }, "Event / race name", "Enter the actual event name", fieldColors)
            Spacer(Modifier.height(9.dp))
            FormField(competition, { competition = it }, "Competition / race class", "League, cup, race class…", fieldColors)
            Spacer(Modifier.height(9.dp))
            FormField(eventTime, { eventTime = it }, "Event date and time", "Use the source's time zone", fieldColors)
            Spacer(Modifier.height(9.dp))
            FormField(venue, { venue = it }, "Venue / track", "Official venue or race track", fieldColors)
            Spacer(Modifier.height(9.dp))
            FormField(participants, { participants = it }, "Teams / runners / greyhounds", "Separate participants with commas", fieldColors)
            Spacer(Modifier.height(9.dp))
            FormField(dataSource, { dataSource = it }, "Data source name", "Official provider, race card, league source…", fieldColors)
            Spacer(Modifier.height(9.dp))
            FormField(sourceReference, { sourceReference = it }, "Source URL (optional)", "https://…", fieldColors)
            Spacer(Modifier.height(9.dp))
            FormField(dataSnapshot, { dataSnapshot = it }, "Sports data and statistics", "Paste recent form, results, conditions, team statistics, injuries, odds context and other sourced facts…", fieldColors, minLines = 5)

            Text(
                "Data entered here is user-supplied. The app checks its format but does not independently verify the source or facts.",
                color = FieldMuted, fontSize = 10.sp, lineHeight = 14.sp,
                modifier = Modifier.padding(top = 10.dp)
            )
            if (validationMessage.isNotBlank()) {
                Text(validationMessage, color = Color(0xFFEF5350), fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp))
            }
            Spacer(Modifier.height(13.dp))
            Button(
                onClick = {
                    val input = SportsEventData(
                        sport = sport,
                        eventName = eventName.trim(),
                        competition = competition.trim(),
                        eventTime = eventTime.trim(),
                        venue = venue.trim(),
                        participants = participants.split(',', '\n').map { it.trim() }.filter { it.isNotBlank() },
                        dataSource = dataSource.trim(),
                        sourceReference = sourceReference.trim(),
                        dataSnapshot = dataSnapshot.trim()
                    )
                    try {
                        input.validate()
                        validationMessage = ""
                        onSubmit(input)
                    } catch (error: Exception) {
                        validationMessage = error.message ?: "Please check the event details."
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FieldGreen, contentColor = Color.Black)
            ) {
                Text("Analyse with AI", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    colors: androidx.compose.material3.TextFieldColors,
    minLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        minLines = minLines,
        maxLines = if (minLines == 1) 1 else 8,
        colors = colors
    )
}
