package com.troks.tomatorouters.ui

import com.troks.tomatorouters.data.FirmwareFileProblem
import com.troks.tomatorouters.data.FirmwareFileWarning

/**
 * Texts of Manage > Check & upgrade firmware: the update check and upgrading the router from the
 * phone, on FreshTomato and on Tomato64 (each with its own router page's rules).
 */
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
    /** "A <.tzst> file for your router model, from <tomato64.org>." */
    val fileHint: (String, String) -> String,
    /** Why the chosen file can't be used; the second argument is the free RAM / disk ("" when unknown). */
    val problem: (FirmwareFileProblem, String) -> String,
    val warning: (FirmwareFileWarning) -> String,
    /** Tomato64: the file name matches this router. */
    val matchesRouter: String,
    val freeRam: String,
    val freeDisk: String,
    val upgrade: String,
    val jffs: String,
    val remoteOff: String,
    val confirmTitle: String,
    /** "The router will install <file> and restart." */
    val confirmBody: (String) -> String,
    /** Tomato64 writes while the file arrives: the transfer must not break. */
    val confirmStreaming: String,
    val understand: String,
    val uploading: String,
    val preparing: String,
    /** Tomato64: after the upload the router is still writing. */
    val writing: String,
    val dontInterrupt: String,
    val doneTitle: String,
    val doneBody: String,
    /** A message the router showed on its restart page. */
    val routerSays: (String) -> String,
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
    title = "בדיקה ועדכון קושחה",
    desc = "בדיקת גרסה חדשה ועדכון הראוטר",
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
    fileHint = { ext, site -> "קובץ ⁦$ext⁩ שמתאים לדגם הראוטר שלך, מאתר ⁦$site⁩." },
    problem = { p, free ->
        when (p) {
            is FirmwareFileProblem.Extension -> "צריך קובץ ⁦${p.expected}⁩."
            FirmwareFileProblem.TooSmall -> "הקובץ קטן מדי בשביל קושחה."
            is FirmwareFileProblem.TooLarge -> "הקובץ גדול מדי (עד ⁦${formatBytes(p.maxBytes.toDouble())}⁩)."
            FirmwareFileProblem.NoRam -> "הקובץ גדול מהזיכרון הפנוי בראוטר (⁦$free⁩)."
            FirmwareFileProblem.NoDisk -> "אין בראוטר מספיק מקום פנוי לפרוס את העדכון (⁦$free⁩)."
            is FirmwareFileProblem.WrongDevice -> "העדכון חסום: הקובץ מיועד ל-⁦${p.device}⁩, לא לראוטר הזה. צריבה שלו תהרוס את הראוטר."
            is FirmwareFileProblem.WrongBoot -> "העדכון חסום: הראוטר עולה ב-⁦${p.router}⁩ והקובץ מיועד ל-⁦${p.file}⁩. צריבה שלו תהרוס את הראוטר."
        }
    },
    warning = { w ->
        when (w) {
            FirmwareFileWarning.UnknownModel -> "דגם לא מוכר: אי אפשר לוודא שהקובץ מתאים לראוטר."
            is FirmwareFileWarning.NameMismatch -> "שם הקובץ לא מכיל ⁦\"${w.expected}\"⁩. קושחה לא מתאימה עלולה להרוס את הראוטר."
        }
    },
    matchesRouter = "מתאים לראוטר הזה",
    freeRam = "זיכרון פנוי",
    freeDisk = "מקום פנוי בדיסק",
    upgrade = "עדכון הראוטר",
    jffs = "אי אפשר לעדכן כש-JFFS מחובר. נתק אותו, או הפעל את \"Unmount JFFS during upgrade\" בדף Administration > Admin Access של הראוטר.",
    remoteOff = "עדכון מרחוק כבוי בראוטר: אפשר לעדכן רק מהרשת הביתית.",
    confirmTitle = "לעדכן את הראוטר?",
    confirmBody = { "הראוטר יתקין את ⁦$it⁩ ויופעל מחדש." },
    confirmStreaming = "Tomato64 כותב את הקושחה תוך כדי השליחה: אל תתרחק מהראוטר ואל תנתק את הטלפון מהרשת עד שזה נגמר.",
    understand = "הבנתי, לעדכן",
    uploading = "שולח את הקושחה לראוטר…",
    preparing = "הראוטר בודק את הקובץ ומתכונן…",
    writing = "הראוטר כותב את הקושחה…",
    dontInterrupt = "אל תסגור את האפליקציה ואל תכבה את הראוטר.",
    doneTitle = "הראוטר מתעדכן",
    doneBody = "הראוטר כותב את הקושחה החדשה ויופעל מחדש לבד. זה לוקח כמה דקות. אל תכבה אותו בזמן הזה. האפליקציה תתחבר שוב כשהוא יחזור.",
    routerSays = { "הודעת הראוטר: $it" },
    noAnswerTitle = "אין תשובה מהראוטר",
    noAnswerBody = "הקובץ נשלח, אבל הראוטר לא ענה. ייתכן שהוא מתקין את העדכון עכשיו: חכה כמה דקות ואל תכבה אותו.",
    refusedTitle = "הראוטר דחה את הקובץ",
    refusedBody = { "דבר לא נכתב לראוטר. הודעת הראוטר: $it" },
    failedTitle = "השליחה נכשלה",
    failedBody = "הקובץ לא נשלח עד הסוף לראוטר.",
    ok = "אישור",
)

