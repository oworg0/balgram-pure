package com.balgram.pure.pillstack

import com.balgram.pure.i18n.BalgramLocale
import java.util.UUID

/**
 * Built-in ready widgets and editable templates for Pill Stack.
 */
object PillStackPresets {

    data class TemplateOption(
        val id: String,
        val titleRu: String,
        val titleEn: String,
        val subtitleRu: String,
        val subtitleEn: String,
        val iconKey: String,
        val colorArgb: Int,
        val builder: () -> PillWidget
    ) {
        fun title(): String = BalgramLocale.tr(titleRu, titleEn)
        fun subtitle(): String = BalgramLocale.tr(subtitleRu, subtitleEn)
    }

    private fun newId(prefix: String): String = "${prefix}_${UUID.randomUUID().toString().take(8)}"

    /**
     * Default hidden preset list shown on first open of Pill Stack settings.
     */
    fun createDefaultPresets(): List<PillWidget> = listOf(
        createWeatherWidget(id = "preset_weather", active = false),
        createGramWidget(id = "preset_gram", active = false),
        createBtcWidget(id = "preset_btc", active = false),
        createUsdWidget(id = "preset_usd", active = false),
        createMemoryWidget(id = "preset_memory", active = false),
        createProxyWidget(id = "preset_proxy", active = false)
    )

    /**
     * 2-column template cards shown when tapping "+ Create widget".
     */
    val TEMPLATES: List<TemplateOption> = listOf(
        TemplateOption(
            id = "empty",
            titleRu = "Пустой",
            titleEn = "Empty",
            subtitleRu = "С нуля",
            subtitleEn = "From scratch",
            iconKey = "chart",
            colorArgb = 0xFF8C9BAE.toInt()
        ) { createEmptyWidget() },
        TemplateOption(
            id = "crypto",
            titleRu = "Курс криптовалюты",
            titleEn = "Crypto price",
            subtitleRu = "CoinGecko",
            subtitleEn = "CoinGecko",
            iconKey = "btc",
            colorArgb = 0xFFF29C1E.toInt()
        ) { createBtcWidget(newId("btc"), active = true) },
        TemplateOption(
            id = "fx",
            titleRu = "Курс валют",
            titleEn = "Exchange rate",
            subtitleRu = "open.er-api.com",
            subtitleEn = "open.er-api.com",
            iconKey = "dollar",
            colorArgb = 0xFF1B9E68.toInt()
        ) { createUsdWidget(newId("usd"), active = true) },
        TemplateOption(
            id = "github",
            titleRu = "Звёзды GitHub",
            titleEn = "GitHub stars",
            subtitleRu = "api.github.com",
            subtitleEn = "api.github.com",
            iconKey = "chart",
            colorArgb = 0xFF7D8FA3.toInt()
        ) { createGithubStarsWidget(newId("gh"), active = true) },
        TemplateOption(
            id = "server",
            titleRu = "Статус сервера",
            titleEn = "Server status",
            subtitleRu = "Код ответа и задержка",
            subtitleEn = "Status code & latency",
            iconKey = "server",
            colorArgb = 0xFF39C449.toInt()
        ) { createServerStatusWidget(newId("srv"), active = true) },
        TemplateOption(
            id = "weather",
            titleRu = "Погода",
            titleEn = "Weather",
            subtitleRu = "Open-Meteo",
            subtitleEn = "Open-Meteo",
            iconKey = "cloud",
            colorArgb = 0xFF8C9BAE.toInt()
        ) { createWeatherWidget(newId("wx"), active = true) },
        TemplateOption(
            id = "wallet",
            titleRu = "Баланс кошелька",
            titleEn = "Wallet balance",
            subtitleRu = "toncenter.com",
            subtitleEn = "toncenter.com",
            iconKey = "wallet",
            colorArgb = 0xFF3E7BFA.toInt()
        ) { createWalletBalanceWidget(newId("ton"), active = true) },
        TemplateOption(
            id = "countdown",
            titleRu = "Обратный отсчёт",
            titleEn = "Countdown",
            subtitleRu = "Без запросов",
            subtitleEn = "No requests",
            iconKey = "timer",
            colorArgb = 0xFF9C5CF5.toInt()
        ) { createCountdownWidget(newId("cd"), active = true) }
    )

