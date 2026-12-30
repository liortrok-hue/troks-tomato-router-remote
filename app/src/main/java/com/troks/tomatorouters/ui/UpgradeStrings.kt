package com.troks.tomatorouters.ui

import com.troks.tomatorouters.data.FirmwareFileProblem

/** Texts of Manage > Router firmware: the update check and upgrading the router from the phone. */
class UpgradeStrings(
    val title: String,
    val desc: String,
    val installed: String,
    val notChecked: String,
    val checkNow: String,
    val warnTitle: String,
    val warnBody: String,
    val openWeb: String,
    val section: String,
    val currentFile: String,
    val chooseFile: String,
    val changeFile: String,
    val fileHint: String,
    /** Why the chosen file can't be used; the argument is the router's free RAM ("" when unknown). */
    val problem: (FirmwareFileProblem, String) -> String,
    val eraseNvram: String,
    val eraseNvramSub: String,
    val freeRam: String,
    val upgrade: String,
    val jffs: String,
    val remoteOff: String,
    val tomato64: String,
    val confirmTitle: String,
    /** "The router will install <file> and restart." */
    val confirmBody: (String) -> String,
    val confirmErase: String,
    val understand: String,
    val uploading: String,
    val preparing: String,
    val dontInterrupt: String,
    val doneTitle: String,
    val doneBody: String,
    val noAnswerTitle: String,
    val noAnswerBody: String,
    val refusedTitle: String,
    /** The router's own message (in English) follows. */
    val refusedBody: (String) -> String,
    val failedTitle: String,
    val failedBody: String,
    val ok: String,
)

val HebrewUpgrade = UpgradeStrings(
    title = "קושחת הראוטר",
    desc = "בדיקת עדכונים ועדכון הראוטר",
    installed = "גרסה מותקנת",
    notChecked = "עוד לא נבדק אם יש עדכון",
    checkNow = "בדיקה עכשיו",
    warnTitle = "עדיף לעדכן דרך ממשק ה-Web",
    warnBody = "מומלץ לא לבצע את עדכון התוכנה מרחוק. מומלץ לעדכן דרך ממשק ה-Web של הראוטר, זה יציב ובטוח יותר.",
    openWeb = "פתיחת ממשק ה-Web",
    section = "עדכון מהטלפון",
    currentFile = "הקובץ הנוכחי",
    chooseFile = "בחירת קובץ קושחה",
    changeFile = "קובץ אחר",
    fileHint = "קובץ ‎.trx או ‎.bin שמתאים לדגם הראוטר שלך, מאתר freshtomato.org.",
    problem = { p, ram ->
        when (p) {
            FirmwareFileProblem.EXTENSION -> "צריך קובץ ‎.bin‏, ‎.trx או ‎.chk."
            FirmwareFileProblem.TOO_SMALL -> "הקובץ קטן מדי בשביל קושחה."
            FirmwareFileProblem.TOO_LARGE -> "הקובץ גדול מדי (עד ‎64 MB)."
            FirmwareFileProblem.NO_RAM -> "הקובץ גדול מהזיכרון הפנוי בראוטר (⁦$ram⁩)."
        }
    },
    eraseNvram = "מחיקת NVRAM",
    eraseNvramSub = "החזרת הראוטר להגדרות ברירת המחדל כחלק מהעדכון",
    freeRam = "זיכרון פנוי",
    upgrade = "עדכון הראוטר",
    jffs = "אי אפשר לעדכן כש-JFFS מחובר. נתק אותו, או הפעל את \"Unmount JFFS during upgrade\" בדף Administration > Admin Access של הראוטר.",
    remoteOff = "עדכון מרחוק כבוי בראוטר: אפשר לעדכן רק מהרשת הביתית.",
    tomato64 = "את Tomato64 מעדכנים דרך ממשק ה-Web שלו.",
    confirmTitle = "לעדכן את הראוטר?",
    confirmBody = { "הראוטר יתקין את ⁦$it⁩ ויופעל מחדש." },
    confirmErase = "כל הגדרות הראוטר יימחקו.",
    understand = "הבנתי, לעדכן",
    uploading = "שולח את הקושחה לראוטר…",
    preparing = "הראוטר בודק את הקובץ ומתכונן…",
    dontInterrupt = "אל תסגור את האפליקציה ואל תכבה את הראוטר.",
    doneTitle = "הראוטר מתעדכן",
    doneBody = "הראוטר כותב את הקושחה החדשה ויופעל מחדש לבד. זה לוקח כמה דקות. אל תכבה אותו בזמן הזה. האפליקציה תתחבר שוב כשהוא יחזור.",
    noAnswerTitle = "אין תשובה מהראוטר",
    noAnswerBody = "הקובץ נשלח, אבל הראוטר לא ענה. ייתכן שהוא מתקין את העדכון עכשיו: חכה כמה דקות ואל תכבה אותו.",
    refusedTitle = "הראוטר דחה את הקובץ",
    refusedBody = { "דבר לא נכתב לראוטר. הודעת הראוטר: $it" },
    failedTitle = "השליחה נכשלה",
    failedBody = "הקובץ לא נשלח עד הסוף לראוטר.",
    ok = "אישור",
)

