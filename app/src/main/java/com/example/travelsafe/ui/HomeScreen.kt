package com.example.travelsafe.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.telephony.SmsManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import androidx.core.os.LocaleListCompat
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.example.travelsafe.data.AppDatabase
import com.example.travelsafe.data.UserPreferences
import com.example.travelsafe.ui.theme.DarkRed
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File

@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { AppDatabase.getDatabase(context) }
    val userPrefs = remember { UserPreferences(context) }
    val userName by userPrefs.userName.collectAsState(initial = "")
    val profileImageUrl by userPrefs.profileImageUrl.collectAsState(initial = null)

    var capturedImageUri by remember { mutableStateOf<Uri?>(null) }
    var tempUri by remember { mutableStateOf<Uri?>(null) }
    var isSosActive by remember { mutableStateOf(false) }
    val auth = remember { FirebaseAuth.getInstance() }
    val firestore = remember { FirebaseFirestore.getInstance() }

    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    var currentLocation by remember { mutableStateOf(LatLng(28.6139, 77.2090)) } // Default New Delhi

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) capturedImageUri = tempUri
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val locationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        if (!locationGranted) {
            Toast.makeText(context, "Location permission is required for map and safety features", Toast.LENGTH_SHORT).show()
        } else {
            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener { location ->
                    location?.let {
                        currentLocation = LatLng(it.latitude, it.longitude)
                    }
                }
        }
    }

    LaunchedEffect(Unit) {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            firestore.collection("users").document(userId).get()
                .addOnSuccessListener { document ->
                    if (document != null && document.exists()) {
                        val name = document.getString("name") ?: ""
                        val imageUrl = document.getString("profileImageUrl")
                        scope.launch {
                            userPrefs.saveUserProfile(name, imageUrl)
                        }
                    }
                }
        }

        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.CAMERA,
                Manifest.permission.SEND_SMS,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        )
    }

    var showLanguageMenu by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "TRAVELSAFE",
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 2.sp,
                            fontFamily = FontFamily.Serif
                        )
                        userName?.takeIf { it.isNotEmpty() }?.let { name ->
                            Text(
                                name.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { showLanguageMenu = true }) {
                            Icon(Icons.Default.Language, contentDescription = stringResource(id = com.example.travelsafe.R.string.change_language), tint = Color.White)
                        }
                        DropdownMenu(
                            expanded = showLanguageMenu,
                            onDismissRequest = { showLanguageMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(id = com.example.travelsafe.R.string.english)) },
                                onClick = {
                                    val appLocale: LocaleListCompat = LocaleListCompat.forLanguageTags("en")
                                    AppCompatDelegate.setApplicationLocales(appLocale)
                                    showLanguageMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(id = com.example.travelsafe.R.string.hindi)) },
                                onClick = {
                                    val appLocale: LocaleListCompat = LocaleListCompat.forLanguageTags("hi")
                                    AppCompatDelegate.setApplicationLocales(appLocale)
                                    showLanguageMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(id = com.example.travelsafe.R.string.spanish)) },
                                onClick = {
                                    val appLocale: LocaleListCompat = LocaleListCompat.forLanguageTags("es")
                                    AppCompatDelegate.setApplicationLocales(appLocale)
                                    showLanguageMenu = false
                                }
                            )
                        }
                    }
                    IconButton(onClick = { 
                        scope.launch {
                            userPrefs.clearAll()
                            FirebaseAuth.getInstance().signOut()
                            navController.navigate("login") {
                                popUpTo("home") { inclusive = true }
                            }
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = stringResource(id = com.example.travelsafe.R.string.logout), tint = Color.White)
                    }
                    IconButton(onClick = { navController.navigate("settings") }) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = DarkRed,
                    titleContentColor = Color.White
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Google Map Section
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 40.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(480.dp)
                        .padding(16.dp),
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val cameraPositionState = rememberCameraPositionState {
                            position = CameraPosition.fromLatLngZoom(currentLocation, 14f)
                        }

                        // Update camera position when currentLocation changes
                        LaunchedEffect(currentLocation) {
                            cameraPositionState.position = CameraPosition.fromLatLngZoom(currentLocation, 14f)
                        }

                        GoogleMap(
                            modifier = Modifier.fillMaxSize(),
                            cameraPositionState = cameraPositionState,
                            properties = MapProperties(isMyLocationEnabled = true)
                        ) {
                            val markerState = rememberMarkerState(position = currentLocation)
                            LaunchedEffect(currentLocation) {
                                markerState.position = currentLocation
                            }
                            Marker(
                                state = markerState,
                                title = stringResource(id = com.example.travelsafe.R.string.safe_zone),
                                snippet = stringResource(id = com.example.travelsafe.R.string.current_location)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .padding(16.dp)
                                .align(Alignment.TopEnd)
                        ) {
                            ProfileHeaderSmall(capturedImageUri ?: profileImageUrl) {
                                val file = File(context.cacheDir, "profile_temp.jpg")
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                tempUri = uri
                                cameraLauncher.launch(uri)
                            }
                        }
                    }
                }

                // 2. SOS Button
                Box(modifier = Modifier.offset(y = 40.dp)) {
                    SosButton(isSosActive) {
                        if (!isSosActive) {
                            scope.launch {
                                val contacts = db.contactDao().getAllContacts().first().map { it.phoneNumber }
                                if (contacts.isNotEmpty()) {
                                    isSosActive = true
                                    sendEmergencySms(context, currentLocation, contacts)
                                } else {
                                    Toast.makeText(context, "No emergency contacts found! Add them in the Contacts section.", Toast.LENGTH_LONG).show()
                                }
                            }
                        } else {
                            isSosActive = false
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            // 3. Quick Actions Inline Row
            QuickActionsRow(navController)

            Spacer(modifier = Modifier.height(32.dp))

            // 4. Safety Tips Section
            SafetyTipsSection()

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
fun ProfileHeaderSmall(imageModel: Any?, onCameraClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .size(60.dp)
            .clickable { onCameraClick() },
        shape = CircleShape,
        shadowElevation = 4.dp,
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp)
                .clip(CircleShape)
                .background(DarkRed.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            if (imageModel != null) {
                Image(
                    painter = rememberAsyncImagePainter(imageModel),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    Icons.Default.Person, 
                    contentDescription = null, 
                    modifier = Modifier.size(30.dp),
                    tint = DarkRed
                )
            }
        }
    }
}

@Composable
fun SosButton(isActive: Boolean, onClick: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "SosPulsing")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isActive) 1.25f else 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "SosScale"
    )

    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 0.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "SosAlpha"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(130.dp)
                    .graphicsLayer(scaleX = scale, scaleY = scale)
                    .clip(CircleShape)
                    .background(DarkRed.copy(alpha = alpha))
            )
            
            Surface(
                onClick = onClick,
                modifier = Modifier.size(120.dp),
                shape = CircleShape,
                color = DarkRed,
                shadowElevation = 10.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            if (isActive) Icons.Default.GppBad else Icons.Default.Warning, 
                            contentDescription = null, 
                            modifier = Modifier.size(36.dp),
                            tint = Color.White
                        )
                        Text(
                            if (isActive) stringResource(id = com.example.travelsafe.R.string.active) else stringResource(id = com.example.travelsafe.R.string.sos),
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            if (isActive) stringResource(id = com.example.travelsafe.R.string.emergency_contacted) else stringResource(id = com.example.travelsafe.R.string.press_emergency),
            fontSize = 13.sp,
            color = DarkRed,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
fun QuickActionsRow(navController: NavController) {
    Column(modifier = Modifier.padding(horizontal = 24.dp)) {
        Text(
            stringResource(id = com.example.travelsafe.R.string.quick_safety_tools), 
            fontWeight = FontWeight.Bold, 
            fontSize = 18.sp, 
            color = DarkRed,
            fontFamily = FontFamily.Serif
        )
        Spacer(modifier = Modifier.height(16.dp))
        
        val items = listOf(
            Triple(Icons.Default.AddLocationAlt, stringResource(id = com.example.travelsafe.R.string.share_live), DarkRed),
            Triple(Icons.Default.ContactPhone, stringResource(id = com.example.travelsafe.R.string.contacts), DarkRed),
            Triple(Icons.Default.Map, stringResource(id = com.example.travelsafe.R.string.safe_route), DarkRed)
        )

        val context = LocalContext.current
        val shareLiveLabel = stringResource(id = com.example.travelsafe.R.string.share_live)
        val contactsLabel = stringResource(id = com.example.travelsafe.R.string.contacts)
        val safeRouteLabel = stringResource(id = com.example.travelsafe.R.string.safe_route)
        val shareLocationMsgTemplate = stringResource(id = com.example.travelsafe.R.string.share_location_msg)
        val safeRouteSearchQuery = stringResource(id = com.example.travelsafe.R.string.safe_route_search)

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            items(items) { item ->
                val (icon, label, _) = item
                SafetyCard(
                    icon = icon,
                    label = label,
                    modifier = Modifier.width(100.dp)
                ) {
                    when (label) {
                        contactsLabel -> navController.navigate("emergency_contacts")
                        shareLiveLabel -> {
                            // Find current location logic is in HomeScreen, but for simplicity here:
                            // We can use a shared state or just trigger an intent with a generic link if location not ready
                            val locationUrl = "https://www.google.com/maps/search/?api=1&query=current+location"
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareLocationMsgTemplate.format(locationUrl))
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share via"))
                        }
                        safeRouteLabel -> {
                            val mapIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$safeRouteSearchQuery"))
                            mapIntent.setPackage("com.google.android.apps.maps")
                            if (mapIntent.resolveActivity(context.packageManager) != null) {
                                context.startActivity(mapIntent)
                            } else {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/$safeRouteSearchQuery")))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SafetyCard(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    ElevatedCard(
        onClick = onClick,
        modifier = modifier.height(95.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = DarkRed, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                label, 
                fontSize = 12.sp, 
                fontWeight = FontWeight.Bold, 
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun SafetyTipsSection() {
    Column(modifier = Modifier.padding(horizontal = 24.dp)) {
        Text(
            stringResource(id = com.example.travelsafe.R.string.safety_tips), 
            fontWeight = FontWeight.Bold, 
            fontSize = 18.sp, 
            color = DarkRed,
            fontFamily = FontFamily.Serif
        )
        Spacer(modifier = Modifier.height(16.dp))
        val tips = listOf(
            stringResource(id = com.example.travelsafe.R.string.tip_1),
            stringResource(id = com.example.travelsafe.R.string.tip_2),
            stringResource(id = com.example.travelsafe.R.string.tip_3),
            stringResource(id = com.example.travelsafe.R.string.tip_4)
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(tips) { tip ->
                Card(
                    modifier = Modifier.width(260.dp).height(100.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkRed),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        Text(
                            tip, 
                            color = Color.White,
                            textAlign = TextAlign.Center, 
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

private fun sendEmergencySms(context: Context, location: LatLng, emergencyContacts: List<String>) {
    val message = "EMERGENCY! I need help. My location: https://www.google.com/maps/search/?api=1&query=${location.latitude},${location.longitude}"

    try {
        val smsManager = context.getSystemService(SmsManager::class.java)
        emergencyContacts.forEach { contact ->
            smsManager.sendTextMessage(contact, null, message, null, null)
        }
        Toast.makeText(context, "SOS SIGNAL ACTIVATED & SMS SENT!", Toast.LENGTH_LONG).show()
    } catch (e: Exception) {
        Toast.makeText(context, "SMS Failed: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}
