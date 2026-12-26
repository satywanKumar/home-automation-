package `in`.sribstech.bluetoothhomeautomation

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SbsAppRobolectricTest {

    @Test
    fun verifyAppNameAndPackageName() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("SBS Bluetooth Home Automation", context.getString(R.string.app_name))
        assertEquals("in.sribstech.bluetoothhomeautomation", context.packageName)
    }
}
