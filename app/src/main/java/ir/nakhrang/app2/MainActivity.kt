package ir.nakhrang.app2

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.nakhrang.app2.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val Navy = Color(0xFF243B4A)
private val Panel = Color(0xFFF1F5F6)
private val Muted = Color(0xFF526976)
private val Accent = Color(0xFF216D79)
private val Blue = Accent
private val Pale = Color(0xFFDCE8EC)

private data class StencilInput(val buildNumber: String, val color: String)

class MainActivity : ComponentActivity() {
    private val dao by lazy { AppDatabase.get(this).stencilDao() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Accent, onPrimary = Color.White, secondary = Blue, background = Pale, onBackground = Navy, surface = Panel, onSurface = Navy, onSurfaceVariant = Muted, outline = Muted)) {
                var gate by rememberSaveable { mutableStateOf(0) }
                if (gate == 0) {
                    LoginGate { gate = 1 }
                    return@MaterialTheme
                }
                if (gate == 1) {
                    LaunchedEffect(Unit) { kotlinx.coroutines.delay(6000); gate = 2 }
                    Box(Modifier.fillMaxSize().background(Pale), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("NAKH RANG", fontSize = 36.sp, fontWeight = FontWeight.Bold, color = Navy)
                            Text("علی امامی", fontSize = 26.sp, color = Navy)
                            Text("خوش آمدید", fontSize = 20.sp)
                        }
                    }
                    return@MaterialTheme
                }
                val designs by remember { dao.observeDesigns() }.collectAsStateWithLifecycle(initialValue = emptyList())
                var showAdd by remember { mutableStateOf(false) }
                var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
                var searchQuery by rememberSaveable { mutableStateOf("") }
                val photoRevisions = remember { mutableStateMapOf<Long, Int>() }
                val query = searchQuery.trim()
                val visibleDesigns = designs.withIndex().filter { (_, entry) ->
                    entry.design.name.contains(query, ignoreCase = true) ||
                        entry.design.sharedCode.contains(query, ignoreCase = true)
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Scaffold(
                        containerColor = Pale,
                        floatingActionButton = {
                            FloatingActionButton(
                                onClick = { showAdd = true },
                                containerColor = Accent,
                                contentColor = Color.White
                            ) { Text("+", fontSize = 28.sp) }
                        }
                    ) { padding ->
                        Column(Modifier.fillMaxSize().padding(padding).padding(18.dp)) {
                            Text("نخ‌رنگ ۲", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Navy)
                            Text("مدیریت طرح‌ها و شابلون‌ها", color = Muted, fontSize = 14.sp)
                            Spacer(Modifier.height(18.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatCard("تعداد طرح‌ها", designs.size.toString(), Modifier.weight(1f))
                                StatCard("شابلون‌های فعال", designs.sumOf { it.activeStencilCount }.toString(), Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(16.dp))
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text("جست‌وجوی نام یا کد طرح") },
                                placeholder = { Text("نام طرح یا کد مشترک را وارد کنید") }
                            )
                            Spacer(Modifier.height(14.dp))
                            Text("فهرست طرح‌ها", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Navy)
                            Spacer(Modifier.height(8.dp))
                            if (visibleDesigns.isEmpty()) {
                                Box(Modifier.fillMaxSize().background(Pale), contentAlignment = Alignment.Center) {
                                    Text(
                                        if (designs.isEmpty()) "هنوز طرحی ثبت نشده است.\nبرای شروع، دکمه + را بزنید."
                                        else "طرحی با این عبارت پیدا نشد.",
                                        color = Muted,
                                        lineHeight = 26.sp
                                    )
                                }
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(visibleDesigns, key = { it.value.design.id }) { (index, entry) ->
                                        val design = entry.design
                                        Card(
                                            Modifier.fillMaxWidth().clickable { selectedId = design.id },
                                            colors = CardDefaults.cardColors(containerColor = Panel),
                                            shape = RoundedCornerShape(16.dp)
                                        ) {
                                            Row(
                                                Modifier.fillMaxWidth().padding(16.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text((index + 1).toString(), color = Muted, modifier = Modifier.padding(end = 8.dp))
                                                DesignPhoto(design.id, Modifier.size(58.dp), photoRevisions[design.id] ?: 0, maxSide = 256)
                                                Spacer(Modifier.width(8.dp))
                                                Column(Modifier.weight(1f)) {
                                                    Text(design.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Navy)
                                                    Text(
                                                        "کد مشترک: ${design.sharedCode}  •  ورود: ${design.entryDate}",
                                                        color = Muted,
                                                        fontSize = 12.sp
                                                    )
                                                }
                                                Surface(color = Blue.copy(alpha = .1f), shape = RoundedCornerShape(10.dp)) {
                                                    Text(
                                                        "${entry.activeStencilCount} شابلون",
                                                        Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                        color = Blue,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showAdd) {
                        DesignFormDialog(
                            onDismiss = { showAdd = false },
                            onSave = { name, code, date, stencilInputs ->
                                dao.insertDesignWithStencils(
                                    DesignEntity(name = name, sharedCode = code, entryDate = date, stencilCount = stencilInputs.size),
                                    stencilInputs.mapIndexed { index, input ->
                                        StencilEntity(designId = 0, stencilNumber = index + 1, buildNumber = input.buildNumber, color = input.color)
                                    }
                                )
                                showAdd = false
                                Toast.makeText(this@MainActivity, "طرح با موفقیت ثبت شد", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                    designs.firstOrNull { it.design.id == selectedId }?.let { entry ->
                        val designId = entry.design.id
                        val photoRevision = photoRevisions[designId] ?: 0
                        DesignDetailsDialog(
                            entry = entry,
                            dao = dao,
                            photoRevision = photoRevision,
                            onPhotoChanged = { photoRevisions[designId] = (photoRevisions[designId] ?: 0) + 1 },
                            onDismiss = { selectedId = null }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text(title, color = Muted, fontSize = 12.sp)
            Text(value, color = Navy, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun DesignFormDialog(
    design: DesignEntity? = null,
    onDismiss: () -> Unit,
    onSave: suspend (String, String, String, List<StencilInput>) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(design?.name.orEmpty()) }
    var code by rememberSaveable { mutableStateOf(design?.sharedCode.orEmpty()) }
    var count by remember { mutableStateOf("1") }
    val stencilInputs = remember { mutableStateListOf<StencilInput>().apply {
        repeat(8) { add(StencilInput("", "")) }
    } }
    var date by rememberSaveable { mutableStateOf(design?.entryDate.orEmpty()) }
    var saving by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val stencilCount = normalizeDigits(count).toIntOrNull() ?: 0
    val normalizedDate = normalizeDigits(date.trim())
    val validDate = isValidShamsiDate(normalizedDate)
    val validStencils = stencilCount in 1..8 &&
        stencilInputs.take(stencilCount).all { it.buildNumber.isNotBlank() && it.color.isNotBlank() }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(if (design == null) "ثبت طرح جدید" else "ویرایش مشخصات طرح") },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(name, { name = it }, label = { Text("نام طرح") }, singleLine = true)
                OutlinedTextField(code, { code = it }, label = { Text("کد مشترک طرح") }, singleLine = true)
                OutlinedTextField(
                    value = date,
                    onValueChange = { value -> date = value.filter { it.isDigit() || it == '/' }.take(10) },
                    label = { Text("تاریخ ورود (شمسی)") },
                    placeholder = { Text("مثلاً ۱۴۰۵/۰۹/۱۷") },
                    isError = date.length == 10 && !validDate,
                    supportingText = {
                        Text(if (date.length == 10 && !validDate) "این تاریخ شمسی معتبر نیست." else "قالب تاریخ: سال/ماه/روز")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
                )
                if (design == null) {
                    OutlinedTextField(
                        count,
                        { count = it.filter(Char::isDigit).take(1) },
                        label = { Text("تعداد شابلون (۱ تا ۸)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
                if (design == null && stencilCount in 1..8) {
                    Text("مشخصات هر شابلون", fontWeight = FontWeight.Bold, color = Navy)
                    repeat(stencilCount) { index ->
                        Text("شابلون شماره ${index + 1}", color = Blue, fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = stencilInputs[index].buildNumber,
                            onValueChange = { stencilInputs[index] = stencilInputs[index].copy(buildNumber = it) },
                            label = { Text("شماره اختصاصی ساخت") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = stencilInputs[index].color,
                            onValueChange = { stencilInputs[index] = stencilInputs[index].copy(color = it) },
                            label = { Text("رنگ چاپی شابلون") },
                            singleLine = true
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val error = when {
                        name.isBlank() -> "نام طرح را وارد کنید."
                        !validDate -> "یک تاریخ شمسی معتبر وارد کنید؛ نمونه ۱۴۰۵/۰۹/۱۷."
                        design == null && stencilCount !in 1..8 -> "تعداد شابلون باید بین ۱ تا ۸ باشد."
                        design == null && !validStencils -> "شماره ساخت و رنگ تمام شابلون‌ها را وارد کنید."
                        else -> null
                    }
                    if (error != null) Toast.makeText(context, error, Toast.LENGTH_LONG).show()
                    else {
                        saving = true
                        scope.launch {
                            try {
                                onSave(name.trim(), code.trim(), normalizedDate, stencilInputs.take(stencilCount))
                            } catch (error: CancellationException) {
                                throw error
                            } catch (error: Exception) {
                                Toast.makeText(context, "ذخیرهٔ طرح انجام نشد.", Toast.LENGTH_LONG).show()
                            } finally {
                                saving = false
                            }
                        }
                    }
                },
                enabled = !saving
            ) { Text(if (design == null) "ثبت کار" else "ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !saving) { Text("انصراف") } }
    )
}

@Composable
private fun DesignDetailsDialog(
    entry: DesignWithActiveCount,
    dao: StencilDao,
    photoRevision: Int,
    onPhotoChanged: () -> Unit,
    onDismiss: () -> Unit
) {
    val design = entry.design
    val stencils by remember(dao, design.id) { dao.observeStencils(design.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var editing by remember { mutableStateOf<StencilEntity?>(null) }
    var editingDesign by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(design.name) },
        text = {
            Column(Modifier.heightIn(max = 460.dp)) {
                DesignPhotoEditor(design.id, photoRevision, onPhotoChanged)
                Text("کد مشترک: ${design.sharedCode}", color = Muted)
                Text("تاریخ ورود: ${design.entryDate}  •  شابلون فعال: ${entry.activeStencilCount}", color = Muted)
                Spacer(Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(stencils, key = { it.id }) { stencil ->
                        val broken = stencil.health == BROKEN_STENCIL
                        Card(colors = CardDefaults.cardColors(containerColor = Pale)) {
                            Column(
                                Modifier.fillMaxWidth().clickable(enabled = !broken) { editing = stencil }.padding(12.dp)
                            ) {
                                Text(
                                    "شابلون ${stencil.stencilNumber}  •  ${stencil.health}",
                                    fontWeight = FontWeight.Bold,
                                    color = if (broken) Color(0xFFB3261E) else Navy
                                )
                                Text("شماره ساخت: ${stencil.buildNumber}  •  رنگ: ${stencil.color}", color = Color.DarkGray, fontSize = 12.sp)
                                if (stencil.healthNote.isNotBlank() || !broken) {
                                    Text(
                                        stencil.healthNote.ifBlank { "برای ویرایش وضعیت و توضیح لمس کنید" },
                                        color = Muted,
                                        fontSize = 12.sp
                                    )
                                }
                                if (broken) {
                                    Text("خارج از چرخه استفاده", color = Color(0xFFB3261E), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("بستن") } },
        dismissButton = { TextButton(onClick = { editingDesign = true }) { Text("ویرایش طرح") } }
    )

    if (editingDesign) {
        DesignFormDialog(design = design, onDismiss = { editingDesign = false }) { name, code, date, _ ->
            dao.updateDesign(design.id, name, code, date)
            editingDesign = false
        }
    }

    editing?.let { stencil ->
        HealthEditDialog(stencil, onDismiss = { editing = null }) { health, note ->
            editing = null
            scope.launch {
                try {
                    dao.updateHealth(stencil.id, health, note)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    Toast.makeText(context, "ذخیرهٔ وضعیت انجام نشد.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}

@Composable
private fun HealthEditDialog(stencil: StencilEntity, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    val options = listOf("سالم", "کوبیده‌شده", "کوتاه‌شده از سمت شاگرد", "کوتاه‌شده از سمت اپراتور", BROKEN_STENCIL)
    var health by remember(stencil.id) { mutableStateOf(stencil.health) }
    var note by remember(stencil.id) { mutableStateOf(stencil.healthNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("وضعیت شابلون ${stencil.stencilNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEach { option ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = health == option, onClick = { health = option })
                        Text(option, fontSize = 13.sp)
                    }
                }
                OutlinedTextField(note, { note = it }, label = { Text("توضیح کوتاه") }, minLines = 2)
                if (health == BROKEN_STENCIL) {
                    Text("این شابلون برای همیشه از چرخه خارج می‌شود و وضعیت آن قابل تغییر نخواهد بود.", color = Color(0xFFB3261E), fontSize = 12.sp)
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(health, note.trim()) }) { Text("ذخیره") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}


@Composable
private fun LoginGate(onSuccess: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("login_gate", Context.MODE_PRIVATE) }
    val stored = remember { prefs.getString("hash", null) }
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    fun hash(value: String, salt: String): String {
        val spec = javax.crypto.spec.PBEKeySpec(value.toCharArray(), android.util.Base64.decode(salt, android.util.Base64.NO_WRAP), 120000, 256)
        return android.util.Base64.encodeToString(javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded, android.util.Base64.NO_WRAP)
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(Modifier.fillMaxSize().background(Pale).padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("نخ‌رنگ", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Navy)
                Text(if (stored == null) "رمز ورود خود را تعیین کنید" else "رمز ورود را وارد کنید")
                OutlinedTextField(pin, { pin = it; error = "" }, label = { Text("رمز ورود") }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation())
                if (stored == null) OutlinedTextField(confirm, { confirm = it }, label = { Text("تکرار رمز") }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation())
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                Button(onClick = {
                    if (stored == null) {
                        if (pin.length < 4) error = "رمز حداقل چهار نویسه باشد"
                        else if (pin != confirm) error = "رمزها یکسان نیستند"
                        else {
                            val bytes = ByteArray(16).also { java.security.SecureRandom().nextBytes(it) }
                            val salt = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                            if (prefs.edit().putString("salt", salt).putString("hash", hash(pin, salt)).commit()) onSuccess()
                            else error = "ذخیره رمز انجام نشد"
                        }
                    } else if (hash(pin, prefs.getString("salt", "") ?: "") == stored) onSuccess()
                    else error = "رمز اشتباه است"
                }) { Text(if (stored == null) "ثبت رمز و ورود" else "ورود") }
            }
        }
    }
}
