package org.anne.zombideck.settings.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.anne.zombideck.R

@Composable
fun SettingsSwitchComp(
    @DrawableRes icon: Int? = null,
    @StringRes iconDesc: Int? = null,
    name: String,
    @StringRes summary: Int? = null,
    testTag: String? = null,
    checked: Boolean,
    displaySeparator: Boolean = true,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
            .testTag(testTag ?: name)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = { onClick() },
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (icon != null && iconDesc != null) {
                        Icon(
                            painterResource(id = icon),
                            contentDescription = stringResource(id = iconDesc),
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = name,
                        modifier = Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Start,
                    )
                }
                if (summary != null) {
                    Text(
                        text = stringResource(id = summary),
                        modifier = Modifier.width(250.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            Switch(
                checked = checked,
                // The whole row is the toggle.
                onCheckedChange = null,
                modifier = Modifier.minimumInteractiveComponentSize(),
            )
        }
        if (displaySeparator) {
            HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Preview
@Composable
fun SettingsSwitchCompWithIconPreview() {
    SettingsSwitchComp(
        icon = android.R.drawable.ic_menu_camera,
        iconDesc = android.R.string.ok,
        name = stringResource(android.R.string.cancel),
        checked = true,
        onClick = {},
    )
}

@Preview
@Composable
fun SettingsSwitchCompPreview() {
    SettingsSwitchComp(
        name = stringResource(R.string.cards_range, 1, 18),
        summary = R.string.easy_cards_summary,
        checked = true,
        onClick = {},
    )
}

@Preview
@Composable
fun SettingsSwitchCompWOSeparatorAndSummaryPreview() {
    SettingsGroup(name = R.string.expansions) {
        SettingsSwitchComp(
            name = stringResource(R.string.fort_hendrix),
            checked = true,
            displaySeparator = false,
            onClick = {},
        )
        SettingsSwitchComp(
            name = stringResource(R.string.danny_trejo),
            checked = false,
            displaySeparator = false,
            onClick = {},
        )
    }
}