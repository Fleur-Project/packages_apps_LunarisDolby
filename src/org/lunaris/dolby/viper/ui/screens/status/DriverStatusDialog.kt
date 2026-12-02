@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.lunaris.dolby.viper.ui.screens.status

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.lunaris.dolby.R
import org.lunaris.dolby.ui.components.ExpressiveErrorState
import org.lunaris.dolby.viper.ui.components.DialogCard
import org.lunaris.dolby.viper.ui.components.ExpressiveViperDialog
import org.lunaris.dolby.viper.ui.components.IndicatorInfoRow
import org.lunaris.dolby.viper.ui.components.InfoRow
import org.lunaris.dolby.viper.ui.components.RowDivider
import org.lunaris.dolby.viper.ui.screens.main.DriverStatus

@Composable
fun DriverStatusDialog(
    driverStatus: DriverStatus,
    onDismiss: () -> Unit,
) {
    ExpressiveViperDialog(
        title = stringResource(R.string.menu_driver_status),
        icon = Icons.Rounded.Info,
        onDismiss = onDismiss,
    ) {
        if (!driverStatus.installed) {
            ExpressiveErrorState(message = stringResource(R.string.driver_not_found))
        } else {
            DialogCard {
                IndicatorInfoRow(
                    label = stringResource(R.string.driver_streaming),
                    indicatorColor = if (driverStatus.streaming) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline
                    },
                )
                RowDivider()
                InfoRow(
                    label = stringResource(R.string.driver_version_code),
                    value = driverStatus.versionCode.toString(),
                )
                RowDivider()
                InfoRow(
                    label = stringResource(R.string.driver_version_name),
                    value = driverStatus.versionName,
                )
                RowDivider()
                InfoRow(
                    label = stringResource(R.string.driver_architecture),
                    value = driverStatus.architecture,
                )
                RowDivider()
                InfoRow(
                    label = stringResource(R.string.driver_streaming),
                    value =
                        if (driverStatus.streaming) {
                            stringResource(R.string.status_active)
                        } else {
                            stringResource(R.string.status_inactive)
                        },
                )
                RowDivider()
                InfoRow(
                    label = stringResource(R.string.driver_sampling_rate),
                    value =
                        if (driverStatus.samplingRate > 0) {
                            "${driverStatus.samplingRate} Hz"
                        } else {
                            stringResource(R.string.status_unknown)
                        },
                )
            }
        }
    }
}
