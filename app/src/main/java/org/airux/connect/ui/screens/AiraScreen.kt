package org.airux.connect.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import org.airux.connect.media.Recorder
import org.airux.connect.net.Msg
import org.airux.connect.net.Session
import org.airux.connect.net.orEmptyList
import org.airux.connect.transfer.Transfers
import org.airux.connect.ui.theme.Ax
import org.airux.connect.ui.theme.Muted
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun AiraScreen() {
    val ctx = LocalContext.current
    val list by Session.transcript.collectAsState()
    val busy by Session.busy.collectAsState()
    val airaUp by Session.airaUp.collectAsState()
    val work by Session.work.collectAsState()
    val features by Session.features.collectAsState()
    var text by remember { mutableStateOf("") }
    var sheet by remember { mutableStateOf("") }
    val rec = remember { Recorder() }
    var recording by remember { mutableStateOf(false) }
    val state = rememberLazyListState()
    val micPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (!ok) toast(ctx, "AIROX Connect needs the microphone for voice commands.")
    }
    LaunchedEffect(list.size) { if (list.isNotEmpty()) state.animateScrollToItem(list.size - 1) }

    fun toggleMic() {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            micPerm.launch(Manifest.permission.RECORD_AUDIO); return
        }
        if (!recording) {
            try { rec.start(); recording = true } catch (e: Exception) { toast(ctx, e.message ?: "microphone error") }
        } else {
            recording = false
            val wav = rec.stop()
            Session.markVoice()
            Session.scope.launch {
                try { Session.post("/v1/aira/voice", wav, "audio/wav") } catch (e: Exception) {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { toast(ctx, e.message ?: "not sent") }
                }
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        if (!airaUp) Muted("AIRA isn't running on the PC right now.", Modifier.padding(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if ("skills" in features) AssistChip({ sheet = "skills" }, { Text("What can I ask?") }, Modifier.testTag("skills"))
            if ("lists" in features) AssistChip({ sheet = "lists" }, { Text("Reminders and ideas") }, Modifier.testTag("lists"))
        }
        if (work.isNotEmpty()) WorkRow(work)
        LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("transcript"), state = state,
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (list.isEmpty()) item {
                Muted("Ask AIRA anything you would ask her at the PC: \"how much disk space do I have\", " +
                    "\"open the browser and search for qwen\", \"remind me at 6 to call mum\".", Modifier.padding(12.dp), 14)
            }
            items(list, key = { "${it.ts}-${it.who}-${it.text.hashCode()}" }) { Bubble(it) }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical = 4.dp), color = Ax.blue)
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(text, { text = it }, Modifier.weight(1f).testTag("sayText"),
                placeholder = { Text(if (recording) "Listening… tap stop when done" else "Message AIRA") }, maxLines = 4)
            Spacer(Modifier.size(8.dp))
            if (text.isBlank()) {
                FilledIconButton(onClick = ::toggleMic, Modifier.size(52.dp).testTag("mic"),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = if (recording) Ax.red else Ax.blue)) {
                    Icon(if (recording) Icons.Filled.Stop else Icons.Filled.Mic, "Talk")
                }
            } else {
                FilledIconButton(onClick = {
                    if (!Session.say(text.trim())) toast(ctx, "Not connected to the PC") else text = ""
                }, Modifier.size(52.dp).testTag("send"), colors = IconButtonDefaults.filledIconButtonColors(containerColor = Ax.blue)) {
                    Icon(Icons.AutoMirrored.Filled.Send, "Send")
                }
            }
        }
    }
    when (sheet) {
        "skills" -> SkillsSheet({ text = it; sheet = "" }) { sheet = "" }
        "lists" -> ListsSheet { sheet = "" }
    }
}

/** What AIRA does in the background on the PC, with a way to end it. */
@Composable
fun WorkRow(work: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).background(Ax.panel, RoundedCornerShape(12.dp)).padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(work, Modifier.weight(1f).testTag("work"), fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        TextButton({ Session.stopWork() }, Modifier.testTag("workStop")) { Text("Stop", color = Ax.red) }
    }
}

/** Fetch a document from the PC into the phone's Downloads. The PC's broker asks first, as for every file. */
fun fetchFile(ctx: Context, path: String) =
    act(ctx, "connect", "send_files", JSONObject().put("paths", JSONArray(listOf(path))), quiet = true) { r ->
        r.optJSONObject("data")?.optJSONArray("offers").orEmptyList().forEach { o ->
            Transfers.download(ctx, o.getString("tid"), o.getString("name"), o.getLong("size"), o.optString("mime"))
        }
    }

private fun openPage(ctx: Context, url: String) = try {
    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE))
} catch (e: ActivityNotFoundException) {
    toast(ctx, "No browser on this phone")
}

@Composable
private fun Bubble(m: Msg) {
    val ctx = LocalContext.current
    val mine = m.who == "you"
    Box(Modifier.fillMaxWidth(), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
        Column(
            Modifier.widthIn(max = 320.dp).background(
                when (m.who) { "you" -> Ax.line; "error" -> Ax.red.copy(alpha = 0.15f); else -> Ax.panel }, RoundedCornerShape(14.dp),
            ).padding(12.dp),
        ) {
            Text(m.text, fontSize = 15.sp, modifier = if (m.who == "aira") Modifier.testTag("airaReply") else Modifier)
            m.files.forEach { f ->
                Row(Modifier.fillMaxWidth().clickable { fetchFile(ctx, f.path) }.padding(vertical = 8.dp).testTag("saveFile"),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Description, null, Modifier.size(18.dp), tint = Ax.blue)
                    Text("Save ${f.name} to this phone", Modifier.padding(start = 8.dp), color = Ax.blue, fontSize = 14.sp)
                }
            }
            m.sources.forEach { s ->
                Text("[${s.n}] ${s.title.ifEmpty { s.url }}", Modifier.fillMaxWidth().clickable { openPage(ctx, s.url) }
                    .padding(vertical = 6.dp).testTag("source"), color = Ax.blue, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (m.tags.isNotEmpty() || (mine && m.via.isNotEmpty())) {
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (mine && m.via.isNotEmpty()) Muted("via ${m.via}", size = 11)
                    m.tags.forEach { t ->
                        Text(t, fontSize = 11.sp, color = when (t) { "verified", "cited" -> Ax.green; "not sure", "unverified", "not done" -> Ax.amber; else -> Ax.muted },
                            modifier = Modifier.background(Ax.bg, CircleShape).padding(horizontal = 8.dp, vertical = 2.dp))
                    }
                }
            }
        }
    }
}
