package com.example.travelsafe.ui

import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PhoneCallback
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.compose.ui.res.stringResource
import com.example.travelsafe.data.AppDatabase
import com.example.travelsafe.data.EmergencyContact
import com.example.travelsafe.ui.theme.DarkRed
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencyContactsScreen(navController: NavController) {
    val context = LocalContext.current
    val db = remember { AppDatabase.getDatabase(context) }
    val contactDao = db.contactDao()
    val contacts by contactDao.getAllContacts().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    var newContactName by remember { mutableStateOf("") }
    var newContactPhone by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        stringResource(id = com.example.travelsafe.R.string.emergency_contacts_title), 
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(id = com.example.travelsafe.R.string.cancel), tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkRed,
                    titleContentColor = Color.White
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp)) {
            Text(
                stringResource(id = com.example.travelsafe.R.string.add_new_contact), 
                fontWeight = FontWeight.Bold, 
                color = DarkRed,
                fontFamily = FontFamily.Serif
            )
            
            val textFieldColors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = DarkRed,
                unfocusedTextColor = DarkRed,
                focusedBorderColor = DarkRed,
                unfocusedBorderColor = DarkRed.copy(alpha = 0.5f),
                cursorColor = DarkRed,
                focusedLabelColor = DarkRed,
                unfocusedLabelColor = DarkRed.copy(alpha = 0.7f),
                focusedLeadingIconColor = DarkRed,
                unfocusedLeadingIconColor = DarkRed.copy(alpha = 0.5f)
            )

            OutlinedTextField(
                value = newContactName,
                onValueChange = { newContactName = it },
                label = { Text(stringResource(id = com.example.travelsafe.R.string.name)) },
                modifier = Modifier.fillMaxWidth(),
                colors = textFieldColors,
                singleLine = true
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = newContactPhone,
                onValueChange = { newContactPhone = it },
                label = { Text(stringResource(id = com.example.travelsafe.R.string.phone_number)) },
                modifier = Modifier.fillMaxWidth(),
                colors = textFieldColors,
                singleLine = true
            )
            Spacer(modifier = Modifier.height(16.dp))

            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val scale by animateFloatAsState(
                targetValue = if (isPressed) 0.95f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                label = "ButtonScale"
            )

            Button(
                onClick = {
                    if (newContactName.isNotBlank() && newContactPhone.isNotBlank()) {
                        scope.launch {
                            contactDao.insertContact(
                                EmergencyContact(name = newContactName, phoneNumber = newContactPhone)
                            )
                            newContactName = ""
                            newContactPhone = ""
                        }
                    }
                },
                interactionSource = interactionSource,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .graphicsLayer(scaleX = scale, scaleY = scale),
                colors = ButtonDefaults.buttonColors(containerColor = DarkRed, contentColor = Color.White),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(stringResource(id = com.example.travelsafe.R.string.add_contact_btn), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                stringResource(id = com.example.travelsafe.R.string.your_contacts), 
                fontWeight = FontWeight.Bold, 
                color = DarkRed,
                fontFamily = FontFamily.Serif
            )
            LazyColumn {
                items(contacts) { contact ->
                    ListItem(
                        headlineContent = { Text("${contact.name}: ${contact.phoneNumber}", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium) },
                        trailingContent = {
                            IconButton(onClick = { 
                                scope.launch {
                                    contactDao.deleteContact(contact)
                                }
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = DarkRed.copy(alpha = 0.6f))
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface)
                    )
                    HorizontalDivider(color = DarkRed.copy(alpha = 0.1f))
                }
            }
        }
    }
}

@Composable
fun FakeCallScreen(navController: NavController) {
    val context = LocalContext.current
    var isCalling by remember { mutableStateOf(false) }
    var timer by remember { mutableStateOf(5) }
    var countdownActive by remember { mutableStateOf(false) }

    if (isCalling) {
        FakeCallActiveUI { isCalling = false }
    } else {
        Column(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.AutoMirrored.Filled.PhoneCallback, 
                contentDescription = null, 
                modifier = Modifier.size(100.dp), 
                tint = DarkRed
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                stringResource(id = com.example.travelsafe.R.string.schedule_fake_call), 
                fontSize = 28.sp, 
                fontWeight = FontWeight.Bold,
                color = DarkRed,
                fontFamily = FontFamily.Serif
            )
            Text(
                stringResource(id = com.example.travelsafe.R.string.fake_call_desc), 
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                color = DarkRed.copy(alpha = 0.7f)
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            
            Text(stringResource(id = com.example.travelsafe.R.string.start_in, timer), color = DarkRed, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            Slider(
                value = timer.toFloat(),
                onValueChange = { timer = it.toInt() },
                valueRange = 5f..60f,
                steps = 11,
                colors = SliderDefaults.colors(
                    thumbColor = DarkRed,
                    activeTrackColor = DarkRed,
                    inactiveTrackColor = DarkRed.copy(alpha = 0.2f)
                )
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val scale by animateFloatAsState(
                targetValue = if (isPressed) 0.95f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                label = "ButtonScale"
            )

            val callScheduledMsg = stringResource(id = com.example.travelsafe.R.string.call_scheduled_msg, timer)
            Button(
                onClick = { 
                    countdownActive = true
                    Handler(Looper.getMainLooper()).postDelayed({
                        isCalling = true
                        countdownActive = false
                    }, timer * 1000L)
                    Toast.makeText(context, callScheduledMsg, Toast.LENGTH_SHORT).show()
                },
                enabled = !countdownActive,
                interactionSource = interactionSource,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .graphicsLayer(scaleX = scale, scaleY = scale),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkRed,
                    contentColor = Color.White,
                    disabledContainerColor = DarkRed.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    if (countdownActive) stringResource(id = com.example.travelsafe.R.string.scheduling) else stringResource(id = com.example.travelsafe.R.string.schedule_now),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
            
            TextButton(onClick = { navController.popBackStack() }) {
                Text(stringResource(id = com.example.travelsafe.R.string.cancel), color = DarkRed, fontFamily = FontFamily.Monospace)
            }
        }
    }
}


@Composable
fun FakeCallActiveUI(onHangup: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF1C1C1C))) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.padding(top = 100.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(stringResource(id = com.example.travelsafe.R.string.incoming_call), color = Color.Gray, fontSize = 18.sp)
                Text(stringResource(id = com.example.travelsafe.R.string.fake_caller_name), color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
                Text("0987654321", color = Color.White.copy(alpha = 0.7f))
            }
            
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 80.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                FloatingActionButton(
                    onClick = onHangup,
                    containerColor = Color.Red,
                    shape = CircleShape
                ) {
                    Icon(Icons.Default.CallEnd, contentDescription = "Hang up", tint = Color.White)
                }
                
                FloatingActionButton(
                    onClick = { /* Simulated answer */ },
                    containerColor = Color.Green,
                    shape = CircleShape
                ) {
                    Icon(Icons.Default.Call, contentDescription = "Answer", tint = Color.White)
                }
            }
        }
    }
}
