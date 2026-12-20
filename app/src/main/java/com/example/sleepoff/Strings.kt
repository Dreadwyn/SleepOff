package com.example.sleepoff

import java.util.Locale

object Strings {
    const val LANG_RU = "ru"
    const val LANG_EN = "en"

    fun defaultLang(): String {
        val sys = Locale.getDefault().language.lowercase()
        return if (sys == "ru" || sys == "uk" || sys == "be" || sys == "kk") LANG_RU else LANG_EN
    }

    fun isEn(lang: String): Boolean = lang == LANG_EN

    fun appTitle(): String = "SleepOff"
    fun appSubtitle(lang: String): String =
        if (isEn(lang)) "Auto screen-off for TikTok & YouTube"
        else "Автовыключение экрана для TikTok и YouTube"

    fun permAccOk(lang: String): String = if (isEn(lang)) "Lock ready" else "Служба вкл"
    fun permAccOff(lang: String): String = if (isEn(lang)) "Enable lock" else "Включить службу"
    fun permAdminOk(lang: String): String = if (isEn(lang)) "Admin ON" else "Админ вкл"
    fun permAdminOff(lang: String): String = if (isEn(lang)) "Backup lock" else "Резерв"

    fun targetLabel(lang: String): String = if (isEn(lang)) "Watch app" else "Приложение"
    fun targetName(t: AppTarget, lang: String): String = when (t) {
        AppTarget.ALL -> if (isEn(lang)) "All apps" else "Все"
        AppTarget.TIKTOK -> "TikTok"
        AppTarget.YOUTUBE -> "YouTube"
        AppTarget.INSTAGRAM -> "Instagram"
        AppTarget.TWITCH -> "Twitch"
        AppTarget.MUSIC -> if (isEn(lang)) "Music" else "Музыка"
    }

    fun tabTimer(lang: String): String = if (isEn(lang)) "Timer" else "Таймер"
    fun tabAuto(lang: String): String = if (isEn(lang)) "Auto-sleep" else "Автосон"

    fun minWord(n: Int, lang: String): String {
        if (isEn(lang)) return "min"
        val a = n % 100
        val b = n % 10
        return if (a in 11..14) "минут" else if (b == 1) "минута" else if (b in 2..4) "минуты" else "минут"
    }

    fun remaining(lang: String): String = if (isEn(lang)) "left" else "осталось"
    fun offAt(time: String, lang: String): String = if (isEn(lang)) "Sleep at $time" else "Выключение в $time"
    fun autoIdleSub(lang: String): String =
        if (isEn(lang)) "no touch + phone still" else "без касаний и движения"
    fun autoWatching(lang: String): String =
        if (isEn(lang)) "Monitoring sleep" else "Отслеживаю сон"
    fun autoHintActive(lang: String): String =
        if (isEn(lang)) "Locks when you stop scrolling & phone rests"
        else "Выключит экран, когда перестанешь листать"

    fun startTimer(lang: String): String = if (isEn(lang)) "Start timer" else "Запустить таймер"
    fun startAuto(lang: String): String = if (isEn(lang)) "Start auto-sleep" else "Включить автосон"
    fun stopBtn(lang: String): String = if (isEn(lang)) "Stop" else "Остановить"
    fun lockNowBtn(lang: String): String = if (isEn(lang)) "Sleep now" else "Выключить"

    fun sensLabel(lang: String): String = if (isEn(lang)) "Motion sensitivity" else "Чувствительность датчика"
    fun sensName(level: Int, lang: String): String = when (level) {
        0 -> if (isEn(lang)) "Strict" else "Строго"
        2 -> if (isEn(lang)) "Relaxed" else "Мягко"
        else -> if (isEn(lang)) "Balanced" else "Средне"
    }

    fun togglePauseTitle(lang: String): String =
        if (isEn(lang)) "Pause video & music" else "Ставить видео и музыку на паузу"
    fun togglePauseSub(lang: String): String =
        if (isEn(lang)) "Sends Pause key before locking" else "Перед выключением экрана"

    fun toggleHomeTitle(lang: String): String =
        if (isEn(lang)) "Go to Home screen" else "Сворачивать приложение домой"
    fun toggleHomeSub(lang: String): String =
        if (isEn(lang)) "Stops TikTok auto-play after unlock" else "Чтобы TikTok не играл после разблокировки"

    fun toggleWarnTitle(lang: String): String =
        if (isEn(lang)) "Gentle warning (30–60s)" else "Мягкий сигнал перед сном"
    fun toggleWarnSub(lang: String): String =
        if (isEn(lang)) "Vibrate + \"I'm awake\" button" else "Вибрация и кнопка «Я не сплю»"

    fun toggleFadeTitle(lang: String): String =
        if (isEn(lang)) "Fade volume down" else "Плавно снижать громкость"
    fun toggleFadeSub(lang: String): String =
        if (isEn(lang)) "Lowers media volume in final minute" else "Тише в последнюю минуту"

