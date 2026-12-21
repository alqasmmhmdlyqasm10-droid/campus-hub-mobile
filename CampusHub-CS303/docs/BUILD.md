# من السورس إلى جهاز العرض

المتطلبات التي استُخدمت على Windows هي Android SDK 36 وBuild Tools 36.0.0 وJDK 21 وGradle 8.14.3 وNode.js 26. يضبط المشروع JVM target 17. ملفات settings.gradle وapp/build.gradle تضبط AGP وKotlin وKSP وCompose وRoom. حدّد ANDROID_HOME وJAVA_HOME محلياً. لا ترفع local.properties.

من جذر المشروع باستخدام PowerShell:

```powershell
cd server
npm ci --ignore-scripts --no-audit --no-fund
npm test
cd ..
.\gradlew.bat :app:assembleStudentsRelease :app:assembleFacultyRelease :app:testStudentsReleaseUnitTest
```

إذا لم يكن gradle على PATH استخدم المسار الكامل لملف gradle.bat من توزيع 8.14.3 أو افتح المشروع في Android Studio وحدد التوزيع المحلي. بعد تنزيل التبعيات يمكن إضافة --offline. لا ترفع ملفات التخزين المؤقت. البناء الأول يحتاج مستودعات Google وMaven Central وGradle Plugins وnpm، وليس خادم الجامعة.

الناتج تحت app/build/outputs/apk في مجلد release لكل نكهة. APK غير الموقع لا يثبت. على جهاز مالك الهوية فقط، حدد مسارات الأدوات والمتغيرات ثم نفذ لكل ملف:

```powershell
& $zipalign -c 4 $unsigned
& $apksigner sign --ks $keystore --out $signed $unsigned
& $apksigner verify --verbose $signed
```

لا تكتب كلمة مرور المخزن في ملف أو git. لتحديث 2.0 استخدم نفس شهادة التوقيع وراجع رقم البناء. احتفظ باسمَي الحزم المعزولين. إصدارات العرض الموقّعة محلياً ليست نسخ متجر.

يمكن تجربة API دون هاتف أو APK عبر npm test. من الهاتف يلزم تطابق عنوان الهوتسبوت مع BuildConfig.BASE_URL وlocal_network.xml وserver/main.mjs وStart.ps1 وQR. لا تفتح الخدمة للإنترنت.

