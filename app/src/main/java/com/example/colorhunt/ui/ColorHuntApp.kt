package com.example.colorhunt.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.colorhunt.R
import com.example.colorhunt.model.ColorItem
import com.example.colorhunt.ui.components.ColorDetailSheet
import com.example.colorhunt.ui.components.HuntNavigationBar
import com.example.colorhunt.ui.components.LocalFindPhotos
import com.example.colorhunt.ui.components.LocalOpenProfile
import com.example.colorhunt.ui.screens.CaptureScreen
import com.example.colorhunt.ui.screens.CardsScreen
import com.example.colorhunt.ui.screens.ChallengesScreen
import com.example.colorhunt.ui.screens.CollectionCompleteScreen
import com.example.colorhunt.ui.screens.CollectionScreen
import com.example.colorhunt.ui.screens.HomeScreen
import com.example.colorhunt.ui.screens.ProfileScreen
import com.example.colorhunt.ui.screens.CaptureReviewScreen
import com.example.colorhunt.ui.theme.HuntPalette
import com.example.colorhunt.ui.theme.swatch
import com.example.colorhunt.ui.theme.withWhite

@Composable
fun ColorHuntApp(vm: HuntViewModel) {
    CompositionLocalProvider(LocalFindPhotos provides vm.finds) {
        HuntScreens(vm)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HuntScreens(vm: HuntViewModel) {
    val snackbars = remember { SnackbarHostState() }
    var previousTab by rememberSaveable { mutableIntStateOf(0) }
    var detail by remember { mutableStateOf<ColorItem?>(null) }
    var detailFindId by remember { mutableStateOf<String?>(null) }
    var cardId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(vm.message) {
        vm.message?.let { snackbars.showSnackbar(it); vm.clearMessage() }
    }
    fun returnToOriginal() {
        val original = vm.replacingRecord ?: return
        detail = vm.target
        detailFindId = original.findId
        vm.closeCapture()
        vm.tab = vm.captureOriginTab
    }
    LaunchedEffect(vm.savedRecord) {
        if (vm.savedRecord != null && vm.replacingRecord != null) {
            returnToOriginal()
            vm.report("사진을 교체했어요.")
        }
    }
    BackHandler(enabled = detail != null || vm.target != null || vm.tab != 0) {
        when {
            detail != null -> { detail = null; detailFindId = null }
            vm.replacingRecord != null && !vm.busy -> returnToOriginal()
            vm.target != null -> { vm.closeCapture(); if (!vm.busy) vm.tab = vm.captureOriginTab }
            vm.tab == 5 -> vm.tab = previousTab
            else -> vm.tab = 0
        }
    }
    fun navigate(index: Int) {
        if (vm.busy) return
        detail = null
        detailFindId = null
        if (index == 2) {
            if (vm.target == null) vm.dailyColor?.let { vm.start(it) }
        } else vm.closeCapture()
        vm.tab = index
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbars) },
        bottomBar = {
            HuntNavigationBar(
                selectedTab = if (vm.target != null) 2 else vm.tab,
                dailyColor = vm.dailyColor,
                enabled = !vm.busy,
                onSelect = ::navigate
            )
        }
    ) { padding ->
        val tint = swatch(vm.dailyColor?.hex ?: "#E5533D")
        val fadeHeight = with(LocalDensity.current) { 1000.dp.toPx() }
        val dark = MaterialTheme.colorScheme.background != HuntPalette.Paper
        val backdrop = if (dark) {
            Brush.verticalGradient(listOf(androidx.compose.ui.graphics.lerp(Color(0xFF121214), tint, .25f), MaterialTheme.colorScheme.background))
        } else {
            Brush.verticalGradient(
                0f to tint.withWhite(.60f), .62f to tint.withWhite(.91f), 1f to HuntPalette.Paper,
                endY = fadeHeight
            )
        }
        Box(Modifier.fillMaxSize().background(backdrop).padding(padding).consumeWindowInsets(padding).imePadding()) {
            CompositionLocalProvider(LocalOpenProfile provides { previousTab = vm.tab; navigate(5) }) {
                val target = vm.target
                val saved = vm.savedRecord
                when {
                    vm.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    vm.error != null -> Column(Modifier.align(Alignment.Center)) {
                        Text(vm.error.orEmpty()); TextButton(onClick = vm::load) { Text(stringResource(R.string.retry)) }
                    }
                    target != null -> Column {
                        if (saved != null) {
                            val inChallenge = vm.captureOriginTab == 3 || (vm.basicColors.none { it.colorId == target.colorId } &&
                                vm.themes.any { target.colorId in it.targetColorIds })
                            CollectionCompleteScreen(
                                target, saved, vm.records.count { it.colorId == target.colorId },
                                inChallenge = inChallenge, onContinue = vm::retake, onViewCollection = {
                                    navigate(if (inChallenge) 3 else 1)
                                    detail = target
                                    detailFindId = saved.findId
                                }
                            )
                        } else if (vm.bitmap == null) CaptureScreen(target, vm.busy, vm::acceptPhoto, vm::importPhoto, vm::report)
                        else CaptureReviewScreen(vm, target)
                    }
                    vm.tab == 5 -> ProfileScreen(vm) { navigate(previousTab) }
                    vm.tab == 0 -> HomeScreen(vm, { detail = it })
                    vm.tab == 1 -> CollectionScreen(vm, { detail = it })
                    vm.tab == 3 -> ChallengesScreen(vm, { detail = it })
                    vm.tab == 4 -> CardsScreen(vm, cardId, { cardId = it })
                    else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        val goal = vm.dailyColor
                        if (goal != null) {
                            TextButton(onClick = { vm.start(goal) }) { Text(stringResource(R.string.first_hunt)) }
                        } else {
                            TextButton(onClick = { navigate(1) }) { Text(stringResource(R.string.choose_collection_color)) }
                        }
                    }
                }
            }
        }
    }
    detail?.let { color ->
        ColorDetailSheet(color, vm, initialFindId = detailFindId, onDismiss = { detail = null; detailFindId = null }, onCard = { id ->
            cardId = id
            navigate(4)
        }, onCapture = {
            detail = null
            vm.start(color)
        })
    }
}
