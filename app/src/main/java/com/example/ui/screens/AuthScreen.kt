package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.BamperEmblemImage
import com.example.ui.components.BamperTextFieldShape
import com.example.ui.components.bamperOutlinedTextFieldColors
import com.example.ui.theme.LocalBamperColors

@Composable
fun AuthScreen(
    isBootstrapped: Boolean?,
    isBusy: Boolean,
    errorMessage: String?,
    resetRequestSuccessMessage: String?,
    onSignIn: (username: String, password: String) -> Unit,
    onBootstrapSuperAdmin: (username: String, fullName: String, password: String) -> Unit,
    onSubmitPasswordResetRequest: (
        username: String,
        requesterName: String,
        contactOrNote: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onClearError: () -> Unit
) {
    val bamperColors = LocalBamperColors.current
    var showBootstrapForm by rememberSaveable(isBootstrapped) {
        mutableStateOf(isBootstrapped == false)
    }
    var username by rememberSaveable { mutableStateOf("") }
    var fullName by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var showForgotPasswordDialog by rememberSaveable { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BamperEmblemImage(size = 104.dp)

            Spacer(Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.org_full_name),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(20.dp))

            if (isBootstrapped == false) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = !showBootstrapForm,
                        onClick = { showBootstrapForm = false; localError = null; onClearError() },
                        label = { Text("Masuk Akun") },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                    )
                    FilterChip(
                        selected = showBootstrapForm,
                        onClick = { showBootstrapForm = true; localError = null; onClearError() },
                        label = { Text("Setup Super Admin") },
                        leadingIcon = {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                    )
                }
                Spacer(Modifier.height(12.dp))
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = if (bamperColors.isDark) 4.dp else 0.dp,
                shadowElevation = bamperColors.cardShadowElevation
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (showBootstrapForm) "Inisialisasi Super Admin Perdana" else "Masuk Portal Organisasi",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (showBootstrapForm) {
                            "Organisasi belum memiliki Super Admin. Buat akun Super Admin pertama untuk mulai mendaftarkan Ketua, Sekretaris, Bendahara, dan Anggota."
                        } else {
                            "Gunakan username dan password yang diberikan oleh Super Admin."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (showBootstrapForm) {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it; localError = null; onClearError() },
                            label = { Text("Nama Lengkap") },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                            singleLine = true,
                            shape = BamperTextFieldShape,
                            colors = bamperOutlinedTextFieldColors(),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it; localError = null; onClearError() },
                        label = { Text("Username") },
                        placeholder = { Text("contoh: ketua08") },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                        singleLine = true,
                        shape = BamperTextFieldShape,
                        colors = bamperOutlinedTextFieldColors(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("username_input")
                    )

                    val validateAndSubmit: () -> Unit = {
                        val normalizedUser = com.example.data.AuthRepository.normalizeUsername(username)
                        when {
                            !com.example.data.AuthRepository.isValidUsername(normalizedUser) ->
                                localError = "Username minimal 3 karakter (huruf kecil, angka, titik, atau garis bawah)."
                            showBootstrapForm && fullName.trim().length !in 2..80 ->
                                localError = "Nama lengkap harus 2 sampai 80 karakter."
                            password.length < 6 ->
                                localError = "Password minimal 6 karakter."
                            showBootstrapForm && password != confirmPassword ->
                                localError = "Konfirmasi password tidak cocok."
                            showBootstrapForm ->
                                onBootstrapSuperAdmin(normalizedUser, fullName.trim(), password)
                            else ->
                                onSignIn(normalizedUser, password)
                        }
                    }

                    val visibilityDesc = stringResource(R.string.cd_password_visibility)
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; localError = null; onClearError() },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = visibilityDesc
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        shape = BamperTextFieldShape,
                        colors = bamperOutlinedTextFieldColors(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = if (showBootstrapForm) ImeAction.Next else ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (!showBootstrapForm) {
                                    validateAndSubmit()
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("password_input")
                    )

                    if (!showBootstrapForm) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    localError = null
                                    onClearError()
                                    showForgotPasswordDialog = true
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("forgot_password_button")
                            ) {
                                Text(
                                    text = "Lupa Password?",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    if (showBootstrapForm) {
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it; localError = null; onClearError() },
                            label = { Text("Konfirmasi Password") },
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            shape = BamperTextFieldShape,
                            colors = bamperOutlinedTextFieldColors(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { validateAndSubmit() }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (!resetRequestSuccessMessage.isNullOrBlank()) {
                        Surface(
                            color = bamperColors.income.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, bamperColors.income.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = resetRequestSuccessMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = bamperColors.income,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    val shownError = localError ?: errorMessage
                    if (!shownError.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = shownError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = validateAndSubmit,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("login_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text(
                                text = if (showBootstrapForm) "Buat Super Admin & Masuk" else "Masuk ke Portal",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "${stringResource(R.string.app_name)} • Versi ${BuildConfig.VERSION_NAME} • ${stringResource(R.string.app_copyright_label)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }

    if (showForgotPasswordDialog) {
        ForgotPasswordRequestDialog(
            initialUsername = username,
            isBusy = isBusy,
            errorMessage = errorMessage,
            onDismiss = {
                if (!isBusy) {
                    onClearError()
                    showForgotPasswordDialog = false
                }
            },
            onSubmit = { reqUsername, reqName, reqContact ->
                onSubmitPasswordResetRequest(reqUsername, reqName, reqContact) {
                    showForgotPasswordDialog = false
                }
            }
        )
    }
}

@Composable
private fun ForgotPasswordRequestDialog(
    initialUsername: String,
    isBusy: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (username: String, requesterName: String, contactOrNote: String) -> Unit
) {
    var username by rememberSaveable { mutableStateOf(initialUsername) }
    var requesterName by rememberSaveable { mutableStateOf("") }
    var contactOrNote by rememberSaveable { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("forgot_password_dialog"),
        title = { Text("Lupa Password") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Kirim permintaan reset password ke panel Super Admin agar akses akun Anda dapat dibantu dan dibuatkan password sementara baru.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it; localError = null },
                    label = { Text("Username Akun") },
                    placeholder = { Text("contoh: anggota08") },
                    singleLine = true,
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("forgot_username_input")
                )
                OutlinedTextField(
                    value = requesterName,
                    onValueChange = { requesterName = it; localError = null },
                    label = { Text("Nama Lengkap") },
                    singleLine = true,
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("forgot_requester_name_input")
                )
                OutlinedTextField(
                    value = contactOrNote,
                    onValueChange = { contactOrNote = it; localError = null },
                    label = { Text("No. WhatsApp / Catatan (Opsional)") },
                    placeholder = { Text("contoh: 0812xxxx / lupa sandi") },
                    maxLines = 2,
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("forgot_contact_note_input")
                )
                val shownError = localError ?: errorMessage
                if (!shownError.isNullOrBlank()) {
                    Text(
                        text = shownError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val normalized = com.example.data.AuthRepository.normalizeUsername(username)
                    val cleanName = requesterName.trim()
                    val cleanNote = contactOrNote.trim()
                    when {
                        !com.example.data.AuthRepository.isValidUsername(normalized) ->
                            localError = "Username minimal 3 karakter (huruf kecil, angka, titik, atau garis bawah)."
                        cleanName.length !in 2..80 ->
                            localError = "Nama lengkap harus 2 sampai 80 karakter."
                        cleanNote.length > 200 ->
                            localError = "Catatan atau kontak maksimal 200 karakter."
                        else -> onSubmit(normalized, cleanName, cleanNote)
                    }
                },
                enabled = !isBusy,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("submit_forgot_password_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Kirim ke Super Admin")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun FirstLoginPasswordAlertDialog(
    username: String,
    isBusy: Boolean,
    errorMessage: String?,
    onChangePassword: (String) -> Unit,
    onSignOut: () -> Unit
) {
    var newPassword by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { /* Mandatory first-login alert cannot be silently dismissed */ },
        modifier = Modifier.testTag("change_password_alert_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = LocalBamperColors.current.warning,
                modifier = Modifier.size(34.dp)
            )
        },
        title = {
            Text(
                text = "Wajib Ganti Password Awal",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Akun @$username baru pertama kali login atau masih menggunakan password sementara dari Admin. Demi keamanan, segera buat password baru Anda.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; localError = null },
                    label = { Text("Password Baru (min. 6 karakter)") },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = stringResource(R.string.cd_password_visibility)
                            )
                        }
                    },
                    singleLine = true,
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_password_input")
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; localError = null },
                    label = { Text("Ulangi Password Baru") },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                val err = localError ?: errorMessage
                if (!err.isNullOrBlank()) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        newPassword.length < 6 -> localError = "Password baru minimal 6 karakter."
                        newPassword != confirmPassword -> localError = "Konfirmasi password tidak sama."
                        else -> onChangePassword(newPassword)
                    }
                },
                enabled = !isBusy,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_new_password_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Simpan Password Baru")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onSignOut,
                enabled = !isBusy,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Keluar")
            }
        }
    )
}

@Composable
fun ChangePasswordDialog(
    isBusy: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onChangePassword: (String) -> Unit
) {
    var newPassword by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ubah Password Akun") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; localError = null },
                    label = { Text("Password Baru (min. 6 karakter)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; localError = null },
                    label = { Text("Ulangi Password Baru") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                val err = localError ?: errorMessage
                if (!err.isNullOrBlank()) {
                    Text(text = err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        newPassword.length < 6 -> localError = "Password minimal 6 karakter."
                        newPassword != confirmPassword -> localError = "Konfirmasi password tidak cocok."
                        else -> onChangePassword(newPassword)
                    }
                },
                enabled = !isBusy
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, enabled = !isBusy) {
                Text("Batal")
            }
        }
    )
}
