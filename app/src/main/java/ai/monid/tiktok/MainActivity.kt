package ai.monid.tiktok

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.json.JSONObject

private val Ink = Color(0xFF101014)
private val Muted = Color(0xFF92929B)
private val Accent = Color(0xFFFF3158)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { TikTokApp() }
    }
}

@Composable
private fun TikTokApp() {
    var tab by remember { mutableStateOf(0) }
    var token by remember { mutableStateOf("") }
    var tools by remember { mutableStateOf<List<McpTool>>(emptyList()) }
    var selectedTool by remember { mutableStateOf<McpTool?>(null) }
    var arguments by remember { mutableStateOf("{}") }
    var result by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Connect Monid to discover live data tools.") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val client = remember { MonidMcpClient() }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Accent,
            background = Color(0xFFF8F8FA),
            surface = Color.White,
            onSurface = Ink
        )
    ) {
        Scaffold(
            containerColor = Color(0xFFF8F8FA),
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    NavigationBarItem(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        icon = { Icon(Icons.Default.PlayCircle, null) },
                        label = { Text("For You") }
                    )
                    NavigationBarItem(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        icon = { Icon(Icons.Default.Explore, null) },
                        label = { Text("Discover") }
                    )
                    NavigationBarItem(
                        selected = tab == 2,
                        onClick = { tab = 2 },
                        icon = { Icon(Icons.Default.Person, null) },
                        label = { Text("Profile") }
                    )
                }
            }
        ) { padding ->
            when (tab) {
                0 -> FeedScreen(Modifier.padding(padding))
                1 -> DiscoverScreen(
                    modifier = Modifier.padding(padding),
                    token = token,
                    onTokenChange = { token = it },
                    tools = tools,
                    selectedTool = selectedTool,
                    onSelectTool = { selectedTool = it },
                    arguments = arguments,
                    onArgumentsChange = { arguments = it },
                    result = result,
                    status = status,
                    busy = busy,
                    onConnect = {
                        scope.launch {
                            busy = true
                            status = "Connecting to Monid MCP…"
                            try {
                                tools = client.listTools(token.trim())
                                status = "Connected. ${tools.size} tools available."
                            } catch (e: Exception) {
                                status = e.message ?: "Connection failed."
                            } finally { busy = false }
                        }
                    },
                    onRun = {
                        val tool = selectedTool
                        if (tool != null) scope.launch {
                            busy = true
                            try {
                                val response = client.callTool(
                                    token.trim(),
                                    tool.name,
                                    JSONObject(arguments)
                                )
                                result = response.toString(2)
                                status = "Tool call completed."
                            } catch (e: Exception) {
                                result = e.message ?: "Tool call failed."
                                status = "Tool call failed."
                            } finally { busy = false }
                        }
                    }
                )
                else -> ProfileScreen(Modifier.padding(padding))
            }
        }
    }
}

@Composable
private fun FeedScreen(modifier: Modifier = Modifier) {
    val clips = listOf(
        Clip("Creative ideas, one scroll away.", "TikTok Studio", "Design & inspiration", "✦"),
        Clip("Explore the signals behind every trend.", "Monid Explorer", "Research & discovery", "◎"),
        Clip("Your next rabbit hole starts here.", "For You", "Curated feed", "↗")
    )
    var liked by remember { mutableStateOf(setOf<Int>()) }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 20.dp)
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Following", color = Muted, fontSize = 14.sp)
                Spacer(Modifier.width(18.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("For You", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(5.dp))
                    Box(Modifier.width(28.dp).height(3.dp).background(Accent, RoundedCornerShape(3.dp)))
                }
                Spacer(Modifier.weight(1f))
                Icon(Icons.Default.Search, contentDescription = "Search", tint = Ink)
            }
        }
        items(clips.withIndex().toList()) { indexed ->
            val (index, clip) = indexed
            ClipCard(clip, liked.contains(index), { liked = if (liked.contains(index)) liked - index else liked + index })
        }
    }
}

