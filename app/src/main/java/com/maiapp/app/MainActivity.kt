package com.maiapp.app

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AColor
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val vm: MainVM by viewModels()

    private val notifLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    /** Chiede il permesso per le notifiche (Android 13+) solo se serve. */
    private fun requestNotif() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onResume() {
        super.onResume()
        AppState.foreground = true
        vm.syncFromStorage() // ricarica: il timer a app chiusa puo' aver completato un'abitudine
        vm.refreshRewards() // i giorni senza cedere maturano a fine giornata
    }

    override fun onPause() {
        AppState.foreground = false
        super.onPause()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Reminders.createChannel(this)
        Reminders.rescheduleAll(this)
        setContent {
            val italian = when (vm.lang) {
                1 -> true
                2 -> false
                else -> Locale.getDefault().language == "it"
            }
            // Icone della barra di stato/navigazione leggibili nel tema scelto nell'app.
            SideEffect {
                val style = if (vm.dark) {
                    SystemBarStyle.dark(AColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AColor.TRANSPARENT, AColor.TRANSPARENT)
                }
                this@MainActivity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            val pal = buildPalette(vm.dark, vm.accentId, vm.customAccent, if (vm.dark) vm.bgDark else vm.bgLight)
            MaiTheme(pal, italian) { Root(vm) { requestNotif() } }
        }
    }
}

@Composable
private fun Root(vm: MainVM, requestNotif: () -> Unit) {
    val pal = LocalPal.current
    LaunchedEffect(vm.introDone) { if (vm.introDone && vm.notif) requestNotif() }
    val bg by animateColorAsState(if (vm.introDone) pal.bg else Color.Black, tween(400), label = "bg")
    Box(Modifier.fillMaxSize().background(bg)) {
        if (!vm.introDone) {
            Intro { vm.introDone = true }
        } else {
            // L'app vera viene composta solo dopo l'intro, cosi' le sue animazioni partono ora.
            var shown by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { shown = true }
            AnimatedVisibility(shown, enter = fadeIn(tween(400))) { MainScreen(vm, requestNotif) }
        }
    }
}

@Composable
private fun Intro(onDone: () -> Unit) {
    val a1 = remember { Animatable(0f) }
    val a2 = remember { Animatable(0f) }
    val sc = remember { Animatable(0.92f) }
    val out = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        a1.animateTo(1f, tween(500))
        coroutineScope {
            launch { a2.animateTo(1f, tween(650)) }
            launch { sc.animateTo(1f, tween(650)) }
        }
        delay(900)
        out.animateTo(0f, tween(400))
        onDone()
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDone() },
        contentAlignment = Alignment.Center
    ) {
        Column(Modifier.alpha(out.value), horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.material3.Text(
                l("An app by", "Un'app di"),
                color = Color.White.copy(alpha = 0.75f * a1.value),
                fontSize = 14.sp,
                letterSpacing = 3.sp
            )
            Box(Modifier.height(10.dp))
            androidx.compose.material3.Text(
                DEV_NAME,
                color = Color.White.copy(alpha = a2.value),
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.scale(sc.value)
            )
        }
    }
}

