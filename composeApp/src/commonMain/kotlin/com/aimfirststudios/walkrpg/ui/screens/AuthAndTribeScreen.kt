package com.aimfirststudios.walkrpg.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette

@Composable
fun AuthScreen(
    isSupabaseConfigured: Boolean,
    isBusy: Boolean,
    onSignIn: (email: String, password: String, displayName: String) -> Unit,
    onSignUp: (email: String, password: String, displayName: String) -> Unit,
    onEnterLocalSandbox: (displayName: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isSignUpMode by rememberSaveable { mutableStateOf(false) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var displayName by rememberSaveable { mutableStateOf("Rowan") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = "KINHEARTH",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold,
            color = KinhearthPalette.HearthAmber,
        )
        Text(
            text = "Walk real trails. Gather woodland relics. Raise companions & build your shared Tribe Citadel.",
            style = MaterialTheme.typography.bodyLarge,
            color = KinhearthPalette.MutedSage,
        )

        if (!isSupabaseConfigured) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = KinhearthPalette.HearthAmberDark,
                ),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Supabase Credentials Not Configured Yet",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.HearthAmber,
                    )
                    Text(
                        text = "Set SUPABASE_URL and SUPABASE_ANON_KEY in local.properties and rebuild for live cloud persistence, or launch the Local Desk Sandbox right now to test the full Phase 1 loop.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.Parchment,
                    )
                    Button(
                        onClick = { onEnterLocalSandbox(displayName) },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Start Local Desk Sandbox")
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
            shape = RoundedCornerShape(20.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SegmentedButton(
                        selected = !isSignUpMode,
                        onClick = { isSignUpMode = false },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        label = { Text("Sign In") },
                    )
                    SegmentedButton(
                        selected = isSignUpMode,
                        onClick = { isSignUpMode = true },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        label = { Text("Create Account") },
                    )
                }

                if (isSignUpMode) {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Trailblazer Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password (6+ chars)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )

                Button(
                    onClick = {
                        if (isSignUpMode) {
                            onSignUp(email, password, displayName)
                        } else {
                            onSignIn(email, password, displayName)
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (isSignUpMode) "Create Account" else "Sign In")
                }

                TextButton(
                    onClick = { isSignUpMode = !isSignUpMode },
                    enabled = !isBusy,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(
                        if (isSignUpMode) {
                            "Already have an account? Sign In"
                        } else {
                            "New to Kinhearth? Create an Account"
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun TribeOnboardingScreen(
    player: Player?,
    isBusy: Boolean,
    onCreateTribe: (String) -> Unit,
    onJoinTribe: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var tribeName by rememberSaveable { mutableStateOf("Silverpine Kin") }
    var inviteCode by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Welcome, ${player?.displayName ?: "Trailblazer"}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Found a new Tribe settlement or join family with an invite code.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KinhearthPalette.MutedSage,
                )
            }
            TextButton(onClick = onSignOut, enabled = !isBusy) {
                Text("Sign Out")
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Found a New Tribe",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.HearthAmber,
                )
                Text(
                    text = "Generates a shareable invite code and places a starter Bramble Pup Mystery Egg (2,000 steps) into your Tribe Sanctuary.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.MutedSage,
                )
                OutlinedTextField(
                    value = tribeName,
                    onValueChange = { tribeName = it },
                    label = { Text("Tribe Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = { onCreateTribe(tribeName) },
                    enabled = !isBusy && tribeName.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Found Tribe & Claim Mystery Egg")
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Join an Existing Tribe",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.MossGreen,
                )
                Text(
                    text = "Enter a Tribe invite code (e.g., KH-7F4K9M) shared by a fellow member.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.MutedSage,
                )
                OutlinedTextField(
                    value = inviteCode,
                    onValueChange = { inviteCode = it.uppercase() },
                    label = { Text("Invite Code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                    onClick = { onJoinTribe(inviteCode) },
                    enabled = !isBusy && inviteCode.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Join Tribe by Code")
                }
            }
        }
    }
}
