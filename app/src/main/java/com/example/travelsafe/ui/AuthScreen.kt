package com.example.travelsafe.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.example.travelsafe.data.UserPreferences
import com.example.travelsafe.ui.theme.DarkRed
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import kotlinx.coroutines.launch
import java.io.File
import kotlin.random.Random

@Composable
fun LoginScreen(navController: NavController, initialLoginId: String = "") {
    val localContext = LocalContext.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var visible by remember { mutableStateOf(true) }
    val auth: FirebaseAuth = remember { FirebaseAuth.getInstance() }
    val firestore = remember { FirebaseFirestore.getInstance() }
    val userPrefs = remember { UserPreferences(localContext) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        visible = true
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(800)) + slideInVertically(initialOffsetY = { 50 })
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // ... (Icon and App Name code remains same)
                val infiniteTransition = rememberInfiniteTransition(label = "IconPulse")
                val iconScale by infiniteTransition.animateFloat(
                    initialValue = 1f,
                    targetValue = 1.05f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(2000, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "Scale"
                )

                Icon(
                    imageVector = Icons.Default.TravelExplore,
                    contentDescription = null,
                    modifier = Modifier
                        .size(100.dp)
                        .graphicsLayer(scaleX = iconScale, scaleY = iconScale),
                    tint = DarkRed
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = stringResource(id = com.example.travelsafe.R.string.app_name),
                    fontSize = 32.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.ExtraBold,
                    color = DarkRed
                )

                Text(
                    text = stringResource(id = com.example.travelsafe.R.string.tagline),
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Monospace,
                    color = DarkRed.copy(alpha = 0.7f),
                    modifier = Modifier.padding(bottom = 32.dp)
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
                    value = email,
                    onValueChange = { 
                        email = it
                        emailError = null
                    },
                    label = { Text("Email") },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                    singleLine = true,
                    colors = textFieldColors,
                    isError = emailError != null,
                    supportingText = {
                        if (emailError != null) {
                            Text(text = emailError!!, color = MaterialTheme.colorScheme.error)
                        }
                    }
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                OutlinedTextField(
                    value = password,
                    onValueChange = { 
                        password = it
                        passwordError = null
                    },
                    label = { Text(stringResource(id = com.example.travelsafe.R.string.password)) },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    singleLine = true,
                    colors = textFieldColors,
                    isError = passwordError != null,
                    supportingText = {
                        if (passwordError != null) {
                            Text(text = passwordError!!, color = MaterialTheme.colorScheme.error)
                        }
                    }
                )
                
                Spacer(modifier = Modifier.height(32.dp))

                var isLoading by remember { mutableStateOf(false) }
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (isPressed) 0.95f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                    label = "ButtonScale"
                )
                
                if (isLoading) {
                    CircularProgressIndicator(color = DarkRed)
                } else {
                    Button(
                        onClick = { 
                            val isEmailValid = android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
                            val isPasswordValid = password.length >= 6

                            if (!isEmailValid) emailError = "Please enter a valid email"
                            if (!isPasswordValid) passwordError = "Password must be at least 6 characters"

                            if (isEmailValid && isPasswordValid) {
                                isLoading = true
                                auth.signInWithEmailAndPassword(email, password)
                                    .addOnCompleteListener { task ->
                                        if (task.isSuccessful) {
                                            val userId = auth.currentUser?.uid
                                            if (userId != null) {
                                                firestore.collection("users").document(userId).get()
                                                    .addOnSuccessListener { document ->
                                                        isLoading = false
                                                        if (document != null && document.exists()) {
                                                            val name = document.getString("name") ?: ""
                                                            val imageUrl = document.getString("profileImageUrl")
                                                            scope.launch {
                                                                userPrefs.saveUserProfile(name, imageUrl)
                                                                userPrefs.saveToken(userId)
                                                                navController.navigate("home") {
                                                                    popUpTo("login") { inclusive = true }
                                                                }
                                                            }
                                                        } else {
                                                            Toast.makeText(localContext, "User data not found in database", Toast.LENGTH_SHORT).show()
                                                            auth.signOut()
                                                        }
                                                    }
                                                    .addOnFailureListener { e ->
                                                        isLoading = false
                                                        Toast.makeText(localContext, "Error fetching user data: ${e.message}", Toast.LENGTH_SHORT).show()
                                                    }
                                            } else {
                                                isLoading = false
                                                Toast.makeText(localContext, "Authentication failed: User ID null", Toast.LENGTH_SHORT).show()
                                            }
                                        } else {
                                            isLoading = false
                                            Toast.makeText(localContext, "Login Failed: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                            }
                        },
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(55.dp)
                            .graphicsLayer(scaleX = scale, scaleY = scale),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DarkRed,
                            contentColor = Color.White
                        )
                    ) {
                        Text(stringResource(id = com.example.travelsafe.R.string.login_btn), fontSize = 18.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                TextButton(onClick = { navController.navigate("registration") }) {
                    Text(
                        stringResource(id = com.example.travelsafe.R.string.go_to_register),
                        color = DarkRed,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}




@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistrationScreen(navController: NavController) {
    val localContext = LocalContext.current
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("India") }
    var idNumber by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    
    var nameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var mobileError by remember { mutableStateOf<String?>(null) }
    var idError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var confirmPasswordError by remember { mutableStateOf<String?>(null) }
    
    var profileImageUri by remember { mutableStateOf<Uri?>(null) }
    var tempUri by remember { mutableStateOf<Uri?>(null) }
    var showImageSourceDialog by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }

    val auth = remember { FirebaseAuth.getInstance() }
    val db = remember { FirebaseFirestore.getInstance() }
    val storage = remember { FirebaseStorage.getInstance() }
    val userPrefs = remember { UserPreferences(localContext) }
    val scope = rememberCoroutineScope()

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) profileImageUri = tempUri
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        profileImageUri = uri
    }
    
    var expanded by remember { mutableStateOf(false) }
    val countries = listOf("India", "USA", "UK", "Canada", "Australia", "Germany", "France", "Japan")

    var visible by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        visible = true
    }

    if (showImageSourceDialog) {
        AlertDialog(
            onDismissRequest = { showImageSourceDialog = false },
            title = { Text(stringResource(id = com.example.travelsafe.R.string.select_photo_source), color = DarkRed, fontFamily = FontFamily.Serif) },
            text = { Text(stringResource(id = com.example.travelsafe.R.string.choose_photo_msg)) },
            confirmButton = {
                TextButton(onClick = {
                    val file = File(localContext.cacheDir, "reg_profile_temp.jpg")
                    val uri = FileProvider.getUriForFile(localContext, "${localContext.packageName}.fileprovider", file)
                    tempUri = uri
                    cameraLauncher.launch(uri)
                    showImageSourceDialog = false
                }) {
                    Text(stringResource(id = com.example.travelsafe.R.string.camera), color = DarkRed)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    galleryLauncher.launch("image/*")
                    showImageSourceDialog = false
                }) {
                    Text(stringResource(id = com.example.travelsafe.R.string.gallery), color = DarkRed)
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(800)) + slideInHorizontally(initialOffsetX = { 50 })
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top
            ) {
                Spacer(modifier = Modifier.height(32.dp))
                
                Box(
                    contentAlignment = Alignment.BottomEnd,
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(CircleShape)
                            .background(DarkRed.copy(alpha = 0.1f))
                            .clickable { showImageSourceDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        if (profileImageUri != null) {
                            Image(
                                painter = rememberAsyncImagePainter(profileImageUri),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                Icons.Default.AddAPhoto, 
                                contentDescription = "Add Photo", 
                                modifier = Modifier.size(40.dp),
                                tint = DarkRed
                            )
                        }
                    }
                    if (profileImageUri == null) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(DarkRed),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Add, 
                                contentDescription = null, 
                                modifier = Modifier.size(20.dp),
                                tint = Color.White
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(id = com.example.travelsafe.R.string.create_account), 
                    fontSize = 28.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = DarkRed,
                    modifier = Modifier.padding(bottom = 24.dp)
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
                    unfocusedLeadingIconColor = DarkRed.copy(alpha = 0.5f),
                    focusedTrailingIconColor = DarkRed,
                    unfocusedTrailingIconColor = DarkRed.copy(alpha = 0.5f)
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { 
                        name = it
                        nameError = null
                    },
                    label = { Text(stringResource(id = com.example.travelsafe.R.string.full_name)) },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    singleLine = true,
                    colors = textFieldColors,
                    isError = nameError != null,
                    supportingText = { nameError?.let { Text(it) } }
                )
                
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = { 
                        email = it
                        emailError = null
                    },
                    label = { Text("Email") },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                    singleLine = true,
                    colors = textFieldColors,
                    isError = emailError != null,
                    supportingText = { emailError?.let { Text(it) } }
                )
                
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = mobile,
                    onValueChange = { 
                        if (it.all { char -> char.isDigit() } && it.length <= 10) {
                            mobile = it
                            mobileError = null
                        }
                    },
                    label = { Text(stringResource(id = com.example.travelsafe.R.string.mobile_number)) },
                    leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                    singleLine = true,
                    colors = textFieldColors,
                    isError = mobileError != null,
                    supportingText = { mobileError?.let { Text(it) } }
                )
                
                Spacer(modifier = Modifier.height(16.dp))

                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = country,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(id = com.example.travelsafe.R.string.select_country)) },
                        leadingIcon = { Icon(Icons.Default.Public, contentDescription = null) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                        colors = textFieldColors
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                    ) {
                        countries.forEach { selectionOption ->
                            DropdownMenuItem(
                                text = { Text(selectionOption, color = DarkRed) },
                                onClick = {
                                    country = selectionOption
                                    expanded = false
                                    idNumber = ""
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = idNumber,
                    onValueChange = { 
                        idNumber = it
                        idError = null
                    },
                    label = { Text(if (country == "India") stringResource(id = com.example.travelsafe.R.string.aadhar_number) else stringResource(id = com.example.travelsafe.R.string.passport_number)) },
                    leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (country == "India") KeyboardType.Number else KeyboardType.Text,
                        imeAction = ImeAction.Next
                    ),
                    singleLine = true,
                    colors = textFieldColors,
                    isError = idError != null,
                    supportingText = { idError?.let { Text(it) } }
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                OutlinedTextField(
                    value = password,
                    onValueChange = { 
                        password = it
                        passwordError = null
                    },
                    label = { Text(stringResource(id = com.example.travelsafe.R.string.password)) },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next
                    ),
                    singleLine = true,
                    colors = textFieldColors,
                    isError = passwordError != null,
                    supportingText = { passwordError?.let { Text(it) } }
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { 
                        confirmPassword = it
                        confirmPasswordError = null
                    },
                    label = { Text(stringResource(id = com.example.travelsafe.R.string.confirm_password)) },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    singleLine = true,
                    colors = textFieldColors,
                    isError = confirmPasswordError != null,
                    supportingText = { confirmPasswordError?.let { Text(it) } }
                )
                
                Spacer(modifier = Modifier.height(32.dp))

                val regInteractionSource = remember { MutableInteractionSource() }
                val isPressed by regInteractionSource.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (isPressed) 0.95f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                    label = "ButtonScale"
                )
                
                if (isLoading) {
                    CircularProgressIndicator(color = DarkRed)
                } else {
                    Button(
                        onClick = {
                            val isNameValid = name.isNotBlank()
                            val isEmailValid = android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
                            val isMobileValid = mobile.length == 10
                            val isIdValid = idNumber.isNotBlank()
                            val isPasswordValid = password.length >= 6
                            val isConfirmValid = password == confirmPassword

                            if (!isNameValid) nameError = "Name cannot be empty"
                            if (!isEmailValid) emailError = "Enter a valid email"
                            if (!isMobileValid) mobileError = "Enter 10-digit mobile number"
                            if (!isIdValid) idError = "ID number is required"
                            if (!isPasswordValid) passwordError = "Password too short (min 6)"
                            if (!isConfirmValid) confirmPasswordError = "Passwords do not match"

                            if (isNameValid && isEmailValid && isMobileValid && isIdValid && isPasswordValid && isConfirmValid) {
                                isLoading = true
                                auth.createUserWithEmailAndPassword(email, password)
                                    .addOnCompleteListener { task ->
                                        if (task.isSuccessful) {
                                            val userId = auth.currentUser?.uid ?: ""
                                            if (profileImageUri != null) {
                                                val storageRef: StorageReference = storage.reference.child("profile_images/$userId.jpg")
                                                storageRef.putFile(profileImageUri!!)
                                                    .addOnSuccessListener {
                                                        storageRef.downloadUrl.addOnSuccessListener { uri: Uri ->
                                                            saveUserToFirestore(userId, name, email, mobile, country, idNumber, uri.toString(), db, localContext, navController, userPrefs, scope) { isLoading = false }
                                                        }
                                                    }
                                                    .addOnFailureListener { e ->
                                                        isLoading = false
                                                        Toast.makeText(localContext, "Storage Error: ${e.message}", Toast.LENGTH_SHORT).show()
                                                    }
                                            } else {
                                                saveUserToFirestore(userId, name, email, mobile, country, idNumber, null, db, localContext, navController, userPrefs, scope) { isLoading = false }
                                            }
                                        } else {
                                            isLoading = false
                                            Toast.makeText(localContext, "Auth Error: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                            } else {
                                Toast.makeText(localContext, "Please fix the errors above", Toast.LENGTH_SHORT).show()
                            }
                        },
                        interactionSource = regInteractionSource,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(55.dp)
                            .graphicsLayer(scaleX = scale, scaleY = scale),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DarkRed,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = stringResource(id = com.example.travelsafe.R.string.register_btn),
                            fontSize = 18.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                TextButton(onClick = { navController.popBackStack() }) {
                    Text(
                        stringResource(id = com.example.travelsafe.R.string.already_have_account),
                        color = DarkRed,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    )
                }
                
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

private fun saveUserToFirestore(
    userId: String,
    name: String,
    email: String,
    mobile: String,
    country: String,
    idNumber: String,
    profileImageUrl: String?,
    db: FirebaseFirestore,
    context: android.content.Context,
    navController: NavController,
    userPrefs: UserPreferences,
    scope: kotlinx.coroutines.CoroutineScope,
    onComplete: () -> Unit
) {
    val userMap = hashMapOf(
        "name" to name,
        "email" to email,
        "mobile" to mobile,
        "country" to country,
        "idNumber" to idNumber,
        "profileImageUrl" to profileImageUrl
    )

    db.collection("users").document(userId).set(userMap)
        .addOnSuccessListener {
            scope.launch {
                userPrefs.saveUserProfile(name, profileImageUrl)
                userPrefs.saveToken(userId)
                onComplete()
                Toast.makeText(context, "Registration Successful!", Toast.LENGTH_SHORT).show()
                navController.navigate("home") {
                    popUpTo("login") { inclusive = true }
                }
            }
        }
        .addOnFailureListener { e ->
            onComplete()
            Toast.makeText(context, "Firestore Error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
}


