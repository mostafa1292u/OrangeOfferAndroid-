# Orange Offer Android — GitHub Update Checker

بيانات المستودع المجهزة:
- GitHub owner: `mostafa1292u`
- Repository: `OrangeOfferAndroid`
- Package: `com.orangeoffer.mo`

## مهم
هذه الحزمة تحتوي ملفات نظام فحص التحديثات، وليست نسخة كاملة من تطبيق Orange الأصلي؛ لم يكن مشروع Android الأصلي متاحًا في هذه المحادثة لإضافة الملفات إليه أو اختبار البناء. انسخ الملفات إلى المشروع الموجود لديك في المسارات الموضحة.

## 1) انسخ الملفات
انسخ:
- `app/src/main/java/com/orangeoffer/mo/updates/GitHubUpdateWorker.java`
- `app/src/main/java/com/orangeoffer/mo/updates/UpdateScheduler.java`

إلى نفس المسارات في مشروع Android Studio. تأكد أن `namespace` و`applicationId` في `app/build.gradle` هما:
`com.orangeoffer.mo`

## 2) Gradle
أضف السطرين الموجودين في `app/build.gradle.dependencies-snippet.txt` داخل `dependencies { }` في ملف app/build.gradle. لا تستبدل الملف كاملًا.

تأكد أن `google()` و`mavenCentral()` موجودان في repositories، وأن `compileSdk` لا يقل عن 33.

## 3) Manifest
أضف الصلاحيتين الموجودتين في `app/src/main/AndroidManifest.updater-snippet.xml` مباشرة تحت `<manifest>` في ملف `app/src/main/AndroidManifest.xml`.

## 4) MainActivity
ادمج الاستيرادات والكود من `MainActivity.integration.txt` في MainActivity.java:
- الاستيرادات أعلى الملف.
- `UpdateScheduler.schedule(this);` وطلب إذن الإشعارات داخل `onCreate()` بعد `setContentView()`.

لا تنشئ MainActivity جديدة إذا كان عندك واحدة؛ أضف الأسطر إلى الموجودة.

## 5) إعداد GitHub Releases
1. أنشئ المستودع `mostafa1292u/OrangeOfferAndroid`.
2. اجعل المستودع Public إذا أردت أن يقرأ التطبيق GitHub Releases دون Token. لا تضع GitHub Token داخل APK.
3. أنشئ إصدارًا من تبويب Releases، مثل `v1.0.1`.
4. ارفع ملف APK الموقّع كـ asset في الإصدار.
5. ارفع إصدارًا جديدًا في كل مرة تزيد فيها `versionName` و`versionCode`.

رابط API الذي يقرأه التطبيق:
`https://api.github.com/repos/mostafa1292u/OrangeOfferAndroid/releases/latest`

## 6) كيف يعمل
- يفحص التطبيق عند فتحه.
- يطلب فحصًا دوريًا كل 15 دقيقة كحد أدنى.
- إذا كان `tag_name` أحدث من `BuildConfig.VERSION_NAME`، يعرض إشعارًا مرة واحدة لكل إصدار.
- الضغط على الإشعار يفتح صفحة GitHub Release لتنزيل APK وتثبيته يدويًا.

## 7) قيود Android
- Android 13+ يحتاج موافقة المستخدم على إذن الإشعارات.
- WorkManager قد يؤخر الفحص بسبب Doze وتوفير البطارية؛ 15 دقيقة حد أدنى وليس توقيتًا مضمونًا.
- Android لا يسمح بتثبيت APK بصمت لتطبيق عادي. المستخدم يوافق على التثبيت، وقد يحتاج السماح بالتثبيت من مصدر التطبيق/المتصفح.
- يجب توقيع كل إصدار بنفس مفتاح التوقيع السابق وبنفس `applicationId` حتى يقبله Android كتحديث.
- المقارنة تعتمد على أرقام `versionName` مثل `1.0.2` و`1.1.0`. اجعل `tag_name` بصيغة `v1.0.2`.

## ملاحظة
هذا النظام يعرض تنبيهًا ويفتح صفحة الإصدار. لا ينزّل APK أو يثبته تلقائيًا. لا يمكن التحقق من توافقه أو نجاح البناء قبل دمجه مع مشروع Android الأصلي.
