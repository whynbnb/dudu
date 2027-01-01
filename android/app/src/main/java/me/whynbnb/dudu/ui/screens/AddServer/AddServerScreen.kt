package me.whynbnb.dudu.ui.screens.AddServer

import me.whynbnb.dudu.service.HostShortcutManager
import me.whynbnb.dudu.service.clipboard.ClipboardAutoClear
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.whynbnb.dudu.R
import me.whynbnb.dudu.data.repository.ClipboardHistoryRepository
import me.whynbnb.dudu.data.repository.HostColorTag
import me.whynbnb.dudu.model.AuthMethod
import me.whynbnb.dudu.model.HostProfile
import me.whynbnb.dudu.model.MultiplexerOpenMode
import me.whynbnb.dudu.model.MultiplexerType
import me.whynbnb.dudu.model.canServeAsJumpHostFor
import me.whynbnb.dudu.model.wouldCycleAsJumpHostFor
import me.whynbnb.dudu.model.Transport
import me.whynbnb.dudu.plugin.api.MultiplexerProvider
import me.whynbnb.dudu.plugin.api.TransportProvider
import me.whynbnb.dudu.service.tailnet.looksLikeTailnetHost
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduIcon
import me.whynbnb.dudu.ui.components.DuduIconButton
import me.whynbnb.dudu.ui.components.DuduSegmentedControl
import me.whynbnb.dudu.ui.components.DuduSectionHeader
import me.whynbnb.dudu.ui.components.DuduSwitch
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.components.DuduTextField
import me.whynbnb.dudu.ui.screens.Settings.TailnetSignInPrompt
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduTypography
import me.whynbnb.dudu.ui.theme.hostColorTagColor

