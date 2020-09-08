## 2020-09-08 | kotlin-1-4

### تطبيق أندرويد بكوتلن لـ WebApiApp
هذا الإصدار يرفع المشروع إلى Kotlin 1.4.0 ويعتمد منظومة AndroidX مع الحفاظ على التكامل مع خدمة .NET WebApiApp.

#### المتطلبات المسبقة
- Android Studio 4.0.1 (يتضمن Gradle 6.1.1)
- ملحق كوتلن 1.4.0
- Android SDK 30 (Android 11) مع أدوات البناء المطابقة
- خادم WebApiApp متاح (مثل http://10.0.2.2:9000) ورمز Bearer صالح عند الحاجة

#### بنية المشروع
- build.gradle (الجذر): Android Gradle Plugin 4.0.1 وKotlin 1.4.0 مع المستودعات google() وjcenter() وmavenCentral().
- gradle.properties: تفعِّل AndroidX وJetifier وتفرض أسلوب الشفرة الرسمي لكوتلن وتزيد إعدادات JVM الخاصة بجرادل.
- app/build.gradle: مستوى ترجمة/استهداف SDK 30، حد أدنى 21، دعم ViewBinding، واعتماد lifecycle-runtime-ktx:2.2.0 وkotlinx-coroutines-android:1.3.9.
- app/src/main/java/com/example/webapi/MainActivity.kt: نشاط يعتمد ViewBinding وlifecycleScope.
- app/src/main/java/com/example/webapi/WebApiClient.kt: عميل HTTP مبني على HttpURLConnection.

#### البدء
1. افتح المشروع بواسطة Android Studio 4.0.1.
2. ثبِّت حزمة منصة Android 30 وأدوات البناء المطابقة من خلال مدير SDK.
3. نفّذ مزامنة Gradle لتنزيل مكتبات AndroidX وKotlin 1.4.0 وkotlinx-coroutines-android:1.3.9.
4. شغّل التطبيق على محاكي أو جهاز أندرويد يعمل بواجهة برمجية لا تقل عن 21.

#### الاستخدام
- أدخل رابط الخدمة (http://10.0.2.2:9000 من المحاكي) وأضف رمز Bearer إذا لزم الأمر.
- زر Actualiser يجلب العملاء المعروضين عبر /api/clients.
- اختيار عميل يملأ النموذج مسبقًا لتعديله أو حذفه.
- اكتب المعرّف والاسم والبريد الإلكتروني لإضافة عميل جديد.

#### ميزات Kotlin 1.4 المستخدمة
- Kotlin 1.4.0 مع الأسلوب الرسمي للشفرة والمخرجات المتوافقة مع Java 8.
- كوروتينات مستقرة (kotlinx-coroutines-android:1.3.9) مدارة بواسطة lifecycleScope وDispatchers.IO.
- ViewBinding بديلًا عن findViewById مدعومًا من Android Gradle Plugin 4.0.1.
- امتدادات KTX مثل isVisible وcore-ktx لتنظيف منطق الواجهة.

#### ملاحظات تقنية
- يعتمد WebApiClient على HttpURLConnection وorg.json المتاحين افتراضيًا على أندرويد.
- يعزل Dispatchers.IO العمليات المحجوبة، بينما يتولى lifecycleScope إيقافها تلقائيًا مع دورة حياة النشاط.
- تبقى الواجهة مبنية على ListView وArrayAdapter، وهي مكونات متاحة.

# تاريخ المستودع

يوثق هذا المستند محتوى ملف README لكل تحديث في مستودع `kotlin`.

## 2017-11-30 | a1b2c3d

### تطبيق Android بلغة Kotlin لخدمة WebApiApp
يحدث هذا الإصدار المشروع إلى Kotlin 1.2.0 ما زال التطبيق يستهلك خدمة .NET `WebApiApp` ويقدم واجهة لإدارة العملاء.

#### المتطلبات المسبقة
- Android Studio 3.0
- إضافة Kotlin بالإصدار 1.2.0
- Android SDK 26 (Android 8.0) وأدوات البناء 26.0.2
- خادم WebApiApp متاح عبر HTTP (مثل `http://10.0.2.2:9000`) ورمز Bearer صالح عند الحاجة

#### بنية المشروع
- `build.gradle` (الجذر): يضبط إضافة Android 3.0.0 وKotlin 1.2.0 مع مستودعات `google()` و`jcenter()`.
- `app/`: الوحدة الرئيسية للتطبيق
  - `app/build.gradle`: يطبق `com.android.application`، وينتقل إلى صيغة التبعيات `implementation`، ويضيف `kotlinx-coroutines-android:0.21`
  - `app/src/main/java/com/example/webapi/`: الشيفرة المكتوبة بـ Kotlin (`MainActivity` و`WebApiClient`)
  - `app/src/main/res/layout/activity_main.xml`: واجهة المستخدم

#### البدء
1. افتح المشروع باستخدام Android Studio 3.0 (يوصى بـ Gradle 4.1).
2. ثبّت SDK 26 وأدوات البناء 26.0.2 عبر مدير SDK.
3. نفّذ مزامنة لـ Gradle لجلب Kotlin 1.2.0 وحزمة `kotlinx-coroutines-android:0.21`.
4. شغّل التطبيق على محاكي أو جهاز Android (المستوى API 16 على الأقل).

#### الاستخدام
- أدخل عنوان الخدمة (`http://10.0.2.2:9000` من المحاكي) وأضف رمز Bearer عند الحاجة.
- اضغط على `Actualiser` لتحميل العملاء المتاحين عبر `/api/clients`.
- اختر أحد العملاء لملء النموذج وتعديله أو حذفه.
- املأ المعرف والاسم والبريد الإلكتروني لإنشاء عميل جديد.

#### ميزات Kotlin 1.2 المستخدمة
- التحديث إلى Kotlin 1.2.0 والاستفادة من إضافات المكتبة القياسية مثل `takeUnless` و`trimStart`/`trimEnd` إلى جانب `typealias` لتوثيق JSON.
- اعتماد `Dispatchers` في `kotlinx-coroutines`: حيث يتولى `Dispatchers.Default` تنفيذ العمل الخلفي وتُحافظ الواجهة على استجابتها.
- استعمال صيغة التبعيات `implementation` التي جاءت مع Android Gradle Plugin 3.0.0.

#### ملاحظات تقنية
- تعتمد الطلبات الشبكية على `HttpURLConnection` و`org.json` المتوفرتين افتراضيًا في Android.
- يتم إلغاء مهام الـ coroutine المرتبطة بواجهة المستخدم داخل `onDestroy` لمنع تسرب الموارد.
- تُنفذ العمليات الشبكية على `Dispatchers.Default` ثم تُطبّق النتائج على الواجهة باستخدام `launch(UI)`.

## 2017-03-24 | 5afa1b6

### تطبيق Android بلغة Kotlin لخدمة WebApiApp
تم تحديث هذا الإصدار إلى Kotlin 1.1.1 مع الحفاظ على تكامل الخدمة الخلفية `WebApiApp`.

#### المتطلبات المسبقة
- Android Studio 2.3
- إضافة Kotlin بالإصدار 1.1.1
- Android SDK 25 (Android 7.1) وأدوات البناء 25.0.2
- خادم WebApiApp متاح عبر HTTP (مثل `http://10.0.2.2:9000`) ورمز Bearer عند الحاجة

#### بنية المشروع
- `build.gradle` (الجذر): يفعّل إضافة Android 2.3.0 وKotlin 1.1.1
- `app/`: الوحدة الرئيسية للتطبيق
  - `app/build.gradle`: يطبق `com.android.application`، ويفعّل coroutines التجريبية، ويضيف `kotlinx-coroutines-android:0.12`
  - `app/src/main/java/com/example/webapi/`: الشيفرة المكتوبة بـ Kotlin (`MainActivity` و`WebApiClient`)
  - `app/src/main/res/layout/activity_main.xml`: واجهة المستخدم

#### البدء
1. افتح المشروع باستخدام Android Studio 2.3 (يتطلب Gradle 3.3 أو أحدث).
2. ثبّت SDK 25 وأدوات البناء 25.0.2 عبر مدير SDK.
3. نفّذ مزامنة لـ Gradle لجلب Kotlin 1.1.1 ومكتبة `kotlinx-coroutines`.
4. شغّل التطبيق على محاكي أو جهاز Android (المستوى API 16 على الأقل).

#### الاستخدام
- أدخل عنوان الخدمة (`http://10.0.2.2:9000` من المحاكي) وأضف رمز Bearer عند الحاجة (لم يعد هناك حاجة إلى تمرير `--token`).
- اضغط على `Actualiser` لاسترجاع العملاء المعروضين عبر `/api/clients`.
- اختر أحد العملاء لملء النموذج واستخدام `Mettre a jour` أو `Supprimer`.
- أدخل المعرف والاسم والبريد الإلكتروني ثم اضغط `Creer` لإضافة عميل.

#### ميزات Kotlin 1.1 المستخدمة
- coroutines تجريبية (`kotlinx-coroutines-android:0.12`) بدلاً من `AsyncTask` لتبسيط العمليات الشبكية.
- دوال الامتداد القياسية مثل `takeIf`/`takeUnless` و`trimStart`/`trimEnd` و`isBlank` و`getOrNull`.
- استعمال `typealias` لتوثيق تمثيل JSON.
- تفكيك كائنات `data class` عند عرض العناصر في القائمة.

#### تفاصيل تقنية
- الطلبات الشبكية تستخدم `HttpURLConnection` و`org.json` المتوفرتين ضمن Android.
- يتم إلغاء الـ coroutines المرتبطة بالسياق UI داخل `onDestroy` لمنع تسرب الذاكرة.
- يعتمد `CommonPool` على تنفيذ العمليات في الخلفية ثم تطبيق النتائج على الواجهة بواسطة `launch(UI)`.

#### الاختبارات
1. شغّل `WebApiApp` محليًا أو على خادم متاح.
2. شغّل التطبيق على جهاز أو محاكي بمستوى API 16 أو أعلى.
3. تحقق من عمليات CRUD (`Creer`، `Actualiser`، `Mettre a jour`، `Supprimer`) ومن عرض القائمة.

## 2016-04-07 | e1567ed

### تطبيق Android بلغة Kotlin لخدمة WebApiApp
يقدم هذا الإصدار الأولي واجهة لإدارة العملاء اعتمادًا على خدمة `WebApiApp`.

#### المتطلبات المسبقة
- Android Studio 2.1 (أو IntelliJ IDEA مع إضافة Android)
- إضافة Kotlin بالإصدار 1.0.1
- Android SDK 23 (Android 6.0) وأدوات البناء 23.0.3
- خادم WebApiApp متاح عبر HTTP (مثل `http://10.0.2.2:9000`) ورمز Bearer صالح إذا كانت الحماية مفعّلة

#### بنية المشروع
- `build.gradle` (الجذر): يضبط Gradle 2.x وإضافة Android 2.1.0 وKotlin 1.0.1
- `app/`: الوحدة الرئيسية للتطبيق
  - `app/build.gradle`: يطبق `com.android.application` و`kotlin-android`
  - `app/src/main/java/com/example/webapi/`: الشيفرة الأساسية (`MainActivity` و`WebApiClient`)
  - `app/src/main/res/layout/activity_main.xml`: واجهة المستخدم

#### البدء
1. افتح المجلد باستخدام Android Studio 2.1.
2. تأكد من تثبيت SDK 23 وأدوات البناء 23.0.3.
3. نفّذ مزامنة لـ Gradle؛ يتوقع المشروع وجود Gradle 2.10 أو أحدث.
4. شغّل التطبيق على محاكي أو جهاز Android (المستوى API 16 على الأقل).

#### الاستخدام
- أدخل عنوان الخدمة (`http://10.0.2.2:9000` من المحاكي) وأضف رمز Bearer إذا لزم الأمر.
- اضغط `Actualiser` لتحميل قائمة العملاء من `/api/clients`.
- اختيار عميل يملأ النموذج، ويمكن تعديل الحقول أو حذف السجل.
- استخدم `Creer` لإضافة عميل جديد (جميع الحقول مطلوبة).

#### تفاصيل تقنية
- تعتمد العمليات الشبكية على `HttpURLConnection`.
- تتم معالجة JSON عبر `org.json` المدمج في Android.
- يتم تنفيذ العمليات الشبكية داخل `AsyncTask` لتجنب العمل على خيط الواجهة مباشرةً.

#### الاختبارات
تشمل السيناريوهات تشغيل التطبيق على محاكي أو جهاز حقيقي مع خادم WebApiApp فعال، مع التأكد من توافق المسارات والكائن `ClientDto` (الحقول `Identifiant` و`Nom` و`Email`).
