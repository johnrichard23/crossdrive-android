package com.crossdrivemissions.crossdrive.features.profile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.net.toUri
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDIcon
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

internal const val CONTACT_EMAIL = "hello@crossdrive.example"
internal const val TERMS_URL = "https://crossdrive.example/terms"
internal const val PRIVACY_POLICY_URL = "https://crossdrive.example/privacy"

enum class LegalPageKind {
    Terms,
    PrivacyPolicy,
}

@Immutable
data class LegalPage(
    val kind: LegalPageKind,
    val url: String,
)

object ContactLegalLinks {
    fun mailto(address: String?): String? {
        val clean = address?.trim().orEmpty()
        if (clean.isEmpty() || !clean.contains("@") || clean.any { it.isWhitespace() }) {
            return null
        }
        return "mailto:$clean"
    }

    fun legalPages(
        termsUrl: String?,
        privacyUrl: String?,
    ): List<LegalPage> =
        buildList {
            termsUrl?.takeIf { it.startsWith("https://", ignoreCase = true) }?.let {
                add(LegalPage(LegalPageKind.Terms, it))
            }
            privacyUrl?.takeIf { it.startsWith("https://", ignoreCase = true) }?.let {
                add(LegalPage(LegalPageKind.PrivacyPolicy, it))
            }
        }
}

/**
 * Contact and legal (iOS ContactLegalView.swift / board S30b):
 * team email with Write + Copy, then Terms and Privacy policy.
 */
@Composable
fun ContactLegalScreen(
    onBack: () -> Unit,
    onWriteEmail: (String) -> Unit,
    onCopyEmail: (String) -> Unit,
    onOpenLegalUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
    contactEmail: String? = CONTACT_EMAIL,
    termsUrl: String? = TERMS_URL,
    privacyUrl: String? = PRIVACY_POLICY_URL,
    toastMessage: String? = null,
    onDismissToast: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val message = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissToast()
    }

    val legal = remember(termsUrl, privacyUrl) { ContactLegalLinks.legalPages(termsUrl, privacyUrl) }

    Scaffold(
        topBar = {
            ProfileSubscreenTopBar(
                title = stringResource(R.string.contact_legal_title),
                onBack = onBack,
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = CrossdriveTheme.colors.background,
        modifier = modifier.fillMaxSize(),
    ) { innerPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(innerPadding)
                    .padding(
                        start = CrossdriveTheme.spacing.screenMargin,
                        end = CrossdriveTheme.spacing.screenMargin,
                        top = CrossdriveTheme.spacing.xs,
                        bottom = CrossdriveTheme.spacing.groupGap,
                    ),
        ) {
            contactEmail?.takeIf { it.isNotBlank() }?.let { email ->
                Text(
                    text = stringResource(R.string.contact_legal_section_contact),
                    style = CrossdriveTheme.typography.footnote,
                    color = CrossdriveTheme.colors.labelSecondary,
                    modifier =
                        Modifier
                            .padding(horizontal = CrossdriveTheme.spacing.xxs)
                            .semantics { heading() },
                )
                ContactEmailCard(
                    email = email,
                    onWriteEmail = onWriteEmail,
                    onCopyEmail = onCopyEmail,
                )
            }

            if (legal.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.contact_legal_section_legal),
                    style = CrossdriveTheme.typography.footnote,
                    color = CrossdriveTheme.colors.labelSecondary,
                    modifier =
                        Modifier
                            .padding(
                                start = CrossdriveTheme.spacing.xxs,
                                end = CrossdriveTheme.spacing.xxs,
                                top = CrossdriveTheme.spacing.sectionSpacing,
                            ).semantics { heading() },
                )
                LegalLinksCard(
                    pages = legal,
                    onOpenLegalUrl = onOpenLegalUrl,
                )
            }
        }
    }
}