@Composable
fun AddServerScreen(
    vm: AddServerViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isJumpServer: Boolean = false,
    onSaved: (Long) -> Unit = { onBack() },
    onAddJumpServer: () -> Unit = {},
) {
    val form by vm.form.collectAsStateWithLifecycle()
    val testState by vm.testState.collectAsStateWithLifecycle()
    val keys by vm.keys.collectAsStateWithLifecycle()
    val jumpHostCandidates by vm.jumpHostCandidates.collectAsStateWithLifecycle()
    val groupNames by vm.groupNames.collectAsStateWithLifecycle()
    val colors = DuduColors.current
    val typography = DuduTypography.current

    val scrollState = rememberScrollState()
    val context = LocalContext.current
    var showAdditionalSettings by rememberSaveable { mutableStateOf(false) }
    var showPairingScanner by remember { mutableStateOf(false) }
    val transportProviders by vm.transportProviders.collectAsStateWithLifecycle()
    val multiplexerProviders by vm.multiplexerProviders.collectAsStateWithLifecycle()
    val pluginTransport = vm.transportProvider(form)
    val isPluginTransport = form.transport == Transport.Plugin

    LaunchedEffect(vm) {
        vm.errorMessage.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    val pairing = pluginTransport?.hostForm?.pairing
    if (showPairingScanner && pairing != null) {
        QrCodeScanner(
            title = pairing.title,
            hint = pairing.hint,
            onResult = { code ->
                showPairingScanner = false
                if (!vm.applyPairingCode(code)) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.add_server_pairing_invalid, pluginTransport?.displayName.orEmpty()),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            },
            onClose = { showPairingScanner = false },
        )
        return
    }
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.background)
                .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = androidx.compose.ui.Alignment.TopCenter,
        ) {
            Row(
                modifier =
                    Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(end = 12.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                DuduIconButton(
                    icon = DuduIcon.Back,
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onBack,
                )
                DuduText(
                    text =
                        when {
                            form.id != null -> stringResource(R.string.add_server_title_edit)
                            isJumpServer -> stringResource(R.string.add_server_title_jump)
                            else -> stringResource(R.string.add_server_title_new)
                        },
                    style = typography.headline,
                    modifier = Modifier.padding(start = 2.dp),
                )
            }
        }
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .align(androidx.compose.ui.Alignment.CenterHorizontally)
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
        SectionHeader(stringResource(R.string.section_connection))
        DuduTextField(
            value = form.name,
            onValueChange = vm::updateName,
            label = stringResource(R.string.field_name),
            placeholder = stringResource(R.string.add_server_name_placeholder),
            singleLine = true,
            autoFocus = false,
            modifier = Modifier.fillMaxWidth(),
        )
        DuduTextField(
            value = form.host,
            onValueChange = vm::updateHost,
            label = pluginTransport?.hostForm?.addressLabel ?: stringResource(R.string.field_host),
            placeholder = pluginTransport?.hostForm?.addressPlaceholder ?: "192.168.1.10",
            singleLine = true,
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                ),
            autoFocus = false,
            modifier = Modifier.fillMaxWidth(),
        )
        if (!isPluginTransport) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DuduTextField(
                    value = form.port,
                    onValueChange = vm::updatePort,
                    label = stringResource(R.string.field_port),
                    singleLine = true,
                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            capitalization = KeyboardCapitalization.None,
                            autoCorrectEnabled = false,
                        ),
                    autoFocus = false,
                    modifier = Modifier.weight(0.3f),
                )
                DuduTextField(
                    value = form.username,
                    onValueChange = vm::updateUsername,
                    label = stringResource(R.string.field_username),
                    placeholder = "root",
                    singleLine = true,
                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                            capitalization = KeyboardCapitalization.None,
                            autoCorrectEnabled = false,
                        ),
                    autoFocus = false,
                    modifier = Modifier.weight(0.7f),
                )
            }
        }

        SectionDivider()

        SectionHeader(stringResource(R.string.section_transport))
        val transportChoices =
            listOf(
                TransportChoice(Transport.SSH, null, "ssh"),
                TransportChoice(Transport.TailscaleSSH, null, "tailscale"),
                TransportChoice(Transport.Mosh, null, "mosh"),
            ) + transportProviders.map { TransportChoice(Transport.Plugin, it.id, it.displayName.lowercase()) }
        val selectedChoice =
            transportChoices.firstOrNull { it.transport == form.transport && it.transportId == form.transportId }
                ?: TransportChoice(form.transport, form.transportId, form.transportId ?: form.transport.name)
        DuduSegmentedControl(
            options = transportChoices,
            labels = transportChoices.associateWith { it.label },
            selected = selectedChoice,
            onSelect = { choice ->
                if (choice.transportId != null) vm.selectPluginTransport(choice.transportId) else vm.updateTransport(choice.transport)
            },
        )
        if (form.transport == Transport.TailscaleSSH) {
            DuduText(
                stringResource(R.string.add_server_tailscale_hint),
                style = typography.bodySmall,
                color = colors.textMuted,
            )
        }

        if (isPluginTransport) {
            PluginTransportSection(
                provider = pluginTransport,
                transportId = form.transportId,
                address = form.host,
                onScan = { showPairingScanner = true },
            )
        }
        TailnetSignInPrompt(enabled = form.transport == Transport.TailscaleSSH || looksLikeTailnetHost(form.host))

        SectionDivider()

        if (!isPluginTransport) {
            SectionHeader(stringResource(R.string.section_authentication))
            val authOptions =
                when (form.transport) {
                    Transport.TailscaleSSH ->
                        listOf(AuthMethod.Password, AuthMethod.Key, AuthMethod.None)
                    else -> listOf(AuthMethod.Password, AuthMethod.Key)
                }
            if (form.authMethod == AuthMethod.None && form.transport != Transport.TailscaleSSH) {
                androidx.compose.runtime.SideEffect { vm.updateAuthMethod(AuthMethod.Password) }
            }
            val segmentSelected =
                if (form.authMethod == AuthMethod.KeyWithPassphrase) AuthMethod.Key else form.authMethod
            DuduSegmentedControl(
                options = authOptions,
                labels =
                    mapOf(
                        AuthMethod.Password to stringResource(R.string.auth_password),
                        AuthMethod.Key to stringResource(R.string.auth_ssh_key),
                        AuthMethod.None to stringResource(R.string.auth_none),
                    ),
                selected = segmentSelected,
                onSelect = vm::updateAuthMethod,
            )

            when (form.authMethod) {
                AuthMethod.Password -> {
                    DuduTextField(
                        value = form.password,
                        onValueChange = vm::updatePassword,
                        label = stringResource(R.string.field_password),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        autoFocus = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                AuthMethod.Key,
                AuthMethod.KeyWithPassphrase -> {
                    KeyAuthSection(
                        form = form,
                        keys = keys,
                        onGenerate = { vm.generateKey(form.name) },
                        onSelectKey = { vm.selectStoredKey(it) },
                        onCopyPublicKey = {
                            if (form.publicKeyOpenSsh.isBlank()) {
                                Toast.makeText(context, context.getString(R.string.add_server_no_public_key), Toast.LENGTH_SHORT)
                                    .show()
                            } else {
                                ClipboardAutoClear.setPrimaryClip(
                                    context,
                                    context.getString(R.string.add_server_clipboard_label),
                                    form.publicKeyOpenSsh,
                                )
                                ClipboardHistoryRepository.getInstance(context).record(form.publicKeyOpenSsh)
                                Toast.makeText(context, context.getString(R.string.add_server_public_key_copied), Toast.LENGTH_SHORT).show()
                            }
                        },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        DuduSwitch(
                            checked = form.authMethod == AuthMethod.KeyWithPassphrase,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    vm.updateAuthMethod(AuthMethod.KeyWithPassphrase)
                                } else {
                                    vm.updateAuthMethod(AuthMethod.Key)
                                    vm.updateKeyPassphrase("")
                                }
                            },
                        )
                        DuduText(stringResource(R.string.add_server_set_passphrase), style = typography.label)
                    }
                    if (form.authMethod == AuthMethod.KeyWithPassphrase) {
                        DuduTextField(
                            value = form.keyPassphrase,
                            onValueChange = vm::updateKeyPassphrase,
                            label = stringResource(R.string.field_passphrase),
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            autoFocus = false,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                AuthMethod.None -> {
                    DuduText(
                        stringResource(R.string.add_server_ssh_key_only_hint),
                        style = typography.bodySmall,
                        color = colors.textMuted,
                    )
                }
            }

            SectionDivider()
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            DuduButton(
                onClick = { showAdditionalSettings = !showAdditionalSettings },
                variant = DuduButtonVariant.Ghost,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            ) {
                DuduText(
                    stringResource(R.string.add_server_additional_settings),
                    style = typography.label,
                    color = colors.accent,
                )
            }
        }
        if (showAdditionalSettings) {
            GroupSection(
                groupName = form.groupName,
                existingGroups = groupNames,
                onGroupNameChange = vm::updateGroupName,
            )
            SectionDivider()
            if (form.transport.supportsJumpHost && !isJumpServer) {
                JumpHostSection(
                    selectedId = form.jumpHostId,
                    candidates =
                        jumpHostCandidates.filter {
                            (it.canServeAsJumpHostFor(form.id) &&
                                !it.wouldCycleAsJumpHostFor(form.id, jumpHostCandidates)) ||
                                it.id == form.jumpHostId
                        },
                    onSelect = vm::updateJumpHost,
                    onAddJumpServer = onAddJumpServer,
                )
                SectionDivider()
            }
            if (!isPluginTransport) {
                PortForwardSection(
                    forwards = form.portForwards,
                    onSave = vm::savePortForward,
                    onRemove = vm::removePortForward,
                )
                SectionDivider()
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                DuduText(stringResource(R.string.add_server_require_biometric), style = typography.label)
                DuduSwitch(
                    checked = form.requireAuthOnConnect,
                    onCheckedChange = vm::updateRequireAuthOnConnect,
                )
            }
            SectionDivider()
            HostStyleSection(
                colorTag = form.hostColorTag,
                production = form.production,
                onColorTagChange = vm::updateHostColorTag,
                onProductionChange = vm::updateHostProduction,
            )
            SectionDivider()
            if (!isPluginTransport) {
                MultiplexerSection(
                    providers = multiplexerProviders,
                    selected = form.multiplexer,
                    openMode = form.multiplexerOpenMode,
                    onSelect = vm::updateMultiplexer,
                    onOpenModeChange = vm::updateMultiplexerOpenMode,
                )
                SectionDivider()
            }
            if (!isPluginTransport) {
                EnvironmentVariablesSection(
                    value = form.environmentVariables,
                    onChange = vm::updateEnvironmentVariables,
                )
                SectionDivider()
                PostConnectActionSection(
                    command = form.postConnectCommand,
                    onCommandChange = vm::updatePostConnectCommand,
                )
                SectionDivider()
            }
        }

        val canTest =
            if (isPluginTransport) {
                pluginTransport?.normalizeAddress(form.host) != null
            } else {
                form.host.isNotBlank() && form.username.isNotBlank()
            }
        if (testState.status == ConnectionTestStatus.Error && testState.message != null) {
            DuduText(testState.message ?: "", style = typography.bodySmall, color = colors.error)
        }
        if (isPluginTransport && testState.status == ConnectionTestStatus.Success && testState.message != null) {
            DuduText(testState.message ?: "", style = typography.bodySmall, color = colors.textMuted)
        }
        val canSave = form.canSave(pluginTransport)
        val existingHostId = form.id
        if (existingHostId != null) {
            DuduButton(
                onClick = {
                    if (!HostShortcutManager.canPin(context)) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.add_server_shortcut_unsupported),
                            Toast.LENGTH_SHORT,
                        ).show()
                    } else {
                        val pinned =
                            HostShortcutManager.pinHost(
                                context,
                                existingHostId,
                                form.name.ifBlank { form.host },
                            )
                        Toast.makeText(
                            context,
                            context.getString(
                                if (pinned) R.string.add_server_shortcut_requested
                                else R.string.add_server_shortcut_failed
                            ),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                variant = DuduButtonVariant.Outlined,
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
            ) {
                DuduText(
                    stringResource(R.string.add_server_shortcut),
                    style = typography.label,
                    color = colors.accent,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DuduButton(
                onClick = vm::testConnection,
                enabled = canTest,
                variant = DuduButtonVariant.Outlined,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            ) {
                val label =
                    when (testState.status) {
                        ConnectionTestStatus.Idle -> stringResource(R.string.add_server_test_idle)
                        ConnectionTestStatus.Running -> stringResource(R.string.add_server_test_running)
                        ConnectionTestStatus.Success -> stringResource(R.string.add_server_test_success)
                        ConnectionTestStatus.Error -> stringResource(R.string.add_server_test_error)
                    }
                DuduText(label, style = typography.label, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            DuduButton(
                onClick = { vm.save(onSaved) },
                enabled = canSave,
                variant = DuduButtonVariant.Filled,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            ) {
                DuduText(
                    stringResource(R.string.action_save),
                    style = typography.label,
                    color = if (canSave) colors.onAccent else colors.disabledText,
                )
            }
        }
        }
    }
}

@Composable
private fun GroupSection(
    groupName: String,
    existingGroups: List<String>,
    onGroupNameChange: (String) -> Unit,
) {
    val typography = DuduTypography.current
    val colors = DuduColors.current
    DuduTextField(
        value = groupName,
        onValueChange = onGroupNameChange,
        label = stringResource(R.string.field_group),
        placeholder = stringResource(R.string.add_server_group_placeholder),
        singleLine = true,
        autoFocus = false,
        modifier = Modifier.fillMaxWidth(),
    )
    if (existingGroups.isNotEmpty()) {
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            existingGroups.forEach { group ->
                val selected = groupName.trim() == group
                DuduButton(
                    onClick = { onGroupNameChange(if (selected) "" else group) },
                    variant = if (selected) DuduButtonVariant.Filled else DuduButtonVariant.Outlined,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    DuduText(
                        group,
                        style = typography.labelSmall,
                        color = if (selected) colors.onAccent else colors.accent,
                    )
                }
            }
        }
    }
}

private data class TransportChoice(
    val transport: Transport,
    val transportId: String?,
    val label: String,
)

@Composable
private fun PluginTransportSection(
    provider: TransportProvider?,
    transportId: String?,
    address: String,
    onScan: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    if (provider == null) {
        DuduText(
            stringResource(R.string.add_server_transport_unavailable, transportId.orEmpty()),
            style = typography.bodySmall,
            color = colors.error,
        )
        return
    }
    provider.hostForm.description?.let { description ->
        DuduText(description, style = typography.bodySmall, color = colors.textMuted)
    }
    if (provider.hostForm.pairing != null) {
        DuduButton(
            onClick = onScan,
            variant = DuduButtonVariant.Outlined,
            bracketed = true,
            borderColor = colors.accent,
            modifier = Modifier.fillMaxWidth(),
        ) {
            DuduText(
                if (address.isBlank()) stringResource(R.string.add_server_scan_pairing) else stringResource(R.string.add_server_scan_again),
                style = typography.label,
                color = colors.accent,
            )
        }
    }
    if (address.isNotBlank()) {
        val normalized = provider.normalizeAddress(address)
        DuduText(
            normalized?.let { stringResource(R.string.add_server_connects_to, it) }
                ?: stringResource(R.string.add_server_invalid_address, provider.displayName),
            style = typography.bodySmall,
            color = if (normalized == null) colors.error else colors.textMuted,
        )
    }
}

@Composable
private fun SectionDivider() {
    Spacer(modifier = Modifier.height(4.dp))
}

@Composable
internal fun SectionHeader(label: String) {
    DuduSectionHeader(label)
}

@Composable
private fun KeyAuthSection(
    form: AddServerForm,
    keys: List<me.whynbnb.dudu.model.SshKey>,
    onGenerate: () -> Unit,
    onSelectKey: (Long?) -> Unit,
    onCopyPublicKey: () -> Unit,
) {
    val typography = DuduTypography.current
    val colors = DuduColors.current
    val selectedKey = keys.firstOrNull { it.id == form.keyId }
    var pickerExpanded by remember { mutableStateOf(false) }

    if (selectedKey != null) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            DuduText("● ", style = typography.body, color = colors.accent)
            DuduText(selectedKey.name, style = typography.body, color = colors.textPrimary)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DuduButton(
                onClick = onCopyPublicKey,
                variant = DuduButtonVariant.Outlined,
                bracketed = true,
                borderColor = colors.accent,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f),
            ) {
                DuduText(stringResource(R.string.add_server_copy_public_key), style = typography.labelSmall, color = colors.accent)
            }
            DuduButton(
                onClick = onGenerate,
                variant = DuduButtonVariant.Outlined,
                bracketed = true,
                modifier = Modifier.weight(1f),
            ) {
                DuduText(stringResource(R.string.add_server_new_key), style = typography.label)
            }
        }
    } else {
        DuduText(
            stringResource(R.string.add_server_generate_key_hint),
            style = typography.bodySmall,
            color = colors.textMuted,
        )
        DuduButton(
            onClick = onGenerate,
            variant = DuduButtonVariant.Outlined,
            bracketed = true,
            modifier = Modifier.fillMaxWidth(),
        ) {
            DuduText(stringResource(R.string.add_server_generate_key), style = typography.label)
        }
    }

    if (keys.isNotEmpty()) {
        DuduButton(
            onClick = { pickerExpanded = !pickerExpanded },
            variant = DuduButtonVariant.Ghost,
            bracketed = true,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        ) {
            DuduText(
                text =
                    if (selectedKey != null) {
                        stringResource(R.string.add_server_change_key)
                    } else {
                        stringResource(R.string.add_server_use_existing_key)
                    },
                style = typography.labelSmall,
                color = colors.accent,
            )
        }
        if (pickerExpanded) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                keys.forEach { key ->
                    val isSelected = key.id == form.keyId
                    Row(
                        modifier =
                            Modifier.fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .clickable {
                                    onSelectKey(key.id)
                                    pickerExpanded = false
                                }
                                .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        DuduText(
                            text = (if (isSelected) "● " else "  ") + key.name,
                            style = typography.body,
                            color = if (isSelected) colors.accent else colors.textPrimary,
                        )
                        DuduText(
                            key.algorithm,
                            style = typography.bodySmall,
                            color = colors.textMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JumpHostSection(
    selectedId: Long?,
    candidates: List<HostProfile>,
    onSelect: (Long?) -> Unit,
    onAddJumpServer: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current

    SectionHeader(stringResource(R.string.section_connect_via))
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        JumpHostOption(
            label = stringResource(R.string.add_server_jump_direct),
            detail = "",
            isSelected = selectedId == null,
            onClick = { onSelect(null) },
        )
        candidates.forEach { host ->
            JumpHostOption(
                label = host.name,
                detail = "${host.username}@${host.host}",
                isSelected = host.id == selectedId,
                onClick = { onSelect(host.id) },
            )
        }
    }
    if (selectedId != null && candidates.none { it.id == selectedId }) {
        DuduText(
            stringResource(R.string.add_server_jump_unavailable),
            style = typography.bodySmall,
            color = colors.error,
        )
    }
    DuduButton(
        onClick = onAddJumpServer,
        variant = DuduButtonVariant.Ghost,
        bracketed = true,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    ) {
        DuduText(stringResource(R.string.add_server_jump_new), style = typography.labelSmall, color = colors.accent)
    }
}

@Composable
private fun JumpHostOption(label: String, detail: String, isSelected: Boolean, onClick: () -> Unit) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .heightIn(min = 44.dp)
                .clickable(onClick = onClick)
                .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        DuduText(
            text = (if (isSelected) "● " else "○ ") + label,
            style = typography.body,
            color = if (isSelected) colors.accent else colors.textPrimary,
        )
        DuduText(detail, style = typography.bodySmall, color = colors.textMuted)
    }
}

// "" stands in for no multiplexer: the segmented control needs non-null options.
private const val MULTIPLEXER_OFF = ""

@Composable
private fun MultiplexerSection(
    providers: List<MultiplexerProvider>,
    selected: MultiplexerType?,
    openMode: MultiplexerOpenMode,
    onSelect: (MultiplexerType?) -> Unit,
    onOpenModeChange: (MultiplexerOpenMode) -> Unit,
) {
    SectionHeader(stringResource(R.string.section_session_persistence))
    // A saved id whose plugin isn't loaded stays visible, disabled, instead of reading as off.
    val missing = selected?.id?.takeIf { id -> providers.none { it.id == id } }
    val options = listOf(MULTIPLEXER_OFF) + providers.map { it.id } + listOfNotNull(missing)
    val labels =
        mapOf(MULTIPLEXER_OFF to stringResource(R.string.label_off)) +
            providers.associate { it.id to it.id } +
            listOfNotNull(missing).associateWith { stringResource(R.string.add_server_multiplexer_missing, it) }
    DuduSegmentedControl(
        options = options,
        labels = labels,
        selected = selected?.id ?: MULTIPLEXER_OFF,
        onSelect = { id -> onSelect(id.takeIf { it != MULTIPLEXER_OFF }?.let(::MultiplexerType)) },
        disabledOptions = setOfNotNull(missing),
    )
    if (selected != null && missing == null) {
        DuduText(
            stringResource(R.string.add_server_multiplexer_open_mode),
            style = DuduTypography.current.label,
        )
        val modeLabels =
            mapOf(
                MultiplexerOpenMode.Reuse to stringResource(R.string.multiplexer_open_mode_reuse),
                MultiplexerOpenMode.New to stringResource(R.string.multiplexer_open_mode_new),
            )
        DuduSegmentedControl(
            options = MultiplexerOpenMode.entries,
            labels = modeLabels,
            selected = openMode,
            onSelect = onOpenModeChange,
        )
    }
}

@Composable
private fun HostStyleSection(
    colorTag: HostColorTag,
    production: Boolean,
    onColorTagChange: (HostColorTag) -> Unit,
    onProductionChange: (Boolean) -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    DuduText(stringResource(R.string.add_server_host_style), style = typography.label)
    DuduText(
        stringResource(R.string.add_server_host_color),
        style = typography.labelSmall,
        color = colors.textMuted,
    )
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        HostColorTag.entries.forEach { tag ->
            val selected = tag == colorTag
            DuduButton(
                onClick = { onColorTagChange(tag) },
                variant =
                    if (selected) DuduButtonVariant.Filled else DuduButtonVariant.Outlined,
                bracketed = true,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
            ) {
                Row(
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier =
                            Modifier.size(10.dp)
                                .clip(CircleShape)
                                .background(hostColorTagColor(tag, colors))
                    )
                    DuduText(
                        text = hostColorTagLabel(tag),
                        style = typography.labelSmall,
                        color = if (selected) colors.onAccent else colors.textSecondary,
                    )
                }
            }
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        DuduText(stringResource(R.string.add_server_production), style = typography.label)
        DuduSwitch(checked = production, onCheckedChange = onProductionChange)
    }
    DuduText(
        stringResource(R.string.add_server_production_hint),
        style = typography.bodySmall,
        color = colors.textMuted,
    )
}

@Composable
private fun hostColorTagLabel(tag: HostColorTag): String =
    stringResource(
        when (tag) {
            HostColorTag.None -> R.string.host_color_none
            HostColorTag.Red -> R.string.host_color_red
            HostColorTag.Orange -> R.string.host_color_orange
            HostColorTag.Yellow -> R.string.host_color_yellow
            HostColorTag.Green -> R.string.host_color_green
            HostColorTag.Blue -> R.string.host_color_blue
            HostColorTag.Purple -> R.string.host_color_purple
        }
    )

@Composable
private fun EnvironmentVariablesSection(value: String, onChange: (String) -> Unit) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    DuduText(stringResource(R.string.add_server_env_vars), style = typography.label)
    DuduTextField(
        value = value,
        onValueChange = onChange,
        label = "",
        placeholder = stringResource(R.string.add_server_env_vars_placeholder),
        showLabel = false,
        singleLine = false,
        autoFocus = false,
        modifier = Modifier.fillMaxWidth(),
    )
    DuduText(
        stringResource(R.string.add_server_env_vars_hint),
        style = typography.bodySmall,
        color = colors.textMuted,
    )
}

@Composable
private fun PostConnectActionSection(command: String, onCommandChange: (String) -> Unit) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    DuduText(stringResource(R.string.add_server_autorun), style = typography.label)
    DuduTextField(
        value = command,
        onValueChange = onCommandChange,
        label = "",
        placeholder = stringResource(R.string.add_server_autorun_placeholder),
        showLabel = false,
        singleLine = true,
        autoFocus = false,
        modifier = Modifier.fillMaxWidth(),
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        DuduButton(
            onClick = { onCommandChange("") },
            enabled = command.isNotBlank(),
            variant = DuduButtonVariant.Ghost,
            bracketed = true,
            borderColor = colors.textMuted,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        ) {
            DuduText(stringResource(R.string.action_clear), style = typography.labelSmall, color = colors.textMuted)
        }
    }
}
