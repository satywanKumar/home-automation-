package `in`.sribstech.bluetoothhomeautomation.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import `in`.sribstech.bluetoothhomeautomation.model.BluetoothDeviceModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.sbsPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sbs_bluetooth_home_prefs"
)

/**
 * Persists the last user-selected Bluetooth device metadata using Jetpack DataStore.
 * Does NOT trigger automatic connections; used only to highlight the previous device for quick manual selection.
 */
class PreferencesManager(private val context: Context) {

    private object Keys {
        val LAST_DEVICE_NAME = stringPreferencesKey("last_device_name")
        val LAST_DEVICE_MAC = stringPreferencesKey("last_device_mac")
    }

    val lastSelectedDevice: Flow<BluetoothDeviceModel?> =
        context.sbsPreferencesDataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }
            .map { prefs ->
                val mac = prefs[Keys.LAST_DEVICE_MAC]
                val name = prefs[Keys.LAST_DEVICE_NAME].orEmpty()
                if (!mac.isNullOrBlank()) {
                    BluetoothDeviceModel(name = name, address = mac, isLastUsed = true)
                } else {
                    null
                }
            }

    suspend fun saveLastDevice(device: BluetoothDeviceModel) {
        context.sbsPreferencesDataStore.edit { prefs ->
            prefs[Keys.LAST_DEVICE_NAME] = device.name
            prefs[Keys.LAST_DEVICE_MAC] = device.address
        }
    }

    suspend fun clearLastDevice() {
        context.sbsPreferencesDataStore.edit { prefs ->
            prefs.remove(Keys.LAST_DEVICE_NAME)
            prefs.remove(Keys.LAST_DEVICE_MAC)
        }
    }
}
