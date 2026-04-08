package com.example.necointernalstorage
//https://www.youtube.com/watch?v=JsOjMUSD42s&ab_channel=NecoRu
import android.Manifest
import android.app.Activity
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Environment
//import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import com.example.necointernalstorage.ui.theme.NecoInternalStorageTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.joda.time.LocalDateTime
import org.joda.time.Period
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NecoInternalStorageTheme {
                HomeScreen(context = LocalContext.current)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(context: Context) {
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
    var lastDateTime: String
    var nowDateTime = ""

    LaunchedEffect(key1 = 1) {
        nowDateTime = LocalDateTime.now().toString()
        scope.launch {
            tempList.addAll(readFile(context, fileName) as Collection<String>)
            recList.addAll(convertLines(tempList))
            tSize.value = tempList.size
            lastDateTime = tempList.last().toString()
            if (lastDateTime.length==23){
                timeLeft.value = tryPeriod(lastDateTime, nowDateTime)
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
                        IconButton(onClick = {      // кнопка Add
                            tempList.add(LocalDateTime.now().toString())
                            scope.launch {
                                save(context, fileName)
                                recList.clear()
                                recList.addAll(convertLines(tempList))
                                listState.scrollToItem(20000)
                                tSize.value = tempList.size
                                lastDateTime = tempList.last().toString()
                                timeLeft.value = tryPeriod(lastDateTime, nowDateTime)
                            }
                            Toast.makeText(
                                context,
                                "New DateTime added & saved",
                                Toast.LENGTH_SHORT
                            ).show()
                        }) {
                            Icon(
                                //painter = painterResource(id = R.drawable.ic_top_app_bar_bg),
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
                                    tempList.removeLast()
                                    scope.launch {
                                        updateFile(context, tempList, fileName)
                                        recList.clear()
                                        recList.addAll(convertLines(tempList))
                                        tSize.value = tempList.size
                                        lastDateTime = tempList.last().toString()
                                        timeLeft.value = tryPeriod(lastDateTime, nowDateTime)
                                    }
                                    Toast.makeText(
                                        context,
                                        "Last record deleted",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    showMenu.value = false
                                }
                            )
                            DropdownMenuItem(  // редактируем последнюю запись и сохраняем
                                text = { Text("Edit last record") },
                                onClick = {
                                    showCustomDialog.value = true
                                    showMenu.value = false
                                }
                            )

                            Divider(modifier = Modifier.padding(horizontal = 16.dp))

                            DropdownMenuItem(  // сохраняем в Download
                                text = { Text("Save to Download") },
                                onClick = {
                                    reqStorage(context)
                                    scope.launch {
                                        backUp(context, tempList, fileName)
                                    }
                                    showMenu.value = false
                                }
                            )
                            DropdownMenuItem(  // восстанавливаем из Download
                                text = { Text("Recovery from Download") },
                                onClick = {
                                    reqStorage(context)
                                    val folder =
                                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                                    val file = File(folder, fileName)
                                    tempList.clear()
                                    tempList.addAll(getData(file) as Collection<String>)
                                    if (tempList.size != 0) {
                                        Toast.makeText(
                                            context,
                                            "Data restored successful",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        Toast.makeText(context, "No Data Found", Toast.LENGTH_SHORT)
                                            .show()
                                    }
                                    scope.launch {
                                        updateFile(context, tempList, fileName)
                                        recList.clear()
                                        recList.addAll(convertLines(tempList))
                                        tSize.value = tempList.size
                                        lastDateTime = tempList.last().toString()
                                        timeLeft.value = tryPeriod(lastDateTime, nowDateTime)
                                        listState.scrollToItem(20000)
                                    }
                                    showMenu.value = false
                                }
                            )

                            Divider(modifier = Modifier.padding(horizontal = 16.dp))

                            DropdownMenuItem(  // восстанавливаем из Download
                                text = { Text("Import from =period_proc=") },
                                onClick = {
                                    reqStorage(context)
                                    val folder =
                                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                                    val file = File(folder, "period_proc.txt")
                                    tempList.clear()
                                    tempList.addAll(getData(file) as Collection<String>)
                                    if (tempList.size != 0) {
                                        Toast.makeText(
                                            context,
                                            "Data restored successful",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        Toast.makeText(context, "No Data Found", Toast.LENGTH_SHORT)
                                            .show()
                                    }
                                    if (tempList.size > 0) {
                                        scope.launch {
                                            updateFile(context, tempList, fileName)
                                            recList.clear()
                                            recList.addAll(convertLines(tempList))
                                        }
                                    }
                                    showMenu.value = false

                                }
                            )
                            DropdownMenuItem(  // восстанавливаем из Download
                                text = { Text("Import from =period_seans=") },
                                onClick = {
                                    reqStorage(context)
                                    fileName = "jc_seans.txt"
                                    val folder =
                                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                                    val file = File(folder, "period_seans.txt")
                                    tempList.clear()
                                    tempList.addAll(getData(file) as Collection<String>)
                                    if (tempList.size != 0) {
                                        Toast.makeText(
                                            context,
                                            "Data restored successful",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        Toast.makeText(context, "No Data Found", Toast.LENGTH_SHORT)
                                            .show()
                                    }
                                    if (tempList.size > 0) {
                                        scope.launch {
                                            updateFile(context, tempList, fileName)
                                            recList.clear()
                                            recList.addAll(convertLines(tempList))
                                        }
                                    }
                                    showMenu.value = false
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
                )
                {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        IconButton(onClick = {
                            tempList.clear()
                            recList.clear()
                            fileName = "jc_period.txt"
                            scope.launch {
                                tempList.addAll(readFile(context, fileName) as Collection<String>)
                                recList.addAll(convertLines(tempList))
                                tSize.value = tempList.size
                                lastDateTime = tempList.last().toString()
                                timeLeft.value = tryPeriod(lastDateTime, nowDateTime)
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
                                tempList.addAll(readFile(context, fileName) as Collection<String>)
                                recList.addAll(convertLines(tempList))
                                tSize.value = tempList.size
                                lastDateTime = tempList.last().toString()
                                timeLeft.value = tryPeriod(lastDateTime, nowDateTime)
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
                            //   Toast.makeText(context, "Saved to Download", Toast.LENGTH_SHORT).show()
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

                if (showCustomDialog.value) {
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
                            }
                            recList.clear()
                            recList.addAll(convertLines(tempList))
                            tSize.value = tempList.size
                            lastDateTime = tempList.last().toString()
                            timeLeft.value = tryPeriod(lastDateTime, nowDateTime)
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

private suspend fun save(context: Context, fn: String) {
    val text = "${LocalDateTime.now()}\n"
    withContext(Dispatchers.IO) {
        context.openFileOutput(fn, Context.MODE_APPEND).use {
            it.write(text.toByteArray())
        }
    }
}

private suspend fun readFile(context: Context, fn: String) = withContext(Dispatchers.IO) {
    try {
        context.openFileInput(fn).bufferedReader().useLines {
            it.toList()
        }
    } catch (e: IOException) {
        createNewFile(context, fn)
        e.printStackTrace()
        ""
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomAlertDialog(str: String, onDismiss: () -> Unit, onConfirm: (name: String) -> Unit) {
    val name = remember { mutableStateOf(TextFieldValue(str)) }
    AlertDialog(onDismissRequest = onDismiss, title = {
        Text(
            text = "Edit last record",
            modifier = Modifier
                .padding(2.dp)
                .height(48.dp),
            fontWeight = FontWeight.Bold
        )
    }, text = {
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
    }, confirmButton = {
        Button(onClick = {
            val input = name.value.text
            if (input.isNotEmpty()) onConfirm.invoke(input)
        }) {
            Text(text = "Save")
        }
    }, dismissButton = {
        Button(onClick = onDismiss) {
            Text(text = "Cancel")
        }
    })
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
    val rec1: LocalDateTime = LocalDateTime.parse(r1)
    val rec2: LocalDateTime = LocalDateTime.parse(r2)
    // Log.d("MyLog1", "r1 = $r1  r2 = $r2  per = $per")
    return parsePeriod(Period(rec1, rec2))
}

private fun parseDateTime(dta: String): String {  // формируем конечную строку
    val chArr = dta.split("T")
    val chArrRus = chArr[0].split("-")
    val chArr1 = chArr[1].split(":")
    return " ${chArrRus[2]}.${chArrRus[1]}.${
        chArrRus[0].substring(2, 4)
    }  ${chArr1[0]}:${chArr1[1]}"
}

private fun parsePeriod(period: Period): String {  // разбираем на дни/часы/минуты в стринг
    val weeks = period.weeks
    val days = period.days
    val hours = period.hours
    val minutes = period.minutes
    var daysZ = (weeks * 7 + days).toString() + "д "
    if (weeks * 7 + days == 0) daysZ = ""
    return (daysZ + hours + "ч " + minutes + "м")
}

private fun backUp(context: Context, list: List<String>, fn: String) {
    val folder: File =
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
    val file = File(folder, fn)
    var os = ""
    for (str in list) {
        os += "$str\n"
    }
    writeTextData(file, os)
    Toast.makeText(context, "Data saved to Download", Toast.LENGTH_SHORT).show()
}

private fun writeTextData(file: File, data: String) {
    // Log.d("MyLog", "file=$file   data=$data")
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


    ActivityCompat.requestPermissions(
        context as Activity,
        arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
        29
    )
}

private fun getData(myFile: File): List<String> {
    var mList = listOf<String>()
    try {
        myFile.readLines().also { mList = it }
        //Log.v("MyLog2", mList.toString())
    } catch (e: java.lang.Exception) {
        e.printStackTrace()
    }
    return mList
}
