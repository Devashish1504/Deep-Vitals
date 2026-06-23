package com.deepholistics.deepvitals.presentation.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.deepholistics.deepvitals.presentation.components.PremiumButton
import com.deepholistics.deepvitals.presentation.components.PremiumTextField
import com.deepholistics.deepvitals.ui.theme.*

@Composable
fun ForgotPasswordScreen(
    authState: AuthState,
    onSendReset: (String) -> Unit,
    onNavigateBack: () -> Unit,
    onClearError: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var emailSent by remember { mutableStateOf(false) }

    LaunchedEffect(authState.isSuccess) {
        if (authState.isSuccess) emailSent = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepBlack)
            .padding(horizontal = 32.dp)
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Back button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.Start
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = PureWhite
                )
            }
        }

        Spacer(modifier = Modifier.height(48.dp))

        Text(
            text = "Reset Password",
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.Bold
            ),
            color = PureWhite
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Enter your email address and we'll send you a link to reset your password.",
            style = MaterialTheme.typography.bodyMedium,
            color = SubtleGray,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(40.dp))

        AnimatedVisibility(visible = authState.error != null, enter = fadeIn()) {
            Text(
                text = authState.error ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = VitalRed,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            )
        }

        if (emailSent) {
            Text(
                text = "✅ Password reset email sent!\nCheck your inbox.",
                style = MaterialTheme.typography.bodyLarge,
                color = VitalGreen,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 24.dp)
            )

            PremiumButton(
                text = "Back to Login",
                onClick = onNavigateBack
            )
        } else {
            PremiumTextField(
                value = email,
                onValueChange = { email = it },
                label = "Email",
                leadingIcon = Icons.Filled.Email,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Done
                )
            )

            Spacer(modifier = Modifier.height(32.dp))

            PremiumButton(
                text = "Send Reset Link",
                onClick = { onSendReset(email) },
                isLoading = authState.isLoading
            )
        }
    }
}
