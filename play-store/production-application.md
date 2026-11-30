# Apply for production — תשובות מוכנות לשאלון של Google Play

מבוסס על 6 העמודים של האשכול ב-linksysinfo.org (108 פוסטים, 16–30 בנובמבר 2026),
ה-changelogs והקוד (גרסה 1.0.0-RC2, versionCode 15).

## לפני שממלאים

- **תנאי הסף:** 12 בודקים לפחות שהיו opted-in **14 ימים רצופים**. הבטא התחילה ב-16/11. ב-Dashboard ← *Apply for production*
  הכפתור נפתח רק כשגוגל סופרת שהתנאי התקיים.
- **כל תשובה עד 300 תווים** (כולל רווחים). המספר בסוגריים ליד כל תשובה הוא האורך שלה.
- **רק אמת.** אם תתקן עוד משהו מהרשימה בסוף הקובץ לפני ההגשה, אפשר להוסיף אותו לשאלה 7, אם נשאר מקום.

---

## חלק 1 — About your closed test

### How easy was it to recruit testers for your app?

**בחירה:** *Neither easy nor difficult*. אם יש שדה הסבר (223):

```
The audience is niche (FreshTomato/Tomato64 router owners), but my post on the LinksysInfo.org forum brought testers on the first day. A demo mode let people without a compatible router join too.
```

### How did you recruit users for your closed test? (270)

```
I posted a beta announcement in the FreshTomato section of the LinksysInfo.org forum, the main Tomato router community. Users signed up on my website and I added them to the closed track. Testers are real FreshTomato and Tomato64 users. No paid testing service was used.
```

### Describe the engagement you received from testers during your closed test (267)

```
Very active: 100+ forum posts in 14 days. Testers used the app on their own routers (FreshTomato and Tomato64, several models, Android 8-16) and sent detailed reports with screenshots. Two reviewed the source code. I shipped 12 updates and testers re-tested each one.
```

### Provide a summary of the feedback that you received from testers. Include how you collected the feedback. (280)

```
Collected in a LinksysInfo.org forum thread, GitHub and Play feedback. Main themes: large-font layout, Tomato64 support, bugs (wrong DNS, log filter, device status, one Android 16 crash), router profiles, biometric login, log viewer and alerts, bandwidth history, HTTPS hardening.
```

---

## חלק 2 — About your app

### Who is the intended audience of your app? (199)

```
Adults who run FreshTomato or Tomato64 firmware on their router (home users, enthusiasts, small offices) and want to check and manage it from their phone. Until now they had no dedicated Android app.
```

### Describe how your app provides value to users (259)

```
The router's web UI is hard to use on a phone. The app shows status, devices, Wi-Fi, live traffic, logs and network tools in a mobile layout, with profiles and biometric login. Nothing to install on the router, no data collected, open source, and a demo mode.
```

### How many installs do you expect your app to have in your first year?

**בחירה:** *0 – 10K*. זו תשובה כנה לאפליקציה נישתית, וגוגל לא "מענישה" על מספר קטן.

---

## חלק 3 — Production readiness

### What changes did you make to your app based on what you learned during your closed test? (277)

```
12 updates in 14 days: text size setting and large-font fixes, Tomato64 support, fixed DNS, log filter and device status bugs, a fast fix for an Android 16 crash, plus requested features: profiles, biometric login, log viewer and alerts, bandwidth history, sorting and filters.
```

### How did you decide that your app is ready for production? (275)

```
All reported bugs are fixed and confirmed by testers. Tested on FreshTomato and Tomato64, several routers and Android 8-16. The last 3 release candidates had no crashes. Two testers reviewed the code. A demo mode (demo/demo) lets reviewers test every screen without a router.
```

---

## דברים שגוגל עלולה לבדוק בסקירה עצמה (לא בשאלון)

| נושא | מצב | מה לעשות |
|---|---|---|
| **App access** | יש `demo` / `demo` ומצב הדגמה | לוודא שההוראות ב-App content → App access עדיין נכונות (מסך הכניסה השתנה ב-RC: "Try demo mode") |
| **Data safety** | מוצהר "No data collected" | Google Play Billing (תרומות) מטופל ע"י גוגל ולא נאסף על ידך, ולכן בדרך כלל לא צריך להצהיר עליו. מדיניות הפרטיות כבר מתארת אותו |
| **Privacy policy** | עודכנה ב-30/11 | להחליף את כתובת המייל ולהעלות לכתובת הציבורית |
| **Store listing** | `listing.md` | לוודא שהתיאור כולל את הפיצ'רים החדשים (פרופילים, התראות לוג, טמפרטורות, Nearby networks) ושאין שימוש בלוגו/שם "FreshTomato" כאילו זו אפליקציה רשמית. המשפט "Not affiliated" כדאי שיופיע בתיאור |
| **Target audience** | 18+ | נשאר |
| **Notifications** | `POST_NOTIFICATIONS` | נדרש רק להתראות הלוג (כבוי כברירת מחדל). מצוין |

## הצעות האבטחה מעמוד 6 (rs232 #106, kille72 #107), לא חוסמות את גוגל

גוגל לא דורשת אף אחת מאלה לשחרור. הן כן מופיעות בפומבי באשכול, וכדאי לתכנן אותן לגרסה 1.0.1:

1. **HTTPS כברירת מחדל**, ו-HTTP כאפשרות עם אזהרה. כרגע `usesCleartextTraffic` ופורט 80 הם ברירת המחדל.
2. **הצגת טביעת האצבע של התעודה בחיבור הראשון**, לפני שליחת הסיסמה.
3. **חסימת redirects** בבקשות מאומתות (307/308 שומרים את גוף ה-POST).
4. **קשירת מפתח ה-Keystore לביומטריה** (`setUserAuthenticationRequired` + `CryptoObject`), ו-`BIOMETRIC_STRONG`.
5. **כשל ב-build של release בלי מפתח חתימה**, במקום fallback ל-debug.
6. בדיקה של גרסת ה-Kotlin Gradle plugin (rs232 ציין CVE).
