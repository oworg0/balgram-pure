package com.balgram.pure.about

import com.balgram.pure.i18n.BalgramLocale

/**
 * Single place for balGram Pure version, community links, update URL, and donation addresses.
 */
object BalgramSupportConfig {

    const val APP_DISPLAY_NAME = "balGram Pure"
    @JvmStatic
    val APP_TAGLINE: String
        get() = BalgramLocale.tr(
            "Чистый Telegram под вашим контролем",
            "Clean Telegram under your control"
        )
    const val BALGRAM_VERSION_NAME = "1.0.0"
    const val BASE_CLIENT_LABEL = "Telegram FOSS 13.4.6"

    // GitHub repository & update checker endpoint (change here if migrating repo)
    const val GITHUB_REPO_URL = "https://github.com/oworg0/balgram-pure"
    const val GITHUB_RELEASES_URL = "https://github.com/oworg0/balgram-pure/releases"
    const val GITHUB_LATEST_RELEASE_API = "https://api.github.com/repos/oworg0/balgram-pure/releases/latest"

    // Community links
    const val OFFICIAL_CHANNEL_USERNAME = "balgramoff"
    const val OFFICIAL_CHANNEL_URL = "https://t.me/balgramoff"
    const val BADGE_BOT_USERNAME = "balgrambot"
    const val BADGE_BOT_URL = "https://t.me/balgrambot"

    // SBP / Ozon Tips
    const val OZON_SBP_TIPS_URL =
        "https://finance.ozon.ru/apps/sbp/ozonbankpay/01a1decb-e10d-7ff1-a982-a8d43c74abfb"

    @JvmStatic
    val BADGE_BOT_HINT: String
        get() = BalgramLocale.tr(
            "Отправьте скриншот чека и ваш ID/@username боту @balgrambot — при поддержке от \$5 доступен выбор значка: Золото, Алмаз или Изумруд.",
            "Send a receipt screenshot and your ID/@username to @balgrambot — donations of \$5+ unlock your choice of badge: Gold, Diamond, or Emerald."
        )

    data class CryptoWallet(
        val symbol: String,
        val networkLabel: String,
        val address: String
    )

    val CRYPTO_WALLETS: List<CryptoWallet> = listOf(
        CryptoWallet(
            symbol = "GRAM",
            networkLabel = "GRAM (TON)",
            address = "UQCmWMvayELmhnCO1JsdLnVK_u-DgymO7Z98abTT8tohG-2v"
        ),
        CryptoWallet(
            symbol = "BTC",
            networkLabel = "BTC (Bitcoin)",
            address = "bc1qz0klxewxlefx9jzdpyqrcdn4m6dqj08qqu6qvk"
        ),
        CryptoWallet(
            symbol = "TRON",
            networkLabel = "TRON (TRX / TRC-20)",
            address = "TX8ozhhvfam9Fa77hPaS7iq3QWskRkLXL6"
        ),
        CryptoWallet(
            symbol = "SOL",
            networkLabel = "SOL (Solana)",
            address = "AyWVcB5RTyrYPA5dV3EPki5fVdZdNLaZXAUxDfpb9ubG"
        )
    )
}
