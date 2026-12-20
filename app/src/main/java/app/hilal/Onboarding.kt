package app.hilal

import android.app.Activity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** First launch: pick the city, then the language. */
@Composable
fun OnboardingScreen(vm: HilalVM) {
    val act = LocalContext.current as? Activity
    var step by rememberSaveable { mutableIntStateOf(0) }
    var pickedCity by rememberSaveable { mutableIntStateOf(vm.cityIndex) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
    ) {
        if (step == 0) {
            Text(stringResource(R.string.onb_city_title), fontSize = 24.sp, color = Color.White)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.onb_city_sub), fontSize = 14.sp, color = Color.White.copy(alpha = 0.6f))
            Spacer(Modifier.height(16.dp))
            LazyColumn(Modifier.weight(1f), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                itemsIndexed(CITIES) { i, c ->
                    SelectRow(c.display, selected = i == pickedCity) { pickedCity = i }
                }
            }
            Spacer(Modifier.height(12.dp))
            GlassPill(stringResource(R.string.continue_label), Modifier.fillMaxWidth()) {
                vm.selectCity(pickedCity)
                step = 1
            }
        } else {
            Text(stringResource(R.string.onb_lang_title), fontSize = 24.sp, color = Color.White)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.onb_lang_sub), fontSize = 14.sp, color = Color.White.copy(alpha = 0.6f))
            Spacer(Modifier.height(16.dp))
            Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                Lang.OPTIONS.forEach { (code, name) ->
                    SelectRow(name, selected = vm.lang == code) {
                        if (vm.lang != code) {
                            // Switching language recreates the activity so every string updates.
                            vm.setLanguage(code)
                            act?.recreate()
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            GlassPill(stringResource(R.string.start), Modifier.fillMaxWidth()) { vm.finishSetup() }
            Spacer(Modifier.height(10.dp))
            GlassPill(stringResource(R.string.back), Modifier.fillMaxWidth()) { step = 0 }
        }
    }
}
