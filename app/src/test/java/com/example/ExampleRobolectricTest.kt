package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.Localization
import com.example.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun appNameMatchesTruckKhataAndLocalizationsLoad() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("TruckKhata", appName)

    val en = Localization.strings(AppLanguage.EN)
    val hi = Localization.strings(AppLanguage.HI)
    val gu = Localization.strings(AppLanguage.GU)
    assertTrue(en.appTagline.isNotBlank())
    assertTrue(hi.emptyTrucks.isNotBlank())
    assertTrue(gu.signInGoogle.isNotBlank())
  }
}
