package com.example.feature.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.InlineMessageBanner
import com.example.ui.components.JappaleOutlinedButton
import com.example.ui.components.JappalePasswordField
import com.example.ui.components.JappalePrimaryButton
import com.example.ui.components.JappaleScreenHeader
import com.example.ui.components.JappaleTextField
import com.example.ui.theme.AccentGold
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.NavyDark
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryBlueLight
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(950)
        onFinished()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(NavyDark, PrimaryBlue)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(id = R.drawable.ic_jappale_mark),
                contentDescription = "JÀPPALE",
                modifier = Modifier
                    .size(116.dp)
                    .clip(RoundedCornerShape(28.dp))
            )
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "JÀPPALE",
                style = MaterialTheme.typography.displayMedium,
                color = SurfaceWhite,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = SurfaceWhite.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
            Spacer(modifier = Modifier.height(34.dp))
            CircularProgressIndicator(
                color = AccentGold,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

private data class OnboardingPage(
    val imageRes: Int,
    val titleRes: Int,
    val descRes: Int
)

@Composable
fun OnboardingScreen(onComplete: () -> Unit) {
    val pages = remember {
        listOf(
            OnboardingPage(R.drawable.img_onboarding_community, R.string.onboarding_title_1, R.string.onboarding_desc_1),
            OnboardingPage(R.drawable.img_onboarding_finance, R.string.onboarding_title_2, R.string.onboarding_desc_2),
            OnboardingPage(R.drawable.img_onboarding_offline, R.string.onboarding_title_3, R.string.onboarding_desc_3)
        )
    }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "JÀPPALE",
                style = MaterialTheme.typography.titleLarge,
                color = NavyDark,
                letterSpacing = 1.sp
            )
            TextButton(onClick = onComplete) {
                Text(stringResource(R.string.action_skip), color = PrimaryBlue)
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { index ->
            val page = pages[index]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(id = page.imageRes),
                    contentDescription = stringResource(page.titleRes),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(270.dp)
                        .clip(RoundedCornerShape(24.dp))
                )
                Spacer(modifier = Modifier.height(28.dp))
                Text(
                    text = stringResource(page.titleRes),
                    style = MaterialTheme.typography.headlineMedium,
                    color = NavyDark,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(page.descRes),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 20.dp)
        ) {
            repeat(pages.size) { index ->
                val active = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .height(8.dp)
                        .width(if (active) 28.dp else 8.dp)
                        .clip(CircleShape)
                        .background(if (active) AccentGold else BorderSubtle)
                )
            }
        }

        val isLast = pagerState.currentPage == pages.lastIndex
        JappalePrimaryButton(
            text = if (isLast) stringResource(R.string.action_start) else stringResource(R.string.action_next),
            onClick = {
                if (isLast) {
                    onComplete()
                } else {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            testTag = "onboarding_next_button"
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
fun WelcomeScreen(
    hasAnyAccount: Boolean,
    onLoginClick: () -> Unit,
    onRegisterClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_welcome_hero),
                contentDescription = "JÀPPALE",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(NavyDark.copy(alpha = 0.25f), NavyDark.copy(alpha = 0.78f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 28.dp)
            ) {
                Surface(
                    color = AccentGold.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = "SÉNÉGAL • FCFA (XOF)",
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "JÀPPALE",
                    style = MaterialTheme.typography.displayLarge,
                    color = SurfaceWhite,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.titleLarge,
                    color = SurfaceWhite.copy(alpha = 0.92f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.widthIn(max = 460.dp)) {
                Text(
                    text = stringResource(R.string.welcome_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(18.dp))
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WelcomeBullet("Membres, cotisations et échéances centralisés")
                        WelcomeBullet("Espèces, Wave, Orange Money et virements suivis")
                        WelcomeBullet("Reçus PDF professionnels et mode hors ligne")
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .padding(top = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (hasAnyAccount) {
                    JappalePrimaryButton(
                        text = stringResource(R.string.action_login),
                        onClick = onLoginClick,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "welcome_login_button"
                    )
                    JappaleOutlinedButton(
                        text = stringResource(R.string.action_register),
                        onClick = onRegisterClick,
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = PrimaryBlue,
                        contentColor = PrimaryBlue,
                        testTag = "welcome_register_button"
                    )
                } else {
                    JappalePrimaryButton(
                        text = stringResource(R.string.action_register),
                        onClick = onRegisterClick,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "welcome_register_button"
                    )
                    JappaleOutlinedButton(
                        text = stringResource(R.string.action_login),
                        onClick = onLoginClick,
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = PrimaryBlue,
                        contentColor = PrimaryBlue,
                        testTag = "welcome_login_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeBullet(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(AccentGold)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = NavyDark,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun LoginScreen(
    uiState: AuthUiState,
    onLogin: (String, String, Boolean) -> Unit,
    onForgotPassword: () -> Unit,
    onGoRegister: () -> Unit,
    onBack: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var rememberMe by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        JappaleScreenHeader(
            title = stringResource(R.string.auth_login_title),
            subtitle = stringResource(R.string.auth_login_subtitle),
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                uiState.successMessage?.let {
                    InlineMessageBanner(it, isError = false)
                }
                uiState.errorMessage?.let {
                    InlineMessageBanner(it, isError = true)
                }

                JappaleTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = stringResource(R.string.auth_email),
                    placeholder = "exemple@association.sn",
                    leadingIcon = Icons.Default.Email,
                    keyboardType = KeyboardType.Email,
                    testTag = "login_email_input"
                )
                JappalePasswordField(
                    value = password,
                    onValueChange = { password = it },
                    label = stringResource(R.string.auth_password),
                    leadingIcon = Icons.Default.Lock,
                    testTag = "login_password_input"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { rememberMe = !rememberMe }
                    ) {
                        Checkbox(
                            checked = rememberMe,
                            onCheckedChange = { rememberMe = it },
                            colors = CheckboxDefaults.colors(checkedColor = PrimaryBlue)
                        )
                        Text(
                            text = stringResource(R.string.auth_remember_me),
                            style = MaterialTheme.typography.bodySmall,
                            color = NavyDark
                        )
                    }
                    TextButton(onClick = onForgotPassword) {
                        Text(
                            text = stringResource(R.string.auth_forgot_password),
                            style = MaterialTheme.typography.labelMedium,
                            color = PrimaryBlue
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                JappalePrimaryButton(
                    text = stringResource(R.string.action_login),
                    onClick = { onLogin(email, password, rememberMe) },
                    loading = uiState.isLoading,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "login_submit_button"
                )

                TextButton(
                    onClick = onGoRegister,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(stringResource(R.string.auth_no_account), color = PrimaryBlue)
                }
            }
        }
    }
}

@Composable
fun RegisterScreen(
    uiState: AuthUiState,
    onCreateAssociation: (String, String, String, String, String, String, String, String, Boolean) -> Unit,
    onJoinAssociation: (String, String, String, String, String, String, String, Boolean) -> Unit,
    onGoLogin: () -> Unit,
    onBack: () -> Unit
) {
    var createMode by remember { mutableStateOf(true) }
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+221 ") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var associationName by remember { mutableStateOf("") }
    var associationAddress by remember { mutableStateOf("") }
    var associationCode by remember { mutableStateOf("") }
    var rememberMe by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        JappaleScreenHeader(
            title = stringResource(R.string.auth_register_title),
            subtitle = stringResource(R.string.auth_register_subtitle),
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = createMode,
                        onClick = { createMode = true },
                        label = { Text(stringResource(R.string.auth_mode_create)) },
                        leadingIcon = { Icon(Icons.Default.Business, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryBlueLight,
                            selectedLabelColor = NavyDark
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !createMode,
                        onClick = { createMode = false },
                        label = { Text(stringResource(R.string.auth_mode_join)) },
                        leadingIcon = { Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryBlueLight,
                            selectedLabelColor = NavyDark
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                uiState.errorMessage?.let { InlineMessageBanner(it, isError = true) }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    JappaleTextField(
                        value = firstName,
                        onValueChange = { firstName = it },
                        label = stringResource(R.string.auth_first_name),
                        leadingIcon = Icons.Default.Person,
                        modifier = Modifier.weight(1f),
                        testTag = "register_firstname_input"
                    )
                    JappaleTextField(
                        value = lastName,
                        onValueChange = { lastName = it },
                        label = stringResource(R.string.auth_last_name),
                        modifier = Modifier.weight(1f),
                        testTag = "register_lastname_input"
                    )
                }

                JappaleTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = stringResource(R.string.auth_email),
                    placeholder = "nom@association.sn",
                    leadingIcon = Icons.Default.Email,
                    keyboardType = KeyboardType.Email,
                    testTag = "register_email_input"
                )
                JappaleTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = stringResource(R.string.auth_phone),
                    placeholder = "+221 77 123 45 67",
                    leadingIcon = Icons.Default.Phone,
                    keyboardType = KeyboardType.Phone,
                    testTag = "register_phone_input"
                )

                AnimatedContent(targetState = createMode, label = "assoc_mode") { creating ->
                    if (creating) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            JappaleTextField(
                                value = associationName,
                                onValueChange = { associationName = it },
                                label = stringResource(R.string.auth_association_name),
                                placeholder = "Ex. Association Ndar Entraide",
                                leadingIcon = Icons.Default.Business,
                                testTag = "register_assoc_name_input"
                            )
                            JappaleTextField(
                                value = associationAddress,
                                onValueChange = { associationAddress = it },
                                label = "Quartier / Ville (facultatif)",
                                placeholder = "Ex. Médina, Dakar",
                                leadingIcon = Icons.Default.LocationOn
                            )
                        }
                    } else {
                        JappaleTextField(
                            value = associationCode,
                            onValueChange = { associationCode = it.uppercase() },
                            label = "Code d'association",
                            placeholder = "Ex. NDA-A1B2",
                            leadingIcon = Icons.Default.Key,
                            testTag = "register_assoc_code_input"
                        )
                    }
                }

                JappalePasswordField(
                    value = password,
                    onValueChange = { password = it },
                    label = stringResource(R.string.auth_password),
                    leadingIcon = Icons.Default.Lock,
                    supportingText = "Minimum 8 caractères, lettres et chiffres.",
                    testTag = "register_password_input"
                )
                JappalePasswordField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = stringResource(R.string.auth_confirm_password),
                    leadingIcon = Icons.Default.Lock,
                    testTag = "register_confirm_password_input"
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { rememberMe = !rememberMe }
                ) {
                    Checkbox(
                        checked = rememberMe,
                        onCheckedChange = { rememberMe = it },
                        colors = CheckboxDefaults.colors(checkedColor = PrimaryBlue)
                    )
                    Text(
                        text = stringResource(R.string.auth_remember_me),
                        style = MaterialTheme.typography.bodySmall,
                        color = NavyDark
                    )
                }

                JappalePrimaryButton(
                    text = stringResource(R.string.action_register),
                    loading = uiState.isLoading,
                    onClick = {
                        if (createMode) {
                            onCreateAssociation(
                                firstName, lastName, email, phone, password, confirmPassword,
                                associationName, associationAddress, rememberMe
                            )
                        } else {
                            onJoinAssociation(
                                firstName, lastName, email, phone, password, confirmPassword,
                                associationCode, rememberMe
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "register_submit_button"
                )

                TextButton(
                    onClick = onGoLogin,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(stringResource(R.string.auth_have_account), color = PrimaryBlue)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun ForgotPasswordScreen(
    uiState: AuthUiState,
    onVerify: (String, String) -> Unit,
    onBack: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+221 ") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        JappaleScreenHeader(
            title = stringResource(R.string.auth_forgot_title),
            subtitle = stringResource(R.string.auth_forgot_subtitle),
            onBack = onBack
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                uiState.errorMessage?.let { InlineMessageBanner(it, isError = true) }
                JappaleTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = stringResource(R.string.auth_email),
                    leadingIcon = Icons.Default.Email,
                    keyboardType = KeyboardType.Email
                )
                JappaleTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = stringResource(R.string.auth_phone),
                    leadingIcon = Icons.Default.Phone,
                    keyboardType = KeyboardType.Phone
                )
                JappalePrimaryButton(
                    text = "Vérifier mon identité",
                    loading = uiState.isLoading,
                    onClick = { onVerify(email, phone) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun ResetPasswordScreen(
    uiState: AuthUiState,
    onReset: (String, String) -> Unit,
    onBack: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        JappaleScreenHeader(
            title = stringResource(R.string.action_reset_password),
            subtitle = "Choisissez un nouveau mot de passe sécurisé.",
            onBack = onBack
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                uiState.errorMessage?.let { InlineMessageBanner(it, isError = true) }
                JappalePasswordField(
                    value = password,
                    onValueChange = { password = it },
                    label = "Nouveau mot de passe",
                    leadingIcon = Icons.Default.Lock
                )
                JappalePasswordField(
                    value = confirm,
                    onValueChange = { confirm = it },
                    label = stringResource(R.string.auth_confirm_password),
                    leadingIcon = Icons.Default.Lock
                )
                JappalePrimaryButton(
                    text = stringResource(R.string.action_confirm),
                    loading = uiState.isLoading,
                    onClick = { onReset(password, confirm) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