private data class Clip(
    val title: String,
    val creator: String,
    val tag: String,
    val symbol: String
)

@Composable
private fun ClipCard(clip: Clip, liked: Boolean, onLike: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
        Box(
            Modifier.fillMaxWidth().height(410.dp)
                .background(
                    Brush.linearGradient(listOf(Color(0xFF24223D), Color(0xFF6D385D), Color(0xFFEF6C73))),
                    RoundedCornerShape(24.dp)
                )
        ) {
            Text(
                clip.symbol,
                Modifier.align(Alignment.Center),
                color = Color.White.copy(alpha = .24f),
                fontSize = 110.sp,
                fontWeight = FontWeight.Black
            )
            Column(Modifier.align(Alignment.BottomStart).padding(22.dp)) {
                Text(clip.tag.uppercase(), color = Color.White.copy(alpha = .75f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(clip.title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("@${clip.creator}", color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
            }
            Column(
                Modifier.align(Alignment.BottomEnd).padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                IconButton(onClick = onLike) {
                    Icon(Icons.Default.Favorite, null, tint = if (liked) Accent else Color.White, modifier = Modifier.size(30.dp))
                }
                Text(if (liked) "Liked" else "Like", color = Color.White, fontSize = 11.sp)
                Spacer(Modifier.height(14.dp))
                Icon(Icons.Default.ChatBubble, null, tint = Color.White, modifier = Modifier.size(27.dp))
                Text("Discuss", color = Color.White, fontSize = 11.sp)
                Spacer(Modifier.height(14.dp))
                Icon(Icons.Default.Share, null, tint = Color.White, modifier = Modifier.size(27.dp))
                Text("Share", color = Color.White, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun DiscoverScreen(
    modifier: Modifier,
    token: String,
    onTokenChange: (String) -> Unit,
    tools: List<McpTool>,
    selectedTool: McpTool?,
    onSelectTool: (McpTool) -> Unit,
    arguments: String,
    onArgumentsChange: (String) -> Unit,
    result: String,
    status: String,
    busy: Boolean,
    onConnect: () -> Unit,
    onRun: () -> Unit
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Discover", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text("Connect Monid to search and run available data tools.", color = Muted)
        }
        item {
            OutlinedTextField(
                value = token,
                onValueChange = onTokenChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Monid OAuth access token") },
                placeholder = { Text("Paste token for this session") },
                singleLine = true
            )
            Text(
                "Authorize Monid with OAuth first. The token stays in memory and is not written to disk.",
                color = Muted,
                fontSize = 12.sp
            )
            Button(onClick = onConnect, enabled = !busy && token.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text("Connect & discover tools")
            }
            Text(status, color = Muted, fontSize = 13.sp)
        }
        if (tools.isNotEmpty()) {
            item { Text("Available tools", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
            items(tools) { tool ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onSelectTool(tool) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (selectedTool?.name == tool.name) Color(0xFFFFE8ED) else Color.White
                    )
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(tool.name, fontWeight = FontWeight.Bold)
                        if (tool.description.isNotBlank()) Text(tool.description, color = Muted, fontSize = 12.sp)
                    }
                }
            }
        }
        if (selectedTool != null) {
            item {
                Text("Run ${selectedTool.name}", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("Input schema: ${selectedTool.inputSchema}", color = Muted, fontSize = 11.sp)
                OutlinedTextField(
                    value = arguments,
                    onValueChange = onArgumentsChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Arguments (JSON)") },
                    minLines = 4
                )
                Button(onClick = onRun, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text("Run tool")
                }
            }
        }
        if (result.isNotBlank()) {
            item {
                Text("Response", fontWeight = FontWeight.Bold)
                Text(result, fontSize = 12.sp, color = Ink)
            }
        }
    }
}

@Composable
private fun ProfileScreen(modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.AccountCircle, null, modifier = Modifier.size(76.dp), tint = Muted)
        Spacer(Modifier.height(12.dp))
        Text("Your profile", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Profile and preferences will live here.", color = Muted)
    }
}
