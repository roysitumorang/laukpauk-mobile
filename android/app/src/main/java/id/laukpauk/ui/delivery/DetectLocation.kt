package id.laukpauk.ui.delivery

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.util.Log
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import id.laukpauk.R

/**
 * Detects the current GPS position. When location is not usable yet (no permission or location switched off) the
 * activation dialog comes first; its OK asks the permission, switches location on through the system dialog, then reads
 * the position. "Nanti" (or a refusal) answers nulls.
 *
 * [isDetecting]: past the dialog; after a rotation the answer of a system dialog still comes here.
 */
@Composable
internal fun DetectLocation(isDetecting: Boolean, onDetecting: () -> Unit, onLocation: (String?, String?) -> Unit) {
    val activity = LocalActivity.current ?: return
    val settings = rememberLauncherForActivityResult(StartIntentSenderForResult()) { activity.locate(onLocation) }
    val turnOn = { activity.turnOnLocation({ settings.launch(it) }) { activity.locate(onLocation) } }
    val permission = rememberLauncherForActivityResult(RequestMultiplePermissions()) {
        if (activity.hasLocationPermission()) turnOn() else onLocation(null, null)
    }
    if (isDetecting) {
        return
    }
    if (activity.hasLocationPermission() && activity.isLocationOn()) {
        LaunchedEffect(Unit) {
            onDetecting()
            activity.locate(onLocation)
        }
        return
    }
    AlertDialog(
        {},
        {
            TextButton({
                onDetecting()
                if (activity.hasLocationPermission()) {
                    turnOn()
                } else {
                    permission.launch(arrayOf(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION))
                }
            }) { Text(stringResource(R.string.delivery_location_activate)) }
        },
        dismissButton = {
            TextButton({ onLocation(null, null) }) { Text(stringResource(R.string.delivery_location_later)) }
        },
        title = { Text(stringResource(R.string.delivery_location_title)) },
        text = { Text(stringResource(R.string.delivery_location_message)) },
    )
}

private fun Context.hasLocationPermission() = listOf(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
    .any { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }

private fun Context.isLocationOn() = getSystemService<LocationManager>()?.let { LocationManagerCompat.isLocationEnabled(it) } == true

/**
 * Makes sure location is on (high accuracy): if it is off, [ask] gets Google Play services' "turn on location" dialog,
 * otherwise [onReady] runs.
 */
private fun Activity.turnOnLocation(ask: (IntentSenderRequest) -> Unit, onReady: () -> Unit) {
    val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10_000L).build()
    val settings = LocationSettingsRequest.Builder().addLocationRequest(request).setAlwaysShow(true).build()
    LocationServices.getSettingsClient(this).checkLocationSettings(settings)
        .addOnSuccessListener { onReady() }
        .addOnFailureListener { e ->
            try {
                if (e is ResolvableApiException) ask(IntentSenderRequest.Builder(e.resolution).build()) else onReady()
            } catch (failure: IllegalStateException) { // the screen is gone
                Log.w("DetectLocation", "location settings", failure)
                onReady()
            }
        }
}

/** Reads the position once. */
@SuppressLint("MissingPermission") // checked by hasLocationPermission
private fun Activity.locate(onLocation: (String?, String?) -> Unit) {
    if (!hasLocationPermission() || !isLocationOn()) {
        onLocation(null, null)
        return
    }
    LocationServices.getFusedLocationProviderClient(this)
        .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
        .addOnCompleteListener { task ->
            val location = if (task.isSuccessful) task.result else null
            onLocation(location?.latitude?.toString(), location?.longitude?.toString())
        }
}
