package ir.nakhrang.app2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import ir.nakhrang.app2.data.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Navy = Color(0xFF142D4E)
private val Blue = Color(0xFF2878B8)
private val Pale = Color(0xFFF2F5F9)

class MainActivity : ComponentActivity() {
    private val dao by lazy { AppDatabase.get(this).stencilDao() }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Navy, secondary = Blue, background = Pale)) {
                val designs by dao.observeDesigns().collectAsStateWithLifecycle(initialValue = emptyList())
                var showAdd by remember { mutableStateOf(false) }
                var selected by remember { mutableStateOf<DesignEntity?>(null) }
                CompositionLocalProvider(LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
                    Scaffold(
                        containerColor = Pale,
                        floatingActionButton = { FloatingActionButton(onClick = { showAdd = true }, containerColor = Navy, contentColor = Color.White) { Text("+", fontSize = 28.sp) } }
                    ) { padding ->
                        Column(Modifier.fillMaxSize().padding(padding).padding(18.dp)) {
                            Text("نخ‌رنگ ۲", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Navy)
                            Text("مدیریت طرح‌ها و شابلون‌ها", color = Color.Gray, fontSize = 14.sp)
                            Spacer(Modifier.height(18.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatCard("تعداد طرح‌ها", designs.size.toString(), Modifier.weight(1f))
                                StatCard("مجموع شابلون‌ها", designs.sumOf { it.stencilCount }.toString(), Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(18.dp))
                            Text("فهرست طرح‌ها", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Navy)
                            Spacer(Modifier.height(8.dp))
                            if (designs.isEmpty()) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("هنوز طرحی ثبت نشده است.\nبرای شروع، دکمه + را بزنید.", color = Color.Gray, lineHeight = 26.sp)
                                }
                            } else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(designs, key = { it.id }) { design ->
                                    Card(Modifier.fillMaxWidth().clickable { selected = design }, colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                                        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(design.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Navy)
                                                Text("کد مشترک: ${design.sharedCode}  •  ورود: ${design.entryDate}", color = Color.Gray, fontSize = 12.sp)
                                            }
                                            Surface(color = Blue.copy(alpha = .1f), shape = RoundedCornerShape(10.dp)) {
                                                Text("${design.stencilCount} شابلون", Modifier.padding(horizontal = 12.dp, vertical = 8.dp), color = Blue, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (showAdd) AddDesignDialog(onDismiss = { showAdd = false }) { name, code, date, count ->
                        lifecycleScope.launch {
                            val id = dao.insertDesign(DesignEntity(name = name, sharedCode = code, entryDate = date, stencilCount = count))
                            dao.insertStencils((1..count).map { StencilEntity(designId = id, stencilNumber = it, buildNumber = "", color = "") })
                        }
                        showAdd = false
                    }
                    selected?.let { design ->
                        DesignDetailsDialog(design, dao, onDismiss = { selected = null })
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text(title, color = Color.Gray, fontSize = 12.sp)
            Text(value, color = Navy, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AddDesignDialog(onDismiss: () -> Unit, onSave: (String, String, String, Int) -> Unit) {
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var count by remember { mutableStateOf("1") }
    val date = remember { SimpleDateFormat("yyyy/MM/dd", Locale("fa", "IR")).format(Date()) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("ثبت طرح جدید") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("نام طرح") }, singleLine = true)
            OutlinedTextField(code, { code = it }, label = { Text("کد مشترک طرح") }, singleLine = true)
            Text("تاریخ ورود: $date", color = Color.Gray)
            OutlinedTextField(count, { count = it.filter(Char::isDigit).take(1) }, label = { Text("تعداد شابلون (۱ تا ۸)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
        }
    }, confirmButton = { TextButton(onClick = { val n = count.toIntOrNull() ?: 0; if (name.isNotBlank() && code.isNotBlank() && n in 1..8) onSave(name.trim(), code.trim(), date, n) }) { Text("ثبت") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } })
}

@Composable
private fun DesignDetailsDialog(design: DesignEntity, dao: StencilDao, onDismiss: () -> Unit) {
    val stencils by dao.observeStencils(design.id).collectAsStateWithLifecycle(initialValue = emptyList())
    var editing by remember { mutableStateOf<StencilEntity?>(null) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(design.name) }, text = {
        Column(Modifier.heightIn(max = 440.dp)) {
            Text("کد مشترک: ${design.sharedCode}  |  تعداد: ${design.stencilCount}", color = Color.Gray)
            Spacer(Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(stencils, key = { it.id }) { stencil ->
                    Card(colors = CardDefaults.cardColors(containerColor = Pale)) {
                        Column(Modifier.fillMaxWidth().clickable { editing = stencil }.padding(12.dp)) {
                            Text("شابلون شماره ${stencil.stencilNumber}  •  ${stencil.health}", fontWeight = FontWeight.Bold, color = Navy)
                            Text(if (stencil.healthNote.isBlank()) "برای ثبت وضعیت و توضیح لمس کنید" else stencil.healthNote, color = Color.Gray, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }, confirmButton = { TextButton(onClick = onDismiss) { Text("بستن") } })
    editing?.let { stencil ->
        HealthEditDialog(stencil, onDismiss = { editing = null }) { health, note ->
            (androidx.compose.ui.platform.LocalContext.current as? android.content.Context)
            kotlinx.coroutines.MainScope().launch { dao.updateHealth(stencil.id, health, note) }
            editing = null
        }
    }
}

@Composable
private fun HealthEditDialog(stencil: StencilEntity, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    val options = listOf("سالم", "کوبیده‌شده", "کوتاه‌شده از سمت شاگرد", "کوتاه‌شده از سمت اپراتور", "شکسته")
    var health by remember { mutableStateOf(stencil.health) }
    var note by remember { mutableStateOf(stencil.healthNote) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("وضعیت شابلون ${stencil.stencilNumber}") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            options.forEach { option ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = health == option, onClick = { health = option })
                    Text(option, fontSize = 13.sp)
                }
            }
            OutlinedTextField(note, { note = it }, label = { Text("توضیح کوتاه") }, minLines = 2)
            if (health == "شکسته") Text("شابلون شکسته از چرخه استفاده خارج می‌شود.", color = Color(0xFFB3261E), fontSize = 12.sp)
        }
    }, confirmButton = { TextButton(onClick = { onSave(health, note.trim()) }) { Text("ذخیره") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } })
}