val EnglishUpgrade = UpgradeStrings(
    title = "Router firmware",
    desc = "Check for updates and upgrade the router",
    installed = "Installed version",
    notChecked = "Not checked for updates yet",
    checkNow = "Check now",
    warnTitle = "Better through the web interface",
    warnBody = "We recommend not updating the firmware remotely. Updating through the router's web interface is more stable and safer.",
    openWeb = "Open the web interface",
    section = "Upgrade from the phone",
    currentFile = "Current file",
    chooseFile = "Choose firmware file",
    changeFile = "Other file",
    fileHint = "A .trx or .bin file for your router model, from freshtomato.org.",
    problem = { p, ram ->
        when (p) {
            FirmwareFileProblem.EXTENSION -> "Expecting a .bin, .trx or .chk file."
            FirmwareFileProblem.TOO_SMALL -> "The file is too small to be firmware."
            FirmwareFileProblem.TOO_LARGE -> "The file is too large (64 MB at most)."
            FirmwareFileProblem.NO_RAM -> "The file is larger than the router's free memory ($ram)."
        }
    },
    eraseNvram = "Erase NVRAM",
    eraseNvramSub = "Restore firmware default settings as part of the upgrade",
    freeRam = "Free memory",
    upgrade = "Upgrade the router",
    jffs = "The router can't upgrade while JFFS is mounted. Unmount it, or turn on \"Unmount JFFS during upgrade\" on the router's Administration > Admin Access page.",
    remoteOff = "Remote upgrade is off on the router: upgrading works only from your home network.",
    tomato64 = "Tomato64 is upgraded through its web interface.",
    confirmTitle = "Upgrade the router?",
    confirmBody = { "The router will install $it and restart." },
    confirmErase = "All router settings will be erased.",
    understand = "I understand, upgrade",
    uploading = "Sending the firmware to the router…",
    preparing = "The router is checking the file and getting ready…",
    dontInterrupt = "Don't close the app or turn off the router.",
    doneTitle = "The router is upgrading",
    doneBody = "The router is writing the new firmware and will restart by itself. This takes a few minutes. Don't turn it off meanwhile. The app reconnects when it's back.",
    noAnswerTitle = "No answer from the router",
    noAnswerBody = "The file was sent, but the router didn't answer. It may be installing the update now: wait a few minutes and don't turn it off.",
    refusedTitle = "The router refused the file",
    refusedBody = { "Nothing was written to the router. The router says: $it" },
    failedTitle = "Sending failed",
    failedBody = "The file didn't reach the router completely.",
    ok = "OK",
)

val RussianUpgrade = UpgradeStrings(
    title = "Прошивка роутера",
    desc = "Проверка обновлений и обновление роутера",
    installed = "Установленная версия",
    notChecked = "Обновления ещё не проверялись",
    checkNow = "Проверить",
    warnTitle = "Лучше через веб-интерфейс",
    warnBody = "Не рекомендуется обновлять прошивку удалённо. Обновление через веб-интерфейс роутера стабильнее и безопаснее.",
    openWeb = "Открыть веб-интерфейс",
    section = "Обновление с телефона",
    currentFile = "Текущий файл",
    chooseFile = "Выбрать файл прошивки",
    changeFile = "Другой файл",
    fileHint = "Файл .trx или .bin для вашей модели роутера с freshtomato.org.",
    problem = { p, ram ->
        when (p) {
            FirmwareFileProblem.EXTENSION -> "Нужен файл .bin, .trx или .chk."
            FirmwareFileProblem.TOO_SMALL -> "Файл слишком мал для прошивки."
            FirmwareFileProblem.TOO_LARGE -> "Файл слишком велик (не более 64 MB)."
            FirmwareFileProblem.NO_RAM -> "Файл больше свободной памяти роутера ($ram)."
        }
    },
    eraseNvram = "Стереть NVRAM",
    eraseNvramSub = "Сбросить настройки к заводским при обновлении",
    freeRam = "Свободная память",
    upgrade = "Обновить роутер",
    jffs = "Роутер не может обновиться, пока подключён JFFS. Отключите его или включите \"Unmount JFFS during upgrade\" на странице Administration > Admin Access роутера.",
    remoteOff = "Удалённое обновление на роутере выключено: обновиться можно только из домашней сети.",
    tomato64 = "Tomato64 обновляется через свой веб-интерфейс.",
    confirmTitle = "Обновить роутер?",
    confirmBody = { "Роутер установит $it и перезагрузится." },
    confirmErase = "Все настройки роутера будут стёрты.",
    understand = "Понимаю, обновить",
    uploading = "Отправка прошивки на роутер…",
    preparing = "Роутер проверяет файл и готовится…",
    dontInterrupt = "Не закрывайте приложение и не выключайте роутер.",
    doneTitle = "Роутер обновляется",
    doneBody = "Роутер записывает новую прошивку и сам перезагрузится. Это займёт несколько минут. Не выключайте его. Приложение подключится снова, когда он вернётся.",
    noAnswerTitle = "Роутер не ответил",
    noAnswerBody = "Файл отправлен, но роутер не ответил. Возможно, он сейчас устанавливает обновление: подождите несколько минут и не выключайте его.",
    refusedTitle = "Роутер отклонил файл",
    refusedBody = { "На роутер ничего не записано. Сообщение роутера: $it" },
    failedTitle = "Не удалось отправить",
    failedBody = "Файл не был полностью передан на роутер.",
    ok = "OK",
)