val EnglishUpgrade = UpgradeStrings(
    title = "Check & upgrade firmware",
    desc = "Check for a new version and upgrade the router",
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
    fileHint = { ext, site -> "A $ext file for your router model, from $site." },
    problem = { p, free ->
        when (p) {
            is FirmwareFileProblem.Extension -> "Expecting a ${p.expected} file."
            FirmwareFileProblem.TooSmall -> "The file is too small to be firmware."
            is FirmwareFileProblem.TooLarge -> "The file is too large (${formatBytes(p.maxBytes.toDouble())} at most)."
            FirmwareFileProblem.NoRam -> "The file is larger than the router's free memory ($free)."
            FirmwareFileProblem.NoDisk -> "The router doesn't have enough free disk space to unpack the update ($free)."
            is FirmwareFileProblem.WrongDevice -> "Upgrade blocked: this file is for ${p.device}, not this router. Flashing it would brick the router."
            is FirmwareFileProblem.WrongBoot -> "Upgrade blocked: the router boots with ${p.router} and the file is for ${p.file}. Flashing it would brick the router."
        }
    },
    warning = { w ->
        when (w) {
            FirmwareFileWarning.UnknownModel -> "Unknown router model: the app can't check the file is for it."
            is FirmwareFileWarning.NameMismatch -> "The file name doesn't contain \"${w.expected}\". The wrong firmware can brick the router."
        }
    },
    matchesRouter = "Matches this router",
    freeRam = "Free memory",
    freeDisk = "Free disk space",
    upgrade = "Upgrade the router",
    jffs = "The router can't upgrade while JFFS is mounted. Unmount it, or turn on \"Unmount JFFS during upgrade\" on the router's Administration > Admin Access page.",
    remoteOff = "Remote upgrade is off on the router: upgrading works only from your home network.",
    confirmTitle = "Upgrade the router?",
    confirmBody = { "The router will install $it and restart." },
    confirmStreaming = "Tomato64 writes the firmware while it's being sent: stay near the router and keep the phone on the network until it's done.",
    understand = "I understand, upgrade",
    uploading = "Sending the firmware to the router…",
    preparing = "The router is checking the file and getting ready…",
    writing = "The router is writing the firmware…",
    dontInterrupt = "Don't close the app or turn off the router.",
    doneTitle = "The router is upgrading",
    doneBody = "The router is writing the new firmware and will restart by itself. This takes a few minutes. Don't turn it off meanwhile. The app reconnects when it's back.",
    routerSays = { "The router says: $it" },
    noAnswerTitle = "No answer from the router",
    noAnswerBody = "The file was sent, but the router didn't answer. It may be installing the update now: wait a few minutes and don't turn it off.",
    refusedTitle = "The router refused the file",
    refusedBody = { "Nothing was written to the router. The router says: $it" },
    failedTitle = "Sending failed",
    failedBody = "The file didn't reach the router completely.",
    ok = "OK",
)