    fun createEmptyWidget(): PillWidget = PillWidget(
        id = newId("custom"),
        name = "Новый виджет",
        nameEn = "New widget",
        iconKey = "chart",
        colorArgb = 0,
        sourceType = PillSourceType.HTTP,
        url = "",
        method = PillHttpMethod.GET,
        refreshIntervalSec = 300,
        template = "{status_code}",
        tapAction = PillTapAction.REFRESH,
        presetKind = PillPresetKind.NONE,
        active = true
    )

    fun createWeatherWidget(id: String = newId("wx"), active: Boolean = false): PillWidget = PillWidget(
        id = id,
        name = "Погода",
        nameEn = "Weather",
        iconKey = "cloud",
        colorArgb = 0xFF2196F3.toInt(),
        sourceType = PillSourceType.HTTP,
        url = "https://api.open-meteo.com/v1/forecast?latitude={lat}&longitude={lon}&current=temperature_2m",
        method = PillHttpMethod.GET,
        refreshIntervalSec = 1800,
        template = "{temp}",
        extractors = listOf(
            PillExtractor("temp", "current.temperature_2m", PillValueFormat.TEMP_C)
        ),
        tapAction = PillTapAction.REFRESH,
        presetKind = PillPresetKind.WEATHER,
        active = active
    )

    fun createGramWidget(id: String = newId("gram"), active: Boolean = false): PillWidget = PillWidget(
        id = id,
        name = "GRAM",
        nameEn = "GRAM",
        iconKey = "diamond",
        colorArgb = 0xFF1EB4DB.toInt(),
        sourceType = PillSourceType.HTTP,
        url = "https://api.coingecko.com/api/v3/simple/price?ids=gram&vs_currencies={currency}",
        method = PillHttpMethod.GET,
        refreshIntervalSec = 300,
        template = "{price}",
        extractors = listOf(
            PillExtractor("price", "gram.{currency}", PillValueFormat.NUMBER)
        ),
        tapAction = PillTapAction.REFRESH,
        presetKind = PillPresetKind.CRYPTO_GRAM,
        active = active
    )

    fun createBtcWidget(id: String = newId("btc"), active: Boolean = false): PillWidget = PillWidget(
        id = id,
        name = "BTC",
        nameEn = "BTC",
        iconKey = "btc",
        colorArgb = 0xFFF29C1E.toInt(),
        sourceType = PillSourceType.HTTP,
        url = "https://api.coingecko.com/api/v3/simple/price?ids=bitcoin&vs_currencies={currency}",
        method = PillHttpMethod.GET,
        refreshIntervalSec = 300,
        template = "{price}",
        extractors = listOf(
            PillExtractor("price", "bitcoin.{currency}", PillValueFormat.COMPACT)
        ),
        tapAction = PillTapAction.REFRESH,
        presetKind = PillPresetKind.CRYPTO_BTC,
        active = active
    )

    fun createUsdWidget(id: String = newId("usd"), active: Boolean = false): PillWidget = PillWidget(
        id = id,
        name = "USD",
        nameEn = "USD",
        iconKey = "dollar",
        colorArgb = 0xFF1B9E68.toInt(),
        sourceType = PillSourceType.HTTP,
        url = "https://open.er-api.com/v6/latest/USD",
        method = PillHttpMethod.GET,
        refreshIntervalSec = 1800,
        template = "{rate}",
        extractors = listOf(
            PillExtractor("rate", "rates.RUB", PillValueFormat.NUMBER)
        ),
        tapAction = PillTapAction.REFRESH,
        presetKind = PillPresetKind.FX_USD,
        active = active
    )