@Composable
private fun MainScreen(vm: MainVM, requestNotif: () -> Unit) {
    val pal = LocalPal.current
    val swoosh = CubicBezierEasing(0.2f, 0.9f, 0.2f, 1f)

    BackHandler(enabled = vm.editorOpen || vm.tab != 0) {
        if (vm.editorOpen) vm.closeEditor() else vm.tab = 0
    }
    // Avviso a schermo quando si guadagna un gettone premio
    val earned = remember { mutableIntStateOf(1) }
    LaunchedEffect(vm.rewardEvent) {
        if (vm.rewardEvent > 0) {
            earned.intValue = vm.rewardEvent
            delay(3000)
            vm.rewardEvent = 0
        }
    }
    // Fa avanzare il timer e lo chiude quando arriva a zero.
    LaunchedEffect(vm.timerRunning) {
        while (vm.timerRunning) {
            vm.timerCheck()
            delay(250)
        }
    }

    Box(Modifier.fillMaxSize().background(pal.bg)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth().statusBarsPadding()) {
                AnimatedContent(
                    targetState = vm.tab,
                    transitionSpec = {
                        val dir = if (targetState > initialState) 1 else -1
                        (slideInHorizontally(tween(430, easing = swoosh)) { w -> w * dir } + fadeIn(tween(240))) togetherWith
                            (slideOutHorizontally(tween(430, easing = swoosh)) { w -> -w * dir / 3 } + fadeOut(tween(200)))
                    },
                    label = "tabs"
                ) { t ->
                    when (t) {
                        0 -> HomeScreen(vm)
                        1 -> StatsScreen(vm)
                        2 -> StoreScreen(vm)
                        else -> SettingsScreen(vm, requestNotif)
                    }
                }
                if (vm.tab == 0) {
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 20.dp, bottom = 16.dp)
                            .size(56.dp)
                            .shadow(6.dp, CircleShape, clip = false)
                            .clip(CircleShape)
                            .background(pal.accent)
                            .clickable { vm.openEditor(null) },
                        contentAlignment = Alignment.Center
                    ) { AppIcon(Ic.Plus, pal.onAccent, 30.dp, 2.4f) }
                }
            }
            BottomBar(vm)
        }

        AnimatedVisibility(
            visible = vm.editorOpen,
            enter = slideInVertically(tween(350, easing = swoosh)) { h -> h } + fadeIn(tween(250)),
            exit = slideOutVertically(tween(300)) { h -> h } + fadeOut(tween(200))
        ) { EditorScreen(vm) }

        AnimatedVisibility(
            visible = vm.rewardEvent > 0,
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 8.dp),
            enter = slideInVertically(tween(350, easing = swoosh)) { h -> -h } + fadeIn(tween(250)),
            exit = slideOutVertically(tween(300)) { h -> -h } + fadeOut(tween(200))
        ) {
            Row(
                Modifier.clip(RoundedCornerShape(24.dp)).background(pal.text).padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIcon(Ic.Coin, pal.bg, 22.dp)
                Spacer(Modifier.width(10.dp))
                Tx(
                    if (earned.intValue == 1) l("You earned a reward token!", "Hai guadagnato un gettone premio!")
                    else l("You earned ${earned.intValue} reward tokens!", "Hai guadagnato ${earned.intValue} gettoni premio!"),
                    15.sp, FontWeight.SemiBold, pal.bg
                )
            }
        }

        if (vm.timerDialog) TimerDialog(vm)
        if (vm.slipHabit != -1L) SlipPanel(vm)
    }
}

@Composable
private fun BottomBar(vm: MainVM) {
    val pal = LocalPal.current
    Column(Modifier.fillMaxWidth().background(pal.card).navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(64.dp)) {
            NavItem(Ic.Home, vm.tab == 0, Modifier.weight(1f)) { vm.tab = 0 }
            NavItem(Ic.Chart, vm.tab == 1, Modifier.weight(1f)) { vm.tab = 1 }
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(46.dp).clip(CircleShape).background(pal.accent).clickable { vm.openEditor(null) },
                    contentAlignment = Alignment.Center
                ) { AppIcon(Ic.Plus, pal.onAccent, 26.dp, 2.4f) }
            }
            NavItem(Ic.Store, vm.tab == 2, Modifier.weight(1f)) { vm.tab = 2 }
            NavItem(Ic.Settings, vm.tab == 3, Modifier.weight(1f)) { vm.tab = 3 }
        }
    }
}

@Composable
private fun NavItem(ic: Ic, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val pal = LocalPal.current
    val s by animateFloatAsState(
        if (selected) 1.12f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "navScale"
    )
    val w by animateDpAsState(if (selected) 44.dp else 0.dp, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium), label = "navLine")
    Box(
        modifier.fillMaxHeight().clickable(
            interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick
        ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .width(w)
                .height(3.dp)
                .background(pal.accent, RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
        )
        Box(Modifier.scale(s)) { AppIcon(ic, if (selected) pal.accent else pal.muted, 26.dp) }
    }
}
