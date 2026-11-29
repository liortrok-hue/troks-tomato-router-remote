# גרסה 1.0.0-RC1 — כל השינויים מאז 1.1.8 (עברית)

## מספור הגרסאות
- הגרסה הזאת נקראת **1.0.0-RC1** (Release Candidate), ולא 1.1.9. המספור חוזר ל-1.0.0 כהכנה ליציאה הרשמית ב-Google Play.
- היא **חדשה יותר** מ-1.1.8: הקוד הפנימי (versionCode) עולה מ-12 ל-14, ולפיו Google Play קובע מה חדש יותר. מי שיש לו 1.1.8 יקבל אותה כעדכון רגיל.
- ההגדרות, הפרופילים והסיסמאות השמורות נשארים.

## חדש
**מסך כניסה חדש**
- חלק עליון צבעוני עם לוגו הראוטר, ומתחתיו הפרופיל: אווטאר, "שלום, שם" והכתובת.
- "החלפת פרופיל", ומתחתיו "עריכת פרטי החיבור".
- פרטי החיבור נפתחים בחלון עם שתי לשוניות: **בבית** (הכתובת המקומית) ו**מחוץ לבית** (הכתובת החיצונית), עם שם משתמש וסיסמה, ומתחת לכפתור "שמור" הסבר מה משמעות כל אחת.
- כשאין אף פרופיל מוצגים רק כפתור להוספת פרופיל, מצב ההדגמה, "אודות" וההגדרות.

**פרופילים**
- בחירת פרופיל באריחים, עם עיפרון לעריכה ואריח להוספת פרופיל.
- בהוספת פרופיל בוחרים שם, ממלאים את פרטי החיבור, והפרופיל נוצר רק אחרי "שמור".
- **פרופיל ברירת מחדל** (לא חובה): האפליקציה תמיד נפתחת עליו, ומתחברת אליו אחרי טביעת אצבע / פנים.

**סרגל עליון**
- שם הפרופיל, כתובת הראוטר וזמן הפעילות בצד אחד. לחיצה על הפרופיל מחליפה אותו.
- מצב האינטרנט: טקסט ירוק כשמחוברים, Wi-Fi מחוק כשמנותקים.
- כפתור תרומה עם סמל לב.

**סרגל תחתון**
- קו עליון שזז ללשונית הנבחרת, ואפקט טבעת במעבר.

**מיון לפי A–Z או לפי IP**
- שני כפתורי מיון במכשירים ובתעבורת IP: A–Z ו-IP 1 → 254. לחיצה נוספת הופכת את הסדר ל-Z–A או IP 254 → 1.
- כל מסך זוכר את הבחירה שלו גם אחרי סגירת האפליקציה. ברירת המחדל היא A–Z.
- כתובות ממוינות כמספרים (9 לפני 10); מכשירים בלי שם תמיד בסוף במיון לפי שם.

**מעברים**
- בהתחברות מסך הראוטר נבנה בהדרגה; ביציאה מעבר רך חזרה למסך הכניסה.

## שיפורים
- **תעבורת IP:** רק מכשירים שמחוברים עכשיו. הרשימה מתעדכנת כל 30 שניות ובמשיכה למטה.
- כפתורי סינון ממוסגרים עם אייקונים במסכים מכשירים, ניטור וכלים.
- סימני « » בשורות שאפשר לגלול הצידה.
- Bandwidth ו-IP traffic על כל רוחב המסך.
- כרטיס הראוטר ב-Overview בפינות פחות מעוגלות.
- כותרת המשנה: "ניהול ראוטר Tomato" במקום FreshTomato (האפליקציה תומכת גם ב-Tomato64).
- מהירויות במסך הניטור נשארות בשורה אחת גם בטקסט גדול.

## תיקונים
- עריכת פרטי החיבור של פרופיל נשמרת מיד בלחיצה על "שמור", ולא רק אחרי התחברות.
- כתובות MAC שמתחילות בספרות מוצגות בסדר הנכון בעברית ובערבית.

---

# Version 1.0.0-RC1 — forum post (English)

**Troks Tomato Router Remote 1.0.0-RC1 is out**

An Android app for managing FreshTomato and Tomato64 routers. It talks to the router's own web UI, so nothing needs to be installed on the router. This post covers everything that changed since 1.1.8.

Google Play: https://play.google.com/store/apps/details?id=com.troks.tomatorouter.remote
Source: https://github.com/liortrok-hue/troks-tomato-router-remote

**About the version number**
- This is **1.0.0-RC1** (release candidate), not 1.1.9. The numbering goes back to 1.0.0 in preparation for the official Google Play launch.
- It is **newer** than 1.1.8: the internal version code goes from 12 to 14, so 1.1.8 users get it as a normal update.
- Settings, profiles and saved passwords are kept.

**New**

**Login screen**
- A colored header with the router logo, and your profile below it: avatar, "Welcome back, name" and the address.
- "Switch profile", with "Edit connection details" under it.
- Connection details open in a sheet with two tabs: **Home** (local address) and **Away** (external address), with user name and password, and an explanation of both tabs under Save.
- With no profiles yet, the screen only offers adding one, demo mode, About and Settings.

**Profiles**
- A tile picker, with a pencil to edit and a tile to add a profile.
- Adding a profile: pick a name, fill in the connection details, and it is created only when you tap Save.
- Optional **default profile**: the app always opens on it, and connects to it after fingerprint / face unlock.

**Top bar**
- Profile name, router address and uptime on one side. Tap the profile to switch.
- Internet status: green text when online, a crossed-out Wi-Fi mark when offline.
- Donate button with a heart icon.

**Bottom bar**
- A top line that slides to the selected tab, with a ring effect on change.

**Sort by A–Z or by IP**
- Two sort buttons on Devices and IP traffic: A–Z and IP 1 → 254. Tap again to reverse to Z–A or IP 254 → 1.
- Each screen remembers its own choice, even after the app is closed. A–Z is the default.
- Addresses sort as numbers (9 before 10); devices without a name are always last when sorting by name.

**Transitions**
- On Connect the router screen builds itself up; on Log out it fades back to the login screen.

**Improvements**
- **IP traffic:** only devices online now. Refreshes every 30 seconds and on pull-down.
- Framed filter chips with icons on Devices, Monitor and Tools.
- « » hints on rows that scroll sideways.
- Full-width Bandwidth / IP traffic buttons.
- The router card on Overview has less rounded corners.
- Subtitle is now "Tomato router manager" instead of FreshTomato (Tomato64 is supported too).
- Speeds in Monitor stay on one line with large text.

**Fixes**
- Edited connection details are saved as soon as you tap Save, not only after connecting.
- MAC addresses that start with digits are shown in the right order in Hebrew and Arabic.

Feedback and bug reports are welcome, here or on GitHub.