    fun createGithubStarsWidget(id: String = newId("gh"), active: Boolean = true): PillWidget = PillWidget(
        id = id,
        name = "Звёзды GitHub",
        nameEn = "GitHub stars",
        iconKey = "star",
        colorArgb = 0xFF5D6878.toInt(),
        sourceType = PillSourceType.HTTP,
        url = "https://api.github.com/repos/telegram/Telegram-Android",
        method = PillHttpMethod.GET,
        headers = mapOf("Accept" to "application/vnd.github+json"),
        refreshIntervalSec = 3600,
        template = "{stars}",
        extractors = listOf(
            PillExtractor("stars", "stargazers_count", PillValueFormat.COMPACT)
        ),
        tapAction = PillTapAction.OPEN_URL,
        actionUrl = "https://github.com/telegram/Telegram-Android",
        presetKind = PillPresetKind.GITHUB_STARS,
        active = active
    )

    fun createServerStatusWidget(id: String = newId("srv"), active: Boolean = true): PillWidget = PillWidget(
        id = id,
        name = "Статус сервера",
        nameEn = "Server status",
        iconKey = "server",
        colorArgb = 0xFF39C449.toInt(),
        sourceType = PillSourceType.HTTP,
        url = "https://api.github.com",
        method = PillHttpMethod.GET,
        refreshIntervalSec = 300,
        template = "{status_code} · {latency}ms",
        conditions = listOf(
            PillCondition("status_code", PillConditionOp.GTE, "400", colorArgb = 0xFFE94D5C.toInt())
        ),
        tapAction = PillTapAction.REFRESH,
        presetKind = PillPresetKind.SERVER_STATUS,
        active = active
    )

    fun createWalletBalanceWidget(id: String = newId("ton"), active: Boolean = true): PillWidget = PillWidget(
        id = id,
        name = "Баланс кошелька",
        nameEn = "Wallet balance",
        iconKey = "wallet",
        colorArgb = 0xFF3E7BFA.toInt(),
        sourceType = PillSourceType.HTTP,
        url = "https://toncenter.com/api/v2/getAddressBalance?address=EQCD39VS5jcptHL8vMjEXrzGaRcCVYto7HUn4bpAOg8xqB2N",
        method = PillHttpMethod.GET,
        refreshIntervalSec = 600,
        template = "{balance} TON",
        extractors = listOf(
            PillExtractor("balance", "result", PillValueFormat.NUMBER, scale = 1e-9)
        ),
        tapAction = PillTapAction.REFRESH,
        presetKind = PillPresetKind.WALLET_BALANCE,
        active = active
    )

    fun createMemoryWidget(id: String = newId("mem"), active: Boolean = false): PillWidget = PillWidget(
        id = id,
        name = "Использование памяти",
        nameEn = "Memory usage",
        iconKey = "memory",
        colorArgb = 0xFF4B7BEC.toInt(),
        sourceType = PillSourceType.NONE,
        refreshIntervalSec = 60,
        template = "{memory}",
        tapAction = PillTapAction.REFRESH,
        presetKind = PillPresetKind.MEMORY,
        active = active
    )

    fun createProxyWidget(id: String = newId("proxy"), active: Boolean = false): PillWidget = PillWidget(
        id = id,
        name = "Прокси",
        nameEn = "Proxy",
        iconKey = "shield",
        colorArgb = 0xFF39C449.toInt(),
        sourceType = PillSourceType.NONE,
        refreshIntervalSec = 60,
        template = "{proxy}",
        tapAction = PillTapAction.REFRESH,
        presetKind = PillPresetKind.PROXY,
        active = active
    )

    fun createCountdownWidget(id: String = newId("cd"), active: Boolean = true): PillWidget {
        val target = System.currentTimeMillis() + 30L * 24L * 60L * 60L * 1000L
        return PillWidget(
            id = id,
            name = "Обратный отсчёт",
            nameEn = "Countdown",
            iconKey = "timer",
            colorArgb = 0xFF9C5CF5.toInt(),
            sourceType = PillSourceType.NONE,
            refreshIntervalSec = 3600,
            template = "{countdown}",
            countdownTargetMs = target,
            tapAction = PillTapAction.EDIT,
            presetKind = PillPresetKind.COUNTDOWN,
            active = active
        )
    }
}
