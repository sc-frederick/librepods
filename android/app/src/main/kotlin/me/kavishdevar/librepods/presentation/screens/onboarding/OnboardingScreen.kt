package me.kavishdevar.librepods.presentation.screens.onboarding

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import me.kavishdevar.librepods.presentation.components.common.WelcomeRing
import me.kavishdevar.librepods.presentation.icons.AirPodsGlyphs
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import me.kavishdevar.librepods.R
import me.kavishdevar.librepods.data.app.ColorStyle
import me.kavishdevar.librepods.data.app.Design
import me.kavishdevar.librepods.data.app.DesignSystem
import me.kavishdevar.librepods.presentation.design.LibrePodsTheme
import me.kavishdevar.librepods.presentation.design.LocalDesign
import me.kavishdevar.librepods.utils.XposedState
import me.kavishdevar.librepods.utils.bypassDeviceCheck
import me.kavishdevar.librepods.utils.isSupported

private enum class OnboardingPage {
    Welcome,
    PrivacyPolicy,
    NotSupported,
    Permissions,
}

private val SupportedPages = listOf(
    OnboardingPage.Welcome,
    OnboardingPage.PrivacyPolicy,
    OnboardingPage.Permissions,
)

private val UnsupportedPages = listOf(
    OnboardingPage.Welcome,
    OnboardingPage.PrivacyPolicy,
    OnboardingPage.NotSupported,
    OnboardingPage.Permissions,
)

private val PageShape = RoundedCornerShape(52.dp)

@Composable
fun OnboardingScreen(
    onOnboardingComplete: () -> Unit,
) {
    val context = LocalContext.current
    val xposedEnabled = XposedState.bluetoothScopeEnabled
    val isSupported = remember(context, xposedEnabled) {
        isSupported(context) || xposedEnabled
    }
    val pages = if (isSupported) SupportedPages else UnsupportedPages

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { pages.size }
    )

    val animationScope = rememberCoroutineScope()

    BackHandler(enabled = pagerState.currentPage > 0) {
        animationScope.launch {
            pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
        }
    }

    val currentDesign = LocalDesign.current
    val content: @Composable () -> Unit = {
        val topPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainer),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(topPadding))
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(12.dp),
                beyondViewportPageCount = 0,
                userScrollEnabled = false,
                key = { pages[it] },
            ) { pageIndex ->
                val page = pages[pageIndex]
                val titleRes = when (page) {
                    OnboardingPage.Welcome -> null
                    OnboardingPage.PrivacyPolicy -> R.string.privacy_policy
                    OnboardingPage.NotSupported -> R.string.not_supported
                    OnboardingPage.Permissions -> R.string.permissions
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(PageShape)
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    titleRes?.let {
                        Text(
                            text = stringResource(it),
                            modifier = Modifier.padding(top = 24.dp),
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                    when (page) {
                        OnboardingPage.Welcome -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    // The app's own mark carries the screen: the home screen's battery
                                    // ring at hero size, then the name. No lead-in line above it.
                                    WelcomeRing(
                                        glyph = AirPodsGlyphs["AIRPODS_PRO_2_PAIR"],
                                        background = MaterialTheme.colorScheme.surfaceContainer,
                                    )
                                    Spacer(modifier = Modifier.height(30.dp))
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        modifier = Modifier.semantics { heading() },
                                        style = MaterialTheme.typography.displayMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = (-1.5).sp,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = stringResource(R.string.welcome_tagline),
                                        modifier = Modifier.padding(horizontal = 32.dp),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(36.dp))
                                    Button(
                                        onClick = {
                                            animationScope.launch {
                                                pagerState.animateScrollToPage(1)
                                            }
                                        },
                                        modifier = Modifier.height(56.dp),
                                        contentPadding = PaddingValues(horizontal = 26.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.get_started),
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Icon(
                                            Icons.AutoMirrored.Default.ArrowForward,
                                            contentDescription = null,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                            }
                        }

                        OnboardingPage.PrivacyPolicy -> {
                            PrivacyPolicyPage(
                                onForward = {
                                    animationScope.launch {
                                        pagerState.animateScrollToPage(pageIndex + 1)
                                    }
                                }
                            )
                        }

                        OnboardingPage.NotSupported -> {
                            NotSupportedPage(
                                bypassCompatibilityCheck = {
                                    bypassDeviceCheck(
                                        context.getSharedPreferences("settings", Context.MODE_PRIVATE)
                                    )
                                    animationScope.launch {
                                        pagerState.animateScrollToPage(pageIndex + 1)
                                    }
                                }
                            )
                        }

                        OnboardingPage.Permissions -> {
                            PermissionsPage(
                                onBackward = {
                                    animationScope.launch {
                                        if (pageIndex > 0) {
                                            pagerState.animateScrollToPage(pageIndex - 1)
                                        }
                                    }
                                },
                                onForward = onOnboardingComplete
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(bottomPadding))
        }
    }

    if (currentDesign.system == DesignSystem.Material && currentDesign.colorStyle == ColorStyle.Default) {
        content()
    } else {
        LibrePodsTheme(
            design = Design(
                system = DesignSystem.Material
            )
        ) {
            content()
        }
    }
}

@Preview
@Composable
fun OnboardingScreenPreview() {
    LibrePodsTheme(design = Design(system = DesignSystem.Material)) {
        OnboardingScreen {}
    }
}
