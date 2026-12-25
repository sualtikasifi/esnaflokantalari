package com.esnaflokantalari.app

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.esnaflokantalari.app.navigation.AppNavigation
import com.esnaflokantalari.app.ui.AppViewModel
import com.esnaflokantalari.app.ui.components.PrimaryButton
import com.esnaflokantalari.app.ui.components.SecondaryButton
import com.esnaflokantalari.app.ui.components.readableWidth
import com.esnaflokantalari.app.ui.sendToSupport
import com.esnaflokantalari.app.ui.theme.EsnafLokantalariTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: AppViewModel
    private lateinit var splashScreen: androidx.core.splashscreen.SplashScreen

    /** Widget'tan gelip henüz açılmamış lokanta. */
    private var requestedRestaurant by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        // En başta kurulur: bu oturumda beklenmeyen bir çökme olursa dosyaya
        // yazılır, bir sonraki açılışta ekranda gösterilir.
        CrashReport.install(this)
        val previousCrash = CrashReport.readAndClear(this)

        splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Ekran döndüğünde ya da son uygulamalardan dönüldüğünde aynı istek yinelenmez.
        if (savedInstanceState == null && intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) {
            requestedRestaurant = intent.restaurantId()
        }

        if (previousCrash != null) {
            drawBehindSystemBars()
            setContent {
                EsnafLokantalariTheme {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        CrashReportScreen(previousCrash) { startNormalContent() }
                    }
                }
            }
            return
        }

        startNormalContent()
    }

    /** Uygulamaya dönüldüğünde yer değişmiş ya da konum ayarlardan açılmış olabilir. */
    override fun onStart() {
        super.onStart()
        if (::viewModel.isInitialized) viewModel.refreshPlaceIfStale()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        requestedRestaurant = intent.restaurantId()
    }

    /** Ana ekrana dönülürken widget güncel listeyi alır (yeni eklendiyse de dolar). */
    override fun onStop() {
        super.onStop()
        if (::viewModel.isInitialized) viewModel.updateWidget()
    }

    private fun Intent.restaurantId(): String? = data?.takeIf { it.scheme == "gurme" }?.lastPathSegment

    private fun startNormalContent() {
        viewModel = ViewModelProvider(this)[AppViewModel::class.java]

        // Veri yüklenene kadar açılış ekranı kalsın; uygulama boş liste ile
        // bir an "boşmuş" gibi görünmesin.
        var contentReady = false
        splashScreen.setKeepOnScreenCondition { !contentReady }
        lifecycleScope.launch {
            viewModel.dataset.first { it != null }
            contentReady = true
        }

        // Açılış ekranı sertçe kaybolmasın: logo hafifçe büyüyüp solarak çıksın.
        splashScreen.setOnExitAnimationListener { provider ->
            // Uygulama başka bir uygulamadan açılınca sistem bu ekranı simgesiz gösterebilir;
            // core-splashscreen 1.0.1 o durumda iconView okunurken çöker.
            val icon = runCatching { provider.iconView }.getOrNull()

            AnimatorSet().apply {
                playTogether(
                    listOfNotNull(
                        ObjectAnimator.ofFloat(provider.view, View.ALPHA, 1f, 0f),
                        icon?.let { ObjectAnimator.ofFloat(it, View.SCALE_X, 1f, 1.12f) },
                        icon?.let { ObjectAnimator.ofFloat(it, View.SCALE_Y, 1f, 1.12f) },
                    ),
                )
                duration = 420L
                interpolator = AccelerateInterpolator()
                doOnEnd { provider.remove() }
                start()
            }
        }

        drawBehindSystemBars()
        setContent {
            EsnafLokantalariTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    AppNavigation(
                        viewModel,
                        requestedRestaurant = requestedRestaurant,
                        onRequestHandled = { requestedRestaurant = null },
                    )
                }
            }
        }
    }

    /**
     * Sayfalar sistem çubuklarının arkasına uzanır. Android 7'nin alt düğmeleri hep beyazdır;
     * arkadan geçen yazılarla karışmasın diye orada zemin dolu kalır.
     */
    private fun drawBehindSystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            enableEdgeToEdge()
        } else {
            enableEdgeToEdge(navigationBarStyle = SystemBarStyle.dark(Color.BLACK))
        }
    }
}

private fun AnimatorSet.doOnEnd(action: () -> Unit) {
    addListener(object : android.animation.AnimatorListenerAdapter() {
        override fun onAnimationEnd(animation: android.animation.Animator) = action()
    })
}

/** Önceki oturum beklenmedik biçimde kapandıysa bir kez gösterilir; ayrıntıyı kullanıcı isterse iletir. */
@Composable
private fun CrashReportScreen(report: String, onContinue: () -> Unit) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .readableWidth(420.dp)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Text(
            "Uygulama beklenmedik biçimde kapandı",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            "Bunun için özür dileriz. Favorilerin ve önerilerin duruyor. Hata kaydını iletirsen sorunu bulmamız " +
                "kolaylaşır; neyin gittiğini göndermeden önce görürsün.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PrimaryButton("Uygulamayı aç", onContinue, Modifier.fillMaxWidth().padding(top = 8.dp))
        SecondaryButton(
            "Hata kaydını ilet",
            { context.sendToSupport("Gurme hata kaydı", report) },
            Modifier.fillMaxWidth(),
            Icons.Rounded.Share,
        )
    }
}