val RussianUpgrade = UpgradeStrings(
    title = "Проверка и обновление прошивки",
    desc = "Проверка новой версии и обновление роутера",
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
    fileHint = { ext, site -> "Файл $ext для вашей модели роутера с $site." },
    problem = { p, free ->
        when (p) {
            is FirmwareFileProblem.Extension -> "Нужен файл ${p.expected}."
            FirmwareFileProblem.TooSmall -> "Файл слишком мал для прошивки."
            is FirmwareFileProblem.TooLarge -> "Файл слишком велик (не более ${formatBytes(p.maxBytes.toDouble())})."
            FirmwareFileProblem.NoRam -> "Файл больше свободной памяти роутера ($free)."
            FirmwareFileProblem.NoDisk -> "На диске роутера недостаточно места для распаковки обновления ($free)."
            is FirmwareFileProblem.WrongDevice -> "Обновление заблокировано: файл для ${p.device}, а не для этого роутера. Прошивка испортит роутер."
            is FirmwareFileProblem.WrongBoot -> "Обновление заблокировано: роутер загружается в режиме ${p.router}, а файл для ${p.file}. Прошивка испортит роутер."
        }
    },
    warning = { w ->
        when (w) {
            FirmwareFileWarning.UnknownModel -> "Неизвестная модель роутера: приложение не может проверить, подходит ли файл."
            is FirmwareFileWarning.NameMismatch -> "Имя файла не содержит \"${w.expected}\". Неподходящая прошивка может испортить роутер."
        }
    },
    matchesRouter = "Подходит для этого роутера",
    freeRam = "Свободная память",
    freeDisk = "Свободно на диске",
    upgrade = "Обновить роутер",
    jffs = "Роутер не может обновиться, пока подключён JFFS. Отключите его или включите \"Unmount JFFS during upgrade\" на странице Administration > Admin Access роутера.",
    remoteOff = "Удалённое обновление на роутере выключено: обновиться можно только из домашней сети.",
    confirmTitle = "Обновить роутер?",
    confirmBody = { "Роутер установит $it и перезагрузится." },
    confirmStreaming = "Tomato64 записывает прошивку во время передачи: оставайтесь рядом с роутером и не отключайте телефон от сети до конца.",
    understand = "Понимаю, обновить",
    uploading = "Отправка прошивки на роутер…",
    preparing = "Роутер проверяет файл и готовится…",
    writing = "Роутер записывает прошивку…",
    dontInterrupt = "Не закрывайте приложение и не выключайте роутер.",
    doneTitle = "Роутер обновляется",
    doneBody = "Роутер записывает новую прошивку и сам перезагрузится. Это займёт несколько минут. Не выключайте его. Приложение подключится снова, когда он вернётся.",
    routerSays = { "Сообщение роутера: $it" },
    noAnswerTitle = "Роутер не ответил",
    noAnswerBody = "Файл отправлен, но роутер не ответил. Возможно, он сейчас устанавливает обновление: подождите несколько минут и не выключайте его.",
    refusedTitle = "Роутер отклонил файл",
    refusedBody = { "На роутер ничего не записано. Сообщение роутера: $it" },
    failedTitle = "Не удалось отправить",
    failedBody = "Файл не был полностью передан на роутер.",
    ok = "OK",
)

