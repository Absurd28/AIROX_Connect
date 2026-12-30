package org.airux.connect.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.airux.connect.net.Session
import org.airux.connect.net.orEmptyList
import org.airux.connect.ui.theme.Ax
import org.airux.connect.ui.theme.Muted
import org.airux.connect.ui.theme.SectionTitle
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** A list from the PC in a sheet from below: loading, a plain error, or the content. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
private fun Sheet(path: String, close: () -> Unit, content: @Composable (JSONObject) -> Unit) {
    var got by remember { mutableStateOf<JSONObject?>(null) }
    var problem by remember { mutableStateOf("") }
    LaunchedEffect(path) {
        try { got = Session.get(path) } catch (e: Exception) { problem = e.message ?: "The PC didn't answer" }
    }
    ModalBottomSheet(onDismissRequest = close, containerColor = Ax.panel) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).semantics { testTagsAsResourceId = true }) {
            val j = got
            if (j != null) content(j) else Muted(problem.ifEmpty { "Loading…" }, Modifier.padding(vertical = 24.dp), 14)
        }
    }
}

/** What AIRA can be asked. Tapping a sentence puts it into the message box; it is not sent yet. */
@Composable
fun SkillsSheet(pick: (String) -> Unit, close: () -> Unit) = Sheet("/v1/aira/skills", close) { j ->
    LazyColumn(Modifier.testTag("skillList")) {
        item { SectionTitle("What can I ask?"); Muted("Tap a sentence to change it and send it.") }
        items(j.optJSONArray("skills").orEmptyList()) { s ->
            Column(Modifier.padding(top = 16.dp)) {
                Text(s.optString("name"), color = Ax.text, fontSize = 15.sp)
                Muted(s.optString("about"), size = 12)
                val ex = s.optJSONArray("examples")
                for (i in 0 until (ex?.length() ?: 0)) {
                    val line = ex!!.optString(i)
                    Text(line, Modifier.fillMaxWidth().clickable { pick(line) }.padding(vertical = 10.dp).testTag("skill"), color = Ax.blue, fontSize = 14.sp)
                }
            }
        }
    }
}

/** Reminders and events, what AIRA waits for, and the ideas notebook. */
@Composable
fun ListsSheet(close: () -> Unit) = Sheet("/v1/aira/lists", close) { j ->
    val ctx = LocalContext.current
    val reminders = j.optJSONArray("reminders").orEmptyList()
    val waiting = j.optJSONArray("waiting").orEmptyList()
    val ideas = j.optJSONArray("ideas").orEmptyList()
    LazyColumn(Modifier.testTag("listsList")) {
        item { SectionTitle("Reminders and events"); if (reminders.isEmpty()) Muted("Nothing planned.") }
        items(reminders) { r ->
            Column(Modifier.padding(vertical = 8.dp).testTag("reminder")) {
                Text(r.optString("text"), color = Ax.text, fontSize = 15.sp)
                Muted(whenWords(r.optString("when")) + r.optString("repeat").let { if (it.isEmpty()) "" else ", repeats: $it" }, size = 12)
            }
        }
        if (waiting.isNotEmpty()) item {
            SectionTitle("AIRA is waiting for", Modifier.padding(top = 16.dp))
            waiting.forEach { Muted(it.optString("text"), Modifier.padding(vertical = 4.dp), 14) }
        }
        item { SectionTitle("Ideas", Modifier.padding(top = 16.dp)); if (ideas.isEmpty()) Muted("No ideas saved yet.") }
        items(ideas) { i ->
            Row(Modifier.fillMaxWidth().testTag("idea"), verticalAlignment = Alignment.CenterVertically) {
                Text(i.optString("name"), Modifier.weight(1f), color = Ax.text, fontSize = 15.sp)
                TextButton({ fetchFile(ctx, i.optString("path")) }) { Text("Save") }
            }
        }
    }
}

/** "2026-11-15T18:00" as "Tomorrow, 18:00" or "Sun 15 Nov, 18:00". */
fun whenWords(iso: String, today: LocalDate = LocalDate.now()): String = try {
    val t = LocalDateTime.parse(iso)
    val day = when (t.toLocalDate()) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        else -> t.format(DateTimeFormatter.ofPattern(if (t.year == today.year) "EEE d MMM" else "EEE d MMM yyyy"))
    }
    "$day, ${t.format(DateTimeFormatter.ofPattern("HH:mm"))}"
} catch (e: java.time.format.DateTimeParseException) { iso }
