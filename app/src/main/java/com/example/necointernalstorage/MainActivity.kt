package com.example.necointernalstorage

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.necointernalstorage.ui.theme.NecoInternalStorageTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.joda.time.LocalDateTime
import org.joda.time.Period
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class MainActivity : ComponentActivity() {

    companion object {
        private const val PREFS_NAME = "app_prefs"
        const val KEY_FIRST_RUN = "first_run"  // Сделано public
    }

    private lateinit var sharedPreferences: SharedPreferences

    // Регистрируем ActivityResult для выбора файла
    private val importFileLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                    Toast.makeText(this, "Файл выбран: ${uri.lastPathSegment}", Toast.LENGTH_LONG).show()
                } catch (e: Exception) {
                    e.printStackTrace()
                    Toast.makeText(this, "Ошибка доступа к файлу", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sharedPreferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        setContent {
            NecoInternalStorageTheme {
                HomeScreen(
                    context = LocalContext.current,
                    sharedPreferences = sharedPreferences,
                    onImportFile = { intent ->
                        importFileLauncher.launch(intent)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    context: Context,
    sharedPreferences: SharedPreferences,
    onImportFile: (Intent) -> Unit
) {
    val showMenu = remember { mutableStateOf(false) }
    val tempList = remember { mutableStateListOf<String>() }
    val recList = remember { mutableStateListOf<String>() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val showCustomDialog = remember { mutableStateOf(false) }
    val editStr = remember { mutableStateOf("") }
    val timeLeft = remember { mutableStateOf("") }
    val tSize = remember { mutableStateOf(0) }
    var fileName by remember { mutableStateOf("jc_period.txt") }
    var lastDateTime by remember { mutableStateOf("") }
    var nowDateTime by remember { mutableStateOf("") }
    // Используем полное имя константы
    var isFirstRun by remember { mutableStateOf(sharedPreferences.getBoolean(MainActivity.KEY_FIRST_RUN, true)) }
    var isImporting by remember { mutableStateOf(false) }

    // Функция для автоматического импорта при первом запуске
    suspend fun autoImportFromDownloads() {
        if (!isImporting) {
            isImporting = true

            try {
                // Проверяем и импортируем jc_period.txt
                val periodFile = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "jc_period.txt")
                if (periodFile.exists()) {
                    val periodData = readFileFromPath(periodFile.absolutePath)
                    if (periodData.isNotEmpty()) {
                        updateFile(context, periodData, "jc_period.txt")
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Автоматически импортирован jc_period.txt", Toast.LENGTH_SHORT).show()
                        }
                    }
                }

                // Проверяем и импортируем jc_seans.txt
                val seansFile = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "jc_seans.txt")
                if (seansFile.exists()) {
                    val seansData = readFileFromPath(seansFile.absolutePath)
                    if (seansData.isNotEmpty()) {
                        updateFile(context, seansData, "jc_seans.txt")
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Автоматически импортирован jc_seans.txt", Toast.LENGTH_SHORT).show()
                        }
                    }
                }

                // Сохраняем, что первый запуск выполнен
                withContext(Dispatchers.Main) {
                    sharedPreferences.edit().putBoolean(MainActivity.KEY_FIRST_RUN, false).apply()
                    isFirstRun = false
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isImporting = false
            }
        }
    }

    LaunchedEffect(key1 = 1) {
        nowDateTime = LocalDateTime.now().toString()

        // Запрашиваем разрешения при первом запуске
        if (isFirstRun) {
            reqStorage(context)
            // Даем время на запрос разрешений
            delay(500)
        }

        scope.launch {
            // Если первый запуск, пробуем автоматически импортировать из Downloads
            if (isFirstRun) {
                autoImportFromDownloads()
                // Даем время на импорт
                delay(1000)
            }

            // Загружаем данные для текущего файла
            tempList.addAll(readFile(context, fileName))
            recList.addAll(convertLines(tempList))
            tSize.value = tempList.size
            if (tempList.isNotEmpty()) {
                lastDateTime = tempList.last().toString()
                if (lastDateTime.length == 23) {
                    timeLeft.value = tryPeriod(lastDateTime, nowDateTime)
                }
            }
            listState.scrollToItem(20000)
        }
    }

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .height(60.dp)
                    .fillMaxWidth()
            ) {
                Image(
                    modifier = Modifier.fillMaxSize(),
                    painter = painterResource(id = R.drawable.ic_top_app_bar_bg),
                    contentDescription = "background_image",
                    contentScale = ContentScale.FillBounds
                )
                TopAppBar(
                    colors = TopAppBarDefaults.smallTopAppBarColors(
                        containerColor = Color.Transparent
                    ),
                    title = { Text(text = "Period", color = Color.White) },
                    navigationIcon = {
                        IconButton(onClick = {
                            Toast.makeText(context, "Меню", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                tint = Color.White,
                                contentDescription = ""
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            tempList.add(LocalDateTime.now().toString())
                            scope.launch {
                                save(context, fileName)
                                recList.clear()
                                recList.addAll(convertLines(tempList))
                                listState.scrollToItem(20000)
                                tSize.value = tempList.size
                                if (tempList.isNotEmpty()) {
                                    lastDateTime = tempList.last().toString()
                                    timeLeft.value = tryPeriod(lastDateTime, LocalDateTime.now().toString())
                                }
                            }
                            Toast.makeText(
                                context,
                                "New DateTime added & saved",
                                Toast.LENGTH_SHORT
                            ).show()
                        }) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                tint = Color.White,
                                contentDescription = "AddButton"
                            )
                        }
                        IconButton(onClick = {
                            showMenu.value = !showMenu.value
                        }) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                tint = Color.White,
                                contentDescription = ""
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu.value,
                            onDismissRequest = { showMenu.value = false },
                            modifier = Modifier.background(Color.White)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Delete last record") },
                                onClick = {
                                    if (tempList.isNotEmpty()) {
                                        tempList.removeLast()
                                        scope.launch {
                                            updateFile(context, tempList, fileName)
                                            recList.clear()
                                            recList.addAll(convertLines(tempList))
                                            tSize.value = tempList.size
                                            if (tempList.isNotEmpty()) {
                                                lastDateTime = tempList.last().toString()
                                                timeLeft.value = tryPeriod(lastDateTime, LocalDateTime.now().toString())
                                            }
                                            listState.scrollToItem(20000)
                                        }
                                        Toast.makeText(
                                            context,
                                            "Last record deleted",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    showMenu.value = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Edit last record") },
                                onClick = {
                                    if (tempList.isNotEmpty()) {
                                        showCustomDialog.value = true
                                    }
                                    showMenu.value = false
                                }
                            )

                            Divider(modifier = Modifier.padding(horizontal = 16.dp))

                            DropdownMenuItem(
                                text = { Text("Save to Download") },
                                onClick = {
                                    reqStorage(context)
                                    scope.launch {
                                        backUp(context, tempList, fileName)
                                    }
                                    showMenu.value = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Recovery from Download") },
                                onClick = {
                                    reqStorage(context)
                                    scope.launch {
                                        val folder = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                                        val file = File(folder, fileName)
                                        if (file.exists()) {
                                            val data = getData(file)
                                            if (data.isNotEmpty()) {
                                                tempList.clear()
                                                tempList.addAll(data)
                                                updateFile(context, tempList, fileName)
                                                recList.clear()
                                                recList.addAll(convertLines(tempList))
                                                tSize.value = tempList.size
                                                if (tempList.isNotEmpty()) {
                                                    lastDateTime = tempList.last().toString()
                                                    timeLeft.value = tryPeriod(lastDateTime, LocalDateTime.now().toString())
                                                }
                                                listState.scrollToItem(20000)
                                                Toast.makeText(context, "Data restored successful", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, "No Data Found", Toast.LENGTH_SHORT).show()
                                            }
                                        } else {
                                            Toast.makeText(context, "File not found in Downloads", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    showMenu.value = false
                                }
                            )

                            Divider(modifier = Modifier.padding(horizontal = 16.dp))

                            DropdownMenuItem(
                                text = { Text("Import from =period_proc=") },
                                onClick = {
                                    showMenu.value = false
                                    val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                                        addCategory(Intent.CATEGORY_OPENABLE)
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TITLE, "Выберите файл period_proc.txt")
                                    }
                                    onImportFile(intent)
                                }
                            )

                            DropdownMenuItem(
                                text = { Text("Import from =period_seans=") },
                                onClick = {
                                    showMenu.value = false
                                    val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                                        addCategory(Intent.CATEGORY_OPENABLE)
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TITLE, "Выберите файл period_seans.txt")
                                    }
                                    onImportFile(intent)
                                }
                            )
                        }
                    }
                )
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .height(60.dp)
                    .fillMaxWidth(),
            ) {
                BottomAppBar(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = Color.Blue,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        IconButton(onClick = {
                            tempList.clear()
                            recList.clear()
                            fileName = "jc_period.txt"
                            scope.launch {
                                tempList.addAll(readFile(context, fileName))
                                recList.addAll(convertLines(tempList))
                                tSize.value = tempList.size
                                if (tempList.isNotEmpty()) {
                                    lastDateTime = tempList.last().toString()
                                    timeLeft.value = tryPeriod(lastDateTime, LocalDateTime.now().toString())
                                }
                                listState.scrollToItem(20000)
                            }
                            Toast.makeText(context, "Period", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(
                                painter = painterResource(id = R.drawable.watch),
                                tint = Color.White,
                                contentDescription = ""
                            )
                        }

                        IconButton(onClick = {
                            tempList.clear()
                            recList.clear()
                            fileName = "jc_seans.txt"
                            scope.launch {
                                tempList.addAll(readFile(context, fileName))
                                recList.addAll(convertLines(tempList))
                                tSize.value = tempList.size
                                if (tempList.isNotEmpty()) {
                                    lastDateTime = tempList.last().toString()
                                    timeLeft.value = tryPeriod(lastDateTime, LocalDateTime.now().toString())
                                }
                                listState.scrollToItem(20000)
                            }
                            Toast.makeText(context, "Seans", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(
                                painter = painterResource(id = R.drawable.wifi),
                                tint = Color.White,
                                contentDescription = ""
                            )
                        }

                        IconButton(onClick = {
                            scope.launch {
                                backUp(context, tempList, fileName)
                            }
                        }) {
                            Icon(
                                painter = painterResource(id = R.drawable.save),
                                tint = Color.White,
                                contentDescription = ""
                            )
                        }

                        IconButton(onClick = {
                            (context as? Activity)?.finishAndRemoveTask()
                            android.os.Process.killProcess(android.os.Process.myPid())
                            kotlin.system.exitProcess(0)
                        }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                tint = Color.White,
                                contentDescription = ""
                            )
                        }
                    }
                }
            }
        },
        content = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(it),
            ) {
                Image(
                    modifier = Modifier.fillMaxSize(),
                    painter = painterResource(id = R.drawable.fon0),
                    contentDescription = "background_image",
                    contentScale = ContentScale.FillBounds,
                )

                if (showCustomDialog.value && tempList.isNotEmpty()) {
                    val str = tempList.last()
                    CustomAlertDialog(
                        str,
                        onDismiss = { showCustomDialog.value = false },
                        onConfirm = { name ->
                            editStr.value = name
                            showCustomDialog.value = false
                            val ind = tempList.size - 1
                            tempList[ind] = name
                            scope.launch {
                                updateFile(context, tempList, fileName)
                                recList.clear()
                                recList.addAll(convertLines(tempList))
                                tSize.value = tempList.size
                                if (tempList.isNotEmpty()) {
                                    lastDateTime = tempList.last().toString()
                                    timeLeft.value = tryPeriod(lastDateTime, LocalDateTime.now().toString())
                                }
                            }
                        })
                }

                Column {
                    Text(
                        text = "= Прошло ${timeLeft.value} =",
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .fillMaxWidth(),
                        color = Color.Yellow,
                        textAlign = TextAlign.Center,
                        fontSize = 20.sp
                    )
                    Text(
                        text = "(Записей в $fileName: ${tSize.value})",
                        modifier = Modifier
                            .padding(bottom = 2.dp)
                            .fillMaxWidth(),
                        color = Color.Yellow,
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp
                    )

                    Spacer(modifier = Modifier.fillMaxWidth().height(6.dp))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp),
                        state = listState,
                        verticalArrangement = Arrangement.Top,
                        horizontalAlignment = Alignment.Start
                    ) {
                        items(items = recList) { item ->
                            Text(
                                text = item,
                                fontSize = 18.sp,
                                modifier = Modifier.padding(vertical = 2.dp),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    )
}

// Вспомогательные функции

private suspend fun readFileFromPath(path: String): List<String> = withContext(Dispatchers.IO) {
    try {
        File(path).readLines().filter { it.isNotEmpty() && it.length == 23 }
    } catch (e: Exception) {
        e.printStackTrace()
        emptyList()
    }
}

private suspend fun readFile(context: Context, fn: String): List<String> = withContext(Dispatchers.IO) {
    try {
        context.openFileInput(fn).bufferedReader().useLines {
            it.toList()
        }
    } catch (e: IOException) {
        createNewFile(context, fn)
        e.printStackTrace()
        listOf()
    }
}

private suspend fun save(context: Context, fn: String) {
    val text = "${LocalDateTime.now()}\n"
    withContext(Dispatchers.IO) {
        context.openFileOutput(fn, Context.MODE_APPEND).use {
            it.write(text.toByteArray())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomAlertDialog(str: String, onDismiss: () -> Unit, onConfirm: (name: String) -> Unit) {
    val name = remember { mutableStateOf(TextFieldValue(str)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Edit last record",
                modifier = Modifier
                    .padding(2.dp)
                    .height(48.dp),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                TextField(
                    value = name.value,
                    onValueChange = { name.value = it },
                    modifier = Modifier.padding(2.dp),
                    textStyle = TextStyle(fontSize = 18.sp),
                    label = { Text(text = "New DateTime ") },
                    placeholder = { Text(text = str) }
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val input = name.value.text
                if (input.isNotEmpty()) onConfirm.invoke(input)
            }) {
                Text(text = "Save")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text(text = "Cancel")
            }
        }
    )
}

private suspend fun updateFile(context: Context, list: List<String>, fn: String) {
    withContext(Dispatchers.IO) {
        context.openFileOutput(fn, Context.MODE_PRIVATE).use {
            for (str in list) {
                val s = "$str\n"
                it.write(s.toByteArray())
            }
        }
    }
}

private suspend fun createNewFile(context: Context, fn: String) {
    val str = LocalDateTime.now().toString()
    withContext(Dispatchers.IO) {
        context.openFileOutput(fn, Context.MODE_PRIVATE).use {
            val s = "$str\n"
            it.write(s.toByteArray())
        }
    }
}

private fun convertLines(list: List<String>): List<String> {
    if (list.isEmpty()) return emptyList()

    val dateTimeString = LocalDateTime.now().toString()
    var rec1: String
    var rec2 = dateTimeString
    val records = mutableListOf<String>()
    for (str in list) {
        rec1 = rec2
        rec2 = if (str.length == 23) str else dateTimeString
        val peri = tryPeriod(rec1, rec2)
        val ts = parseDateTime(rec2)
        records.add("$ts = $peri")
    }
    return records
}

private fun tryPeriod(r1: String, r2: String): String {
    return try {
        val rec1: LocalDateTime = LocalDateTime.parse(r1)
        val rec2: LocalDateTime = LocalDateTime.parse(r2)
        parsePeriod(Period(rec1, rec2))
    } catch (e: Exception) {
        "0ч 0м"
    }
}

private fun parseDateTime(dta: String): String {
    return try {
        val chArr = dta.split("T")
        val chArrRus = chArr[0].split("-")
        val chArr1 = chArr[1].split(":")
        " ${chArrRus[2]}.${chArrRus[1]}.${chArrRus[0].substring(2, 4)}  ${chArr1[0]}:${chArr1[1]}"
    } catch (e: Exception) {
        " ${dta}"
    }
}

private fun parsePeriod(period: Period): String {
    val weeks = period.weeks
    val days = period.days
    val hours = period.hours
    val minutes = period.minutes
    var daysZ = (weeks * 7 + days).toString() + "д "
    if (weeks * 7 + days == 0) daysZ = ""
    return (daysZ + hours + "ч " + minutes + "м")
}

private fun backUp(context: Context, list: List<String>, fn: String) {
    try {
        val folder: File = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!folder.exists()) {
            folder.mkdirs()
        }
        val file = File(folder, fn)
        var os = ""
        for (str in list) {
            os += "$str\n"
        }
        writeTextData(file, os)
        Toast.makeText(context, "Data saved to Download: ${file.absolutePath}", Toast.LENGTH_LONG).show()
    } catch (e: Exception) {
        e.printStackTrace()
        Toast.makeText(context, "Error saving: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

private fun writeTextData(file: File, data: String) {
    var fileOutputStream: FileOutputStream? = null
    try {
        fileOutputStream = FileOutputStream(file)
        fileOutputStream.write(data.toByteArray())
    } catch (e: Exception) {
        e.printStackTrace()
    } finally {
        if (fileOutputStream != null) {
            try {
                fileOutputStream.close()
            } catch (e: IOException) {
                e.printStackTrace()
            }
        }
    }
}

private fun reqStorage(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        if (!Environment.isExternalStorageManager()) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                intent.addCategory("android.intent.category.DEFAULT")
                intent.data = Uri.parse("package:${context.packageName}")
                (context as Activity).startActivityForResult(intent, 100)
            } catch (e: Exception) {
                val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                (context as Activity).startActivityForResult(intent, 100)
            }
        }
    } else {
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                context as Activity,
                arrayOf(
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                ),
                29
            )
        }
    }
}

private fun getData(myFile: File): List<String> {
    return try {
        if (myFile.exists()) {
            myFile.readLines().filter { it.isNotEmpty() && it.length == 23 }
        } else {
            emptyList()
        }
    } catch (e: Exception) {
        e.printStackTrace()
        emptyList()
    }
}