val ArabicUpgrade = UpgradeStrings(
    title = "البرنامج الثابت للراوتر",
    desc = "التحقق من التحديثات وتحديث الراوتر",
    installed = "الإصدار المثبت",
    notChecked = "لم يتم التحقق من التحديثات بعد",
    checkNow = "تحقق الآن",
    warnTitle = "الأفضل عبر واجهة الويب",
    warnBody = "يُنصح بعدم تحديث البرنامج الثابت عن بُعد. التحديث عبر واجهة الويب للراوتر أكثر استقرارًا وأمانًا.",
    openWeb = "فتح واجهة الويب",
    section = "التحديث من الهاتف",
    currentFile = "الملف الحالي",
    chooseFile = "اختيار ملف البرنامج الثابت",
    changeFile = "ملف آخر",
    fileHint = "ملف ‎.trx أو ‎.bin يناسب طراز الراوتر لديك، من freshtomato.org.",
    problem = { p, ram ->
        when (p) {
            FirmwareFileProblem.EXTENSION -> "يلزم ملف ‎.bin أو ‎.trx أو ‎.chk."
            FirmwareFileProblem.TOO_SMALL -> "الملف صغير جدًا ليكون برنامجًا ثابتًا."
            FirmwareFileProblem.TOO_LARGE -> "الملف كبير جدًا (‎64 MB كحد أقصى)."
            FirmwareFileProblem.NO_RAM -> "الملف أكبر من الذاكرة الحرة في الراوتر (⁦$ram⁩)."
        }
    },
    eraseNvram = "مسح NVRAM",
    eraseNvramSub = "استعادة الإعدادات الافتراضية كجزء من التحديث",
    freeRam = "الذاكرة الحرة",
    upgrade = "تحديث الراوتر",
    jffs = "لا يمكن للراوتر التحديث أثناء تركيب JFFS. افصله، أو شغّل \"Unmount JFFS during upgrade\" في صفحة Administration > Admin Access على الراوتر.",
    remoteOff = "التحديث عن بُعد متوقف على الراوتر: يمكن التحديث من الشبكة المنزلية فقط.",
    tomato64 = "يتم تحديث Tomato64 عبر واجهة الويب الخاصة به.",
    confirmTitle = "تحديث الراوتر؟",
    confirmBody = { "سيثبّت الراوتر ⁦$it⁩ ثم يعيد التشغيل." },
    confirmErase = "ستُمسح جميع إعدادات الراوتر.",
    understand = "فهمت، حدِّث",
    uploading = "جارٍ إرسال البرنامج الثابت إلى الراوتر…",
    preparing = "الراوتر يفحص الملف ويستعد…",
    dontInterrupt = "لا تغلق التطبيق ولا تُطفئ الراوتر.",
    doneTitle = "الراوتر يتحدّث",
    doneBody = "يكتب الراوتر البرنامج الثابت الجديد وسيعيد التشغيل تلقائيًا. يستغرق ذلك بضع دقائق. لا تُطفئه خلالها. سيتصل التطبيق مجددًا عند عودته.",
    noAnswerTitle = "لا رد من الراوتر",
    noAnswerBody = "أُرسل الملف لكن الراوتر لم يرد. ربما يثبّت التحديث الآن: انتظر بضع دقائق ولا تُطفئه.",
    refusedTitle = "رفض الراوتر الملف",
    refusedBody = { "لم يُكتب شيء على الراوتر. رسالة الراوتر: $it" },
    failedTitle = "فشل الإرسال",
    failedBody = "لم يصل الملف إلى الراوتر بالكامل.",
    ok = "حسنًا",
)