@Composable
private fun ContactEmailCard(
    email: String,
    onWriteEmail: (String) -> Unit,
    onCopyEmail: (String) -> Unit,
) {
    val mailtoUrl = remember(email) { ContactLegalLinks.mailto(email) }
    Surface(
        shape = RoundedCornerShape(CrossdriveTheme.radius.card),
        color = CrossdriveTheme.colors.surface,
        border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xxs),
            modifier = Modifier.fillMaxWidth().padding(CrossdriveTheme.spacing.cardTopPadding),
        ) {
            Text(
                text = stringResource(R.string.contact_legal_email_label),
                style = CrossdriveTheme.typography.footnote,
                color = CrossdriveTheme.colors.labelSecondary,
            )
            SelectionContainer {
                Text(
                    text = email,
                    style = CrossdriveTheme.typography.headline,
                    color = CrossdriveTheme.colors.labelPrimary,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap),
                modifier = Modifier.fillMaxWidth().padding(top = CrossdriveTheme.spacing.gridGap),
            ) {
                if (mailtoUrl != null) {
                    Button(
                        onClick = { onWriteEmail(mailtoUrl) },
                        shape = RoundedCornerShape(CrossdriveTheme.radius.button),
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = CrossdriveTheme.colors.accent,
                                contentColor = CrossdriveTheme.colors.onAccent,
                            ),
                        modifier =
                            Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
                    ) {
                        Text(
                            text = stringResource(R.string.contact_legal_write),
                            style = CrossdriveTheme.typography.buttonLabel,
                        )
                    }
                }
                Button(
                    onClick = { onCopyEmail(email) },
                    shape = RoundedCornerShape(CrossdriveTheme.radius.button),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = CrossdriveTheme.extras.brandSoft,
                            contentColor = CrossdriveTheme.extras.onBrandSoft,
                        ),
                    modifier =
                        Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
                ) {
                    Text(
                        text = stringResource(R.string.contact_legal_copy),
                        style = CrossdriveTheme.typography.buttonLabel,
                    )
                }
            }
        }
    }
}

@Composable
private fun LegalLinksCard(
    pages: List<LegalPage>,
    onOpenLegalUrl: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(CrossdriveTheme.radius.card),
        color = CrossdriveTheme.colors.surface,
        border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            pages.forEachIndexed { index, page ->
                if (index > 0) {
                    HorizontalDivider(color = CrossdriveTheme.colors.surfacePressed)
                }
                val title =
                    when (page.kind) {
                        LegalPageKind.Terms -> stringResource(R.string.contact_legal_terms)
                        LegalPageKind.PrivacyPolicy -> stringResource(R.string.contact_legal_privacy)
                    }
                val browserHint = stringResource(R.string.contact_legal_opens_browser_hint)
                AboutLinkRow(
                    title = title,
                    trailingIcon = CDIcon.ChevronRight,
                    onClick = { onOpenLegalUrl(page.url) },
                    modifier = Modifier.semantics { stateDescription = browserHint },
                )
            }
        }
    }
}

@Composable
fun ProfileContactLegalContent(onBack: () -> Unit) {
    val context = LocalContext.current
    var contactToast by remember { mutableStateOf<String?>(null) }
    val copiedMessage = stringResource(R.string.contact_legal_copied)
    val noMailMessage = stringResource(R.string.contact_legal_no_mail)
    val noBrowserMessage = stringResource(R.string.contact_legal_no_browser)
    ContactLegalScreen(
        onBack = onBack,
        onWriteEmail = { mailtoUri ->
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, mailtoUri.toUri())) }
                .onFailure { contactToast = noMailMessage }
        },
        onCopyEmail = { email ->
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText("email", email))
                contactToast = copiedMessage
            }
        },
        onOpenLegalUrl = { url ->
            openProfileExternalUrl(context, url) { contactToast = noBrowserMessage }
        },
        toastMessage = contactToast,
        onDismissToast = { contactToast = null },
    )
}

internal fun openProfileExternalUrl(
    context: Context,
    url: String,
    onUnavailable: () -> Unit = {},
) {
    if (!url.startsWith("https://", ignoreCase = true)) {
        onUnavailable()
        return
    }
    val uri = url.toUri()
    runCatching { CustomTabsIntent.Builder().build().launchUrl(context, uri) }
        .recoverCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
        .onFailure { onUnavailable() }
}

@Preview(name = "Contact Legal Light")
@Composable
private fun ContactLegalScreenLightPreview() {
    CrossdriveTheme(darkTheme = false) {
        ContactLegalScreen(
            onBack = {},
            onWriteEmail = {},
            onCopyEmail = {},
            onOpenLegalUrl = {},
        )
    }
}
