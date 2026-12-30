package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.LocalAccount
import com.example.data.ReminderStage
import com.example.ui.theme.ExamThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WelcomeScreen(
    savedAccounts: List<LocalAccount>,
    onCreateAccount: (fullName: String, email: String, department: String) -> Result<LocalAccount>,
    onSignInIdentifier: (identifier: String) -> Result<LocalAccount>,
    onSelectSavedAccount: (LocalAccount) -> Unit,
    onTryDemo: () -> Unit,
    isDarkTheme: Boolean = ExamThemeTokens.isDark,
    onToggleTheme: () -> Unit = {},
    isSupabaseConfigured: Boolean = false,
    onSupabaseSignUp: (suspend (name: String, email: String, password: String, dept: String) -> Result<Boolean>)? = null,
    onSupabaseSignIn: (suspend (email: String, password: String) -> Result<LocalAccount>)? = null,
    modifier: Modifier = Modifier
) {
    val stageColors = ExamThemeTokens.stageColors
    val palette = ExamThemeTokens.accentPalette
    val density = LocalDensity.current.density

    var showHeader by remember { mutableStateOf(false) }
    var showHero by remember { mutableStateOf(false) }
    var showChips by remember { mutableStateOf(false) }
    var showActions by remember { mutableStateOf(false) }

    var showCreateDialog by remember { mutableStateOf(false) }
    var showSignInDialog by remember { mutableStateOf(false) }

    val infinite = rememberInfiniteTransition(label = "welcome_motion")
    val floatY by infinite.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "floatY"
    )
    val tiltY by infinite.animateFloat(
        initialValue = -3.2f,
        targetValue = 3.2f,
        animationSpec = infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "tiltY"
    )
    val tiltX by infinite.animateFloat(
        initialValue = -1.8f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(tween(4200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "tiltX"
    )
    val orbPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "orbPhase"
    )
    val heroShimmer by infinite.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "heroShimmer"
    )

    LaunchedEffect(Unit) {
        delay(40L)
        showHeader = true
        delay(120L)
        showHero = true
        delay(140L)
        showChips = true
        delay(140L)
        showActions = true
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceContainerLow
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        // Subtle ambient drifting aura orbs
        Canvas(modifier = Modifier.fillMaxSize()) {
            val primaryColor = palette.lightPrimary.copy(alpha = if (isDarkTheme) 0.16f else 0.10f)
            val secondaryColor = stageColors.accent2d.copy(alpha = if (isDarkTheme) 0.12f else 0.08f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryColor, Color.Transparent),
                    center = Offset(
                        size.width * (0.20f + 0.06f * cos(orbPhase)),
                        size.height * (0.16f + 0.04f * sin(orbPhase))
                    ),
                    radius = size.minDimension * 0.55f
                ),
                radius = size.minDimension * 0.55f,
                center = Offset(
                    size.width * (0.20f + 0.06f * cos(orbPhase)),
                    size.height * (0.16f + 0.04f * sin(orbPhase))
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondaryColor, Color.Transparent),
                    center = Offset(
                        size.width * (0.85f + 0.05f * sin(orbPhase)),
                        size.height * (0.78f + 0.04f * cos(orbPhase))
                    ),
                    radius = size.minDimension * 0.60f
                ),
                radius = size.minDimension * 0.60f,
                center = Offset(
                    size.width * (0.85f + 0.05f * sin(orbPhase)),
                    size.height * (0.78f + 0.04f * cos(orbPhase))
                )
            )
        }

        // Top-right Day/Night theme toggle
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            shape = CircleShape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier.testTag("welcome_theme_toggle_button")
            ) {
                AnimatedContent(
                    targetState = isDarkTheme,
                    transitionSpec = {
                        (fadeIn(tween(180)) + scaleIn(initialScale = 0.65f)) togetherWith
                            (fadeOut(tween(140)) + scaleOut(targetScale = 0.65f))
                    },
                    label = "welcome_theme_icon"
                ) { dark ->
                    Icon(
                        imageVector = if (dark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (dark) "Switch to Day theme" else "Switch to Night theme",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // App Badge + Title (stagger 1)
            AnimatedVisibility(
                visible = showHeader,
                enter = fadeIn(tween(360)) +
                    slideInVertically(
                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 240f)
                    ) { -it / 2 } +
                    scaleIn(initialScale = 0.86f)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        color = palette.heroEnd,
                        shape = RoundedCornerShape(20.dp),
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(60.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Your calm study countdown & 4-stage alert studio",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 3D Floating Hero Card with Shimmer Sweep (stagger 2)
            AnimatedVisibility(
                visible = showHero,
                enter = fadeIn(tween(420)) +
                    slideInVertically(
                        spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = 180f)
                    ) { it / 5 } +
                    scaleIn(initialScale = 0.90f)
            ) {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_auth_hero_1798524257585)
                } else null

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 10.dp,
                    modifier = Modifier.graphicsLayer {
                        translationY = floatY * density
                        rotationY = tiltY
                        rotationX = tiltX
                        cameraDistance = 16f * density
                    }
                ) {
                    Box {
                        AsyncImage(
                            model = R.drawable.img_auth_hero_1798524257585,
                            contentDescription = stringResource(R.string.auth_hero_desc),
                            placeholder = previewPainter,
                            error = previewPainter,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(24.dp)),
                            contentScale = ContentScale.Crop
                        )
                        // Subtle diagonal sheen
                        Canvas(
                            modifier = Modifier
                                .matchParentSize()
                                .clip(RoundedCornerShape(24.dp))
                        ) {
                            val sx = heroShimmer * size.width
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.14f),
                                        Color.Transparent
                                    ),
                                    start = Offset(sx - 90.dp.toPx(), 0f),
                                    end = Offset(sx + 90.dp.toPx(), size.height)
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 4-Stage Reminder Chips (stagger 3)
            AnimatedVisibility(
                visible = showChips,
                enter = fadeIn(tween(340)) + slideInVertically { it / 3 }
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple(ReminderStage.THREE_DAYS, stageColors.accent3d, stageColors.container3d),
                        Triple(ReminderStage.TWO_DAYS, stageColors.accent2d, stageColors.container2d),
                        Triple(ReminderStage.ONE_DAY, stageColors.accent1d, stageColors.container1d),
                        Triple(ReminderStage.ONE_HOUR, stageColors.accent1h, stageColors.container1h)
                    ).forEach { (stage, accent, container) ->
                        Surface(
                            color = container,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                                Text(
                                    text = stage.fullLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Primary / Demo / Sign-in Link Bar (stagger 4)
            AnimatedVisibility(
                visible = showActions,
                enter = fadeIn(tween(360)) +
                    slideInVertically(
                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 220f)
                    ) { it / 2 }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Button(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("create_account_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Create New Account",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = onTryDemo,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("try_demo_account_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Explore Demo Account",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Link bar for Already Created Account
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { showSignInDialog = true }
                            .testTag("already_have_account_link")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Already have an account?",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Sign in",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = if (isSupabaseConfigured) {
                            "Supabase cloud sync ready · Offline mode always available"
                        } else {
                            "Local mode active · Add Supabase keys in Secrets for cloud sync"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateAccountDialog(
            isSupabaseConfigured = isSupabaseConfigured && onSupabaseSignUp != null,
            onDismiss = { showCreateDialog = false },
            onCreateLocal = { name, email, dept ->
                val result = onCreateAccount(name, email, dept)
                if (result.isSuccess) showCreateDialog = false
                result
            },
            onCreateCloud = { name, email, password, dept ->
                val fn = onSupabaseSignUp ?: return@CreateAccountDialog Result.failure(
                    IllegalStateException("Cloud sign-up unavailable")
                )
                val result = fn(name, email, password, dept)
                if (result.getOrNull() == true) {
                    showCreateDialog = false
                }
                result
            }
        )
    }

    if (showSignInDialog) {
        ExistingAccountDialog(
            savedAccounts = savedAccounts,
            isSupabaseConfigured = isSupabaseConfigured && onSupabaseSignIn != null,
            onDismiss = { showSignInDialog = false },
            onSelectAccount = { acct ->
                showSignInDialog = false
                onSelectSavedAccount(acct)
            },
            onSignInIdentifier = { identifier ->
                val result = onSignInIdentifier(identifier)
                if (result.isSuccess) showSignInDialog = false
                result
            },
            onSignInCloud = { email, password ->
                val fn = onSupabaseSignIn ?: return@ExistingAccountDialog Result.failure(
                    IllegalStateException("Cloud sign-in unavailable")
                )
                val result = fn(email, password)
                if (result.isSuccess) showSignInDialog = false
                result
            }
        )
    }
}

@Composable
private fun CreateAccountDialog(
    isSupabaseConfigured: Boolean,
    onDismiss: () -> Unit,
    onCreateLocal: (name: String, email: String, dept: String) -> Result<LocalAccount>,
    onCreateCloud: suspend (name: String, email: String, password: String, dept: String) -> Result<Boolean>
) {
    val scope = rememberCoroutineScope()
    var useCloud by remember(isSupabaseConfigured) { mutableStateOf(isSupabaseConfigured) }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var department by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (useCloud) Icons.Rounded.CloudDone else Icons.Rounded.PersonAdd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(if (useCloud) "Create Cloud Account" else "Create Local Account")
                }
                IconButton(
                    onClick = onDismiss,
                    enabled = !isLoading,
                    modifier = Modifier.testTag("create_dialog_close_x_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close dialog",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = if (useCloud) {
                        "Backed by Supabase Postgres with Row Level Security. Syncs exams and settings across devices."
                    } else {
                        "Saved directly on this device so all your exams & reminder alerts persist offline."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; errorMsg = null; infoMsg = null },
                    label = { Text("Full name *") },
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_name_input")
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; errorMsg = null; infoMsg = null },
                    label = { Text(if (useCloud) "Email *" else "Email (optional)") },
                    singleLine = true,
                    enabled = !isLoading,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_email_input")
                )
                if (useCloud) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; errorMsg = null; infoMsg = null },
                        label = { Text("Password (6+ chars) *") },
                        singleLine = true,
                        enabled = !isLoading,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.testTag("create_password_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password"
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_password_input")
                    )
                }
                OutlinedTextField(
                    value = department,
                    onValueChange = { department = it },
                    label = { Text("Major / Department (optional)") },
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_dept_input")
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (infoMsg != null) {
                    Text(
                        text = infoMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (isSupabaseConfigured) {
                    TextButton(
                        onClick = {
                            useCloud = !useCloud
                            errorMsg = null
                            infoMsg = null
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("create_mode_toggle_button")
                    ) {
                        Text(
                            text = if (useCloud) "Use offline local profile instead" else "Use Supabase cloud account",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    errorMsg = null
                    infoMsg = null
                    if (useCloud) {
                        isLoading = true
                        scope.launch {
                            val res = onCreateCloud(fullName, email, password, department)
                            isLoading = false
                            res.onSuccess { entered ->
                                if (!entered) {
                                    infoMsg = "Check your email to confirm your account, then sign in."
                                }
                            }.onFailure { err ->
                                errorMsg = err.message ?: "Unable to create cloud account."
                            }
                        }
                    } else {
                        val res = onCreateLocal(fullName, email, department)
                        errorMsg = res.exceptionOrNull()?.message
                    }
                },
                enabled = !isLoading,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_create_account_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(if (useCloud) "Sign Up" else "Create")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Cancel") }
        }
    )
}

@Composable
private fun ExistingAccountDialog(
    savedAccounts: List<LocalAccount>,
    isSupabaseConfigured: Boolean,
    onDismiss: () -> Unit,
    onSelectAccount: (LocalAccount) -> Unit,
    onSignInIdentifier: (String) -> Result<LocalAccount>,
    onSignInCloud: suspend (email: String, password: String) -> Result<LocalAccount>
) {
    val scope = rememberCoroutineScope()
    var useCloud by remember(isSupabaseConfigured) { mutableStateOf(isSupabaseConfigured) }
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (useCloud) Icons.Rounded.CloudDone else Icons.Rounded.School,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text("Sign in to Account")
                }
                IconButton(
                    onClick = onDismiss,
                    enabled = !isLoading,
                    modifier = Modifier.testTag("signin_dialog_close_x_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close dialog",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (savedAccounts.isNotEmpty()) {
                    Text(
                        text = "Saved on this device:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        savedAccounts.forEach { acct ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable(enabled = !isLoading) { onSelectAccount(acct) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = acct.fullName.firstOrNull()?.uppercaseChar()?.toString() ?: "S",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = acct.fullName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (acct.isCloudBacked) "${acct.email} · Cloud" else acct.email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                OutlinedTextField(
                    value = identifier,
                    onValueChange = { identifier = it; errorMsg = null },
                    label = { Text(if (useCloud) "Email" else "Enter name or email") },
                    singleLine = true,
                    enabled = !isLoading,
                    keyboardOptions = if (useCloud) {
                        KeyboardOptions(keyboardType = KeyboardType.Email)
                    } else {
                        KeyboardOptions.Default
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("signin_identifier_input")
                )
                if (useCloud) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; errorMsg = null },
                        label = { Text("Password") },
                        singleLine = true,
                        enabled = !isLoading,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.testTag("signin_password_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password"
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signin_password_input")
                    )
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (isSupabaseConfigured) {
                    TextButton(
                        onClick = {
                            useCloud = !useCloud
                            errorMsg = null
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("signin_mode_toggle_button")
                    ) {
                        Text(
                            text = if (useCloud) "Look up local profile instead" else "Sign in with Supabase cloud",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    errorMsg = null
                    if (useCloud) {
                        isLoading = true
                        scope.launch {
                            val res = onSignInCloud(identifier, password)
                            isLoading = false
                            errorMsg = res.exceptionOrNull()?.message
                        }
                    } else {
                        val res = onSignInIdentifier(identifier)
                        errorMsg = res.exceptionOrNull()?.message
                    }
                },
                enabled = !isLoading,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_signin_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(if (useCloud) "Sign In" else "Continue")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Cancel") }
        }
    )
}