    fun btnHyperOs(lang: String): String = if (isEn(lang)) "HyperOS" else "HyperOS"
    fun btnHistory(lang: String): String = if (isEn(lang)) "History" else "История"
    fun btnTheme(lang: String): String = if (isEn(lang)) "Theme" else "Тема"

    fun msgNeedLockPerm(lang: String): String =
        if (isEn(lang)) "Enable SleepOff in Accessibility or Backup Admin"
        else "Включите SleepOff в Спецвозможностях или Резерве"
    fun msgStartedTimer(lang: String): String = if (isEn(lang)) "Sleep timer started" else "Таймер сна запущен"
    fun msgStartedAuto(lang: String): String = if (isEn(lang)) "Auto-sleep monitoring active" else "Автосон включён"
    fun msgStopped(lang: String): String = if (isEn(lang)) "Stopped" else "Остановлено"
    fun msgExtended(m: Int, lang: String): String =
        if (isEn(lang)) "+$m min added" else "Продлено на $m мин"
    fun msgLockFailed(lang: String): String =
        if (isEn(lang)) "Could not lock — enable Accessibility" else "Не удалось выключить — включите службу"
    fun msgSlept(lang: String): String =
        if (isEn(lang)) "Media paused & screen locked" else "Пауза и экран выключен"

    fun customMinTitle(lang: String): String = if (isEn(lang)) "Minutes" else "Своё время (мин)"
    fun ok(lang: String): String = if (isEn(lang)) "OK" else "ОК"
    fun cancel(lang: String): String = if (isEn(lang)) "Cancel" else "Отмена"
    fun clear(lang: String): String = if (isEn(lang)) "Clear" else "Очистить"

    fun notifChannel(lang: String): String = if (isEn(lang)) "SleepOff monitor" else "Таймер сна SleepOff"
    fun notifTitleTimer(lang: String): String = if (isEn(lang)) "SleepOff · Timer" else "SleepOff · Таймер сна"
    fun notifTitleAuto(lang: String): String = if (isEn(lang)) "SleepOff · Auto-sleep" else "SleepOff · Автосон"
    fun notifSubTimer(endClock: String, lang: String): String =
        if (isEn(lang)) "Screen off at $endClock" else "Выключение в $endClock"
    fun notifSubAuto(mins: Int, lang: String): String =
        if (isEn(lang)) "Locks after $mins min idle" else "Выключится через $mins мин покоя"
    fun notifWarnTitle(lang: String): String =
        if (isEn(lang)) "Falling asleep?" else "Кажется, ты засыпаешь"
    fun notifWarnBody(lang: String): String =
        if (isEn(lang)) "Screen will turn off soon. Tap if awake."
        else "Скоро экран выключится. Нажми, если не спишь."
    fun notifPlus5(lang: String): String = if (isEn(lang)) "+5m" else "+5 мин"
    fun notifAwake(lang: String): String = if (isEn(lang)) "Awake (+10m)" else "Не сплю"
    fun notifStop(lang: String): String = if (isEn(lang)) "Stop" else "Стоп"
    fun notifLockNow(lang: String): String = if (isEn(lang)) "Sleep now" else "Выключить"

    fun hyperOsTitle(lang: String): String =
        if (isEn(lang)) "HyperOS reliability" else "Настройка для HyperOS"
    fun hyperOsBody(lang: String): String =
        if (isEn(lang)) "1. Enable SleepOff in Accessibility (needed for no-touch detection & screen lock).\n2. Disable battery restrictions below.\n3. Allow Autostart in App settings so HyperOS keeps monitoring at night."
        else "1. Включите SleepOff в «Специальных возможностях» (нужно для определения касаний и выключения экрана без root).\n2. Отключите экономию батареи ниже.\n3. В настройках приложения включите «Автозапуск»."
    fun hyperOsBattery(lang: String): String = if (isEn(lang)) "No restrictions" else "Без ограничений"
    fun hyperOsApp(lang: String): String = if (isEn(lang)) "App settings" else "Настройки"

    fun historyTitle(lang: String): String = if (isEn(lang)) "Sleep log" else "История выключений"
    fun historyEmpty(lang: String): String = if (isEn(lang)) "No sleep events yet" else "История пока пуста"

    fun themeTitle(lang: String): String = if (isEn(lang)) "Theme" else "Тема оформления"
    fun themeName(t: AppTheme, lang: String): String = when (t) {
        AppTheme.MOON_SLATE -> if (isEn(lang)) "Moon Slate" else "Ночной сланец"
        AppTheme.NIGHT_CYAN -> if (isEn(lang)) "Night Cyan" else "Ночной циан"
        AppTheme.OLED_SLEEP -> if (isEn(lang)) "OLED Black" else "Чистый OLED"
        AppTheme.WARM_PAPER -> if (isEn(lang)) "Warm Paper" else "Тёплая бумага"
    }
}