val ArabicUpgrade = UpgradeStrings(
    title = "فحص وتحديث البرنامج الثابت",
    desc = "التحقق من إصدار جديد وتحديث الراوتر",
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
    fileHint = { ext, site -> "ملف ⁦$ext⁩ يناسب طراز الراوتر لديك، من ⁦$site⁩." },
    problem = { p, free ->
        when (p) {
            is FirmwareFileProblem.Extension -> "يلزم ملف ⁦${p.expected}⁩."
            FirmwareFileProblem.TooSmall -> "الملف صغير جدًا ليكون برنامجًا ثابتًا."
            is FirmwareFileProblem.TooLarge -> "الملف كبير جدًا (⁦${formatBytes(p.maxBytes.toDouble())}⁩ كحد أقصى)."
            FirmwareFileProblem.NoRam -> "الملف أكبر من الذاكرة الحرة في الراوتر (⁦$free⁩)."
            FirmwareFileProblem.NoDisk -> "لا توجد مساحة حرة كافية على قرص الراوتر لفك التحديث (⁦$free⁩)."
            is FirmwareFileProblem.WrongDevice -> "التحديث محظور: هذا الملف مخصص لـ ⁦${p.device}⁩ وليس لهذا الراوتر. تثبيته سيُتلف الراوتر."
            is FirmwareFileProblem.WrongBoot -> "التحديث محظور: الراوتر يقلع بنمط ⁦${p.router}⁩ والملف مخصص لـ ⁦${p.file}⁩. تثبيته سيُتلف الراوتر."
        }
    },
    warning = { w ->
        when (w) {
            FirmwareFileWarning.UnknownModel -> "طراز راوتر غير معروف: لا يمكن للتطبيق التأكد من أن الملف يناسبه."
            is FirmwareFileWarning.NameMismatch -> "اسم الملف لا يحتوي على ⁦\"${w.expected}\"⁩. البرنامج الثابت غير المناسب قد يُتلف الراوتر."
        }
    },
    matchesRouter = "يناسب هذا الراوتر",
    freeRam = "الذاكرة الحرة",
    freeDisk = "المساحة الحرة على القرص",
    upgrade = "تحديث الراوتر",
    jffs = "لا يمكن للراوتر التحديث أثناء تركيب JFFS. افصله، أو شغّل \"Unmount JFFS during upgrade\" في صفحة Administration > Admin Access على الراوتر.",
    remoteOff = "التحديث عن بُعد متوقف على الراوتر: يمكن التحديث من الشبكة المنزلية فقط.",
    confirmTitle = "تحديث الراوتر؟",
    confirmBody = { "سيثبّت الراوتر ⁦$it⁩ ثم يعيد التشغيل." },
    confirmStreaming = "يكتب Tomato64 البرنامج الثابت أثناء الإرسال: ابقَ قريبًا من الراوتر ولا تفصل الهاتف عن الشبكة حتى ينتهي.",
    understand = "فهمت، حدِّث",
    uploading = "جارٍ إرسال البرنامج الثابت إلى الراوتر…",
    preparing = "الراوتر يفحص الملف ويستعد…",
    writing = "الراوتر يكتب البرنامج الثابت…",
    dontInterrupt = "لا تغلق التطبيق ولا تُطفئ الراوتر.",
    doneTitle = "الراوتر يتحدّث",
    doneBody = "يكتب الراوتر البرنامج الثابت الجديد وسيعيد التشغيل تلقائيًا. يستغرق ذلك بضع دقائق. لا تُطفئه خلالها. سيتصل التطبيق مجددًا عند عودته.",
    routerSays = { "رسالة الراوتر: $it" },
    noAnswerTitle = "لا رد من الراوتر",
    noAnswerBody = "أُرسل الملف لكن الراوتر لم يرد. ربما يثبّت التحديث الآن: انتظر بضع دقائق ولا تُطفئه.",
    refusedTitle = "رفض الراوتر الملف",
    refusedBody = { "لم يُكتب شيء على الراوتر. رسالة الراوتر: $it" },
    failedTitle = "فشل الإرسال",
    failedBody = "لم يصل الملف إلى الراوتر بالكامل.",
    ok = "حسنًا",
)
