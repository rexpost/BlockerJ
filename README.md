# BlockerJ

**English** | [فارسی](#fa)

An Android app that blocks the apps and websites you choose. No server; your data stays on the phone.

## Features
- Block apps and websites
- Daily, weekly and monthly quotas (week starts Saturday, Persian calendar month) with a used / remaining bar
- Block during a daily time window
- Block completely until a set date and time
- Four-step confirmation before a rule is saved
- Saved rules have no edit or delete button
- The app interface is in Persian

## Install
1. In the **Actions** tab, open the latest successful build and download **BlockerJ-apk**.
2. Unzip it and install the APK.
3. In the app, tap «فعال‌سازی» (Enable) and turn on the BlockerJ accessibility service.

### If you see “Restricted setting”
1. Tap **OK**.
2. Go to **Settings → Apps → BlockerJ**.
3. Tap the **⋮** menu, then **Allow restricted settings**.
4. Turn the service on again.

### Xiaomi
Allow “Display pop-up windows while running in the background” and remove battery restrictions.

## Limitations
- **Force stop** or **Clear data** bypasses the blocking.
- Website detection targets Chrome, Brave, Edge, Firefox and Samsung Internet, and may not work on some versions.
- Each test build is signed with a different key, so remove the old version before installing a new one. This erases your rules.

## GitHub Actions
- `build.yml`: builds the APK on every push to `main`.
- `cleanup.yml`: roughly every 3 days, deletes runs and APKs older than 3 days.

---

<a id="fa"></a>

<div dir="rtl">

# BlockerJ (فارسی)

اپ اندرویدی برای مسدود کردن اپ‌ها و سایت‌هایی که خودت انتخاب می‌کنی. بدون سرور؛ داده‌ها روی گوشی می‌ماند.

## امکانات
- مسدودسازی اپ و سایت
- سهمیه روزانه، هفتگی و ماهانه (هفته از شنبه، ماه شمسی) با نوار «استفاده‌شده / مانده»
- مسدودی در بازه ساعتی مشخص
- مسدودی کامل تا تاریخ و ساعت مشخص
- تأیید چهارمرحله‌ای قبل از ثبت هر قانون
- قانون ثبت‌شده دکمه حذف یا ویرایش ندارد

## نصب
1. از تب **Actions** آخرین build موفق را باز کن و **BlockerJ-apk** را دانلود کن.
2. فایل zip را باز و APK را نصب کن.
3. در برنامه «فعال‌سازی» را بزن و سرویس دسترس‌پذیری BlockerJ را روشن کن.

### اگر پیام «Restricted setting» آمد
1. **OK** را بزن.
2. برو به **Settings ← Apps ← BlockerJ**.
3. منوی **⋮** و سپس **Allow restricted settings** را بزن.
4. دوباره سرویس را روشن کن.

### شیائومی
مجوز «نمایش پنجره در پس‌زمینه» را بده و محدودیت باتری را بردار.

## محدودیت‌ها
- **Force stop** یا **Clear data** محدودیت را دور می‌زند.
- تشخیص سایت فقط در Chrome، Brave، Edge، Firefox و Samsung Internet در نظر گرفته شده و ممکن است در بعضی نسخه‌ها کار نکند.
- امضای APK آزمایشی در هر build فرق می‌کند؛ برای نصب نسخه جدید باید قبلی حذف شود و قانون‌ها پاک می‌شوند.

## GitHub Actions
- `build.yml`: با هر push روی `main` فایل APK می‌سازد.
- `cleanup.yml`: تقریباً هر ۳ روز اجراها و APKهای قدیمی‌تر از ۳ روز را پاک می‌کند.

</div>
