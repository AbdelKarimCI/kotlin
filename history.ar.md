# تاريخ المستودع

يوثق هذا المستند محتوى ملف README لكل التزام في مستودع `kotlin` كما كان في تلك المراجعة.

## 2024-11-30 | kotlin-2.1

### مجموعة تطبيقات الفوترة بكوتلن
تقوم هذه النسخة بترقية المكدس إلى Kotlin 2.1.0 و Gradle 8.10 و Android Gradle Plugin 8.7.2 مع آخر مكتبات نوفمبر 2024. كما تضيف انتقالًا مركزيًا لحالات الفواتير عبر `InvoiceStatusChange`، ومسارًا مخصصًا `PATCH /api/invoices/{id}/status`، بالإضافة إلى اختبارات انحدار حول تدفقات `BillingResult` المشتركة.

#### المتطلبات
- JDK 17 (المتغير `JAVA_HOME`)، وGradle 8.10 أو Android Studio Koala/Ladybug.
- Android Studio Koala/Ladybug (إصدار AGP 8.7.2) مع SDK 34 وجهاز/محاكي يبدأ من API 21.
- Node.js 20 أو أحدث لهدف Kotlin/JS، ومتصفح Chromium أو Firefox حديث لتطبيق الويب.

#### هيكل المشروع
- `billing-domain`: مكتبات serialization 1.7.2، coroutines 1.9.0، datetime 0.6.1، مع الكيان الجديد `InvoiceStatusChange` واختبارات كوتلن داعمة.
- `billing-api`: خادم Ktor 2.3.10 يوفّر CRUD ولقطات snapshot والخلاصات summary والمسار الجديد `PATCH /api/invoices/{id}/status`.
- `billing-console`: واجهة أوامر kotlinx-cli 0.3.6 حيث يقوم الأمر `invoice-update` بالتحويل مباشرة إلى تغيير الحالة.
- `billing-desktop`: تطبيق Swing مع حوار مخصص لتعديل الحالة دون إعادة إرسال بنود الفاتورة.
- `billing-web`: تطبيق SPA بـ Kotlin/JS مع زر «تحديث الحالة» الذي يستدعي مسار الـ PATCH.
- `app`: تطبيق Android (Core KTX 1.15.0، Lifecycle 2.8.4، Activity 1.9.2، coroutines-android 1.9.0) يوفّر عنصر اختيار `InvoiceStatus`.

#### التطبيقات والأوامر
- API: تنفيذ `./gradlew :billing-api:run` ثم زيارة `http://localhost:8080` (Swagger، عمليات CRUD، snapshot، summary، وتحديث الحالة).
- Web: تنفيذ `./gradlew :billing-web:browserDevelopmentRun` ثم زيارة `http://localhost:8081` (نماذج CRUD مع زر الحالة).
- Console: `./gradlew :billing-console:run --args="invoice-update --id <ID> --status PAID"` إلى جانب أوامر CRUD والتفاصيل المعتادة.
- Desktop: `./gradlew :billing-desktop:run` (ألسنة، بنود فواتير، تبديل سريع للحالة).
- Android: فتح مجلد `app/`، إعداد `http://10.0.2.2:8080`، واستخدام عنصر `InvoiceStatus` لتعليم الفواتير كمُرسلة أو مدفوعة.

#### أبرز ما في Kotlin 2.1
- Kotlin 2.1.0، Gradle 8.10، AGP 8.7.2، Ktor 2.3.10، serialization 1.7.2، coroutines 1.9.0.
- الدالة `BillingService.updateInvoiceStatus` مع اختبارات وحدية تتحقق من الانتقالات المسموح بها والمرفوضة.
- تحديث الوثائق (المتطلبات، الأوامر، دليل التحقق) والتنبيه إلى ضرورة تهيئة `JAVA_HOME` (جافا 17).

## 2024-07-25 | kotlin-2.0

### مجموعة تطبيقات الفوترة في Kotlin
ترحيل المكدس إلى Kotlin 2.0.0 وGradle 8.7 وAndroid Gradle Plugin 8.5.0 وتحديثات مكتبة يوليو 2024 مع الحفاظ على عمليات التحقق من صحة `BillingResult` المشتركة عبر كل واجهة مستخدم (واجهة برمجة التطبيقات، والويب، ووحدة التحكم، وسطح المكتب، وAndroid).

#### المتطلبات الأساسية
- JDK 17 مع تكوين `JAVA_HOME`، بالإضافة إلى Gradle 8.7 أو Android Studio Koala Features Drop.
- Android Studio Koala (AGP 8.5.0) مع SDK 34 وجهاز أو محاكي API 21+. 
- Node.js 18+ لهدف Kotlin/JS ومتصفح Chromium أو Firefox حديث.

#### هيكل المشروع
- `billing-domain`: التسلسل 1.6.3، Coroutines 1.8.1، kotlinx-datetime 0.5.0، DSL لمستقبل السياق `issueInvoice`، ملخصات مدعومة بـ `InvoiceStatus.entries`.
- `billing-api`: Ktor 2.3.7 (Resources، ContentNegotiation، StatusPages، CORS، CallLogging، OpenAPI، SwaggerUI) التي تخدم نقاط نهاية CRUD، واللقطات، والملخص، وتدفقات الفواتير السريعة.
- `billing-console`: Kotlin CLI مدعوم من kotlinx-cli 0.3.6 مع أوامر فرعية CRUD/detail وتعليقات `BillingResult` المشتركة.
- `billing-desktop`: واجهة مستخدم Swing تعمل على coroutines 1.8.1 مع علامات تبويب الكيانات ومحررات النوافذ وإدارة أسطر الفواتير.
- `billing-web`: Kotlin/JS IR SPA (kotlinx-html 0.11.0، serialization 1.6.3، coroutines 1.8.1) يوفر نماذج CRUD، وعنوان URL الأساسي لواجهة برمجة التطبيقات وعرض أخطاء واجهة برمجة التطبيقات.
- `app`: عميل Android يستهدف/يبني 34 مع Core KTX 1.13.1 وAppCompat 1.7.0 وLifecycle 2.8.2 وActivity KTX 1.9.0 وMaterial 1.12.0 وcoroutines-android 1.8.1.

#### التطبيقات والأوامر
- واجهة برمجة التطبيقات: `./gradlew :billing-api:run` -> `http://localhost:8080` (`/health`، `/openapi`، `/swagger`، CRUD، لقطة، ملخص، إنشاء فاتورة سريع).
- الويب: `./gradlew :billing-web:browserDevelopmentRun` -> `http://localhost:8081`.
- وحدة التحكم: `./gradlew :billing-console:run --args="create-invoice ..."`, `client-crud`, `detail-crud`, إلخ.
- سطح المكتب: `./gradlew :billing-desktop:run` (علامات التبويب، إدارة الأسطر، ملاحظات التحقق).
- Android: افتح `app/` في Android Studio Koala+، واستخدم `http://10.0.2.2:8080`.

#### أبرز مميزات كوتلين 2.0
- Kotlin 2.0.0 (مترجم K2)، AGP 8.5.0 وإصدار Gradle 8.7 المجمع.
- تحديث المكتبة عبر المكدس: Ktor 2.3.7، kotlinx-serialization 1.6.3، coroutines 1.8.1، kotlinx-datetime 0.5.0، kotlinx-cli 0.3.6، kotlinx-html 0.11.0، Material 1.12.0.
- ملخصات مدفوعة `InvoiceStatus.entries` للحفاظ على لوحات حالة محدثة حتى بدون فواتير.
- وثائق محدثة تغطي المتطلبات الأساسية والأوامر وتدفقات التحقق المشتركة.

#### تصديق
1. ابدأ `./gradlew :billing-api:run` وتحقق من `/health`.
2. قم بإنشاء منتج وعميل عبر CLI أو واجهة الويب.
3. أصدر فاتورة (سطح المكتب أو CLI) ثم أدِر أسطرها من الويب/سطح المكتب/CLI.
4. احذف سطرًا وتأكد من أن الإجماليات وملخص الحالة يتم تحديثهما تلقائيًا.
5. قم بزيارة Swagger وواجهة SPA للتحقق من السيناريو الكامل.

## 2023-08-28 | kotlin-1.9

### حزمة تطبيقات الفوترة بكوتلن
تمت ترقية المشروع بالكامل إلى Kotlin 1.9.10 وJava 17 وGradle 8 وAndroid Gradle Plugin 8.1.1. تم تقديم بنية `BillingResult` المشتركة لتوحيد التحقق ومعالجة الأخطاء عبر واجهة REST وتطبيق الويب وواجهة الأوامر وتطبيق سطح المكتب وتطبيق Android.

#### المتطلبات المسبقة
- تثبيت JDK 17 (مطلوب من قبل Gradle 8 وKtor وSwing وAGP 8.1.x).
- Gradle 8.x أو Android Studio Hedgehog/Giraffe مع مزامنة تلقائية للـ wrapper.
- Android Studio Hedgehog مع حزمة SDK 33 واستهداف API 21 أو أعلى.
- Node.js 18 أو أحدث من أجل هدف Kotlin/JS.
- متصفح Chromium أو Firefox حديث لتجربة تطبيق الويب.

#### بنية المشروع
- `billing-domain`: يستخدم kotlinx-serialization 1.5.1 وcoroutines 1.7.3 وkotlinx-datetime 0.4.1 مع كائنات البيانات `BillingResult` ودوال التحقق التصريحية `validate { ... }` وDSL `issueInvoice { ... }` المعتمد على context receiver.
- `billing-api`: خادم Ktor 2.3.3 (Resources وContentNegotiation وStatusPages وCORS وCallLogging وOpenAPI وSwaggerUI) يوفر مسارات CRUD للعملاء والمنتجات والفواتير وتفاصيل الفاتورة، إلى جانب `/api/snapshot` و`/api/invoices/summary/status` وإصدار الفاتورة السريع.
- `billing-console`: أوامر `kotlinx-cli` 0.3.5 تعكس عمليات التحقق المشتركة وتعرض أخطاء `BillingResult` في سيناريوهات CRUD وتفاصيل الفواتير.
- `billing-desktop`: واجهة Swing بألسنة لكل كيان، ونوافذ حوارية، وإدارة لتفاصيل الفواتير، وتغذية راجعة فورية تعتمد على `BillingResult`.
- `billing-web`: تطبيق Kotlin/JS IR (kotlinx-html 0.9.1 وcoroutines 1.7.3 وserialization 1.5.1) يقدم نماذج CRUD، وتخزين عنوان الخادم، واختصارًا نحو Swagger، وعرض قوائم الأخطاء القادمة من API.
- `app`: وحدة Android (compile/target 33، وCore KTX 1.10.1، وAppCompat 1.6.1، وLifecycle 2.6.1، وMaterial 1.9.0، وcoroutines-android 1.7.3) مع قوائم قابلة لإعادة الاستخدام، وحوارات CRUD، وتدفقات تفاصيل الفاتورة المدعومة بالتحقق المشترك.

#### التطبيقات والأوامر
- API: تنفيذ `./gradlew :billing-api:run` للوصول إلى `http://localhost:8080` (مسارات `/api/health` و`/openapi` وواجهة Swagger على `/swagger` وعمليات CRUD كاملة بالإضافة إلى snapshot/summary والإنشاء السريع للفواتير).
- الويب: `./gradlew :billing-web:browserDevelopmentRun` للوصول إلى `http://localhost:8081` (نماذج CRUD، إدارة تفاصيل الفواتير، عرض الأخطاء، اختصار Swagger).
- سطر الأوامر: `./gradlew :billing-console:run --args="client-crud --action CREATE --name \"Client Demo\" --email demo@example.com"` مع أوامر `detail-crud` و`create-invoice` و`summary` وغيرها.
- سطح المكتب: `./gradlew :billing-desktop:run` لإدارة العملاء والمنتجات والفواتير، وتحرير تفاصيل الفاتورة، ومراجعة رسائل التحقق.
- Android: فتح مجلد `app/` في Android Studio Hedgehog+، استخدام العنوان الأساسي `http://10.0.2.2:8080`، التبديل بين أوضاع العملاء/المنتجات/الفواتير وتجربة حوارات CRUD.

#### أبرز ما في Kotlin 1.9
- Kotlin 1.9.10 وJava 17 على جميع الوحدات مع AGP 8.1.1 وGradle 8 wrapper.
- كائنات البيانات `BillingResult` وDSL التحقق المطبوع يتم استهلاكهما بشكل موحد في كل التطبيقات.
- Ktor 2.3.3 مع تكامل OpenAPI/Swagger واستجابات `ErrorResponse.errors` موحدة.
- تحديث مكدس Kotlin/JS (kotlinx-html 0.9.1 وserialization 1.5.1 وcoroutines 1.7.3) مع عرض متعدد للأخطاء داخل المتصفح.
- تحديثات لواجهة الأوامر وسطح المكتب لمواكبة التحقق الجديد، وترقية Android إلى Material 1.9.0 وأحدث مكتبات AndroidX.

#### التحقق
1. تشغيل `./gradlew :billing-api:run`.
2. إنشاء منتج عبر `product-crud`، ثم إنشاء عميل (CLI أو الويب أو Android).
3. إصدار فاتورة (`create-invoice` أو تطبيق سطح المكتب) وإضافة تفاصيل من الويب أو سطح المكتب.
4. إزالة سطر (`detail-crud` أو الويب) والتحقق من تحديث الإجماليات تلقائيًا.
5. زيارة `http://localhost:8080/swagger` و`http://localhost:8081` للتحقق من السيناريو الكامل.

## 2023-01-30 | kotlin-1.8

### حزمة تطبيقات الفوترة بكوتلن
تمت الترقية إلى Kotlin 1.8.0 وKtor 2.2.2 وAndroid Gradle Plugin 7.4.0. أضافت هذه النسخة تغطية CRUD كاملة (بما في ذلك تفاصيل الفواتير) على واجهات REST وواجهة الأوامر وواجهات الويب وسطح المكتب وتطبيق Android.

#### المتطلبات المسبقة
- تثبيت JDK 11 وGradle 7.4 أو Android Studio Flamingo.
- Android SDK 33 (API 21 وأعلى) وNode.js 16 أو أحدث من أجل Kotlin/JS.

#### بنية المشروع
- `billing-domain`: يعتمد على Serialization 1.4.1 وCoroutines 1.6.4 وkotlinx-datetime 0.4.0 مع مستودع في الذاكرة وDSL `issueInvoice`.
- `billing-api`: مبني على Ktor 2.2.2 (إدارة العملاء والمنتجات والفواتير، المسارات `/api/details` و`/api/snapshot` وملخص الحالة وDSL الفاتورة السريعة).
- `billing-console`: أوامر CRUD جديدة (`client-crud`, `product-crud`, `invoice-update`, `invoice-delete`, `invoice-details`, `detail-crud`) باستخدام `enumEntries()` و`InvoiceStatus.entries`.
- `billing-desktop`: واجهة Swing بنوافذ حوارية لكل عمليات CRUD، مع ذاكرة مؤقتة للاختيارات وملخص حي.
- `billing-web`: تطبيق Kotlin/JS IR (kotlinx-html 0.8.0، coroutines 1.6.4، serialization 1.4.1) مع نماذج CRUD عبر استدعاءات fetch.
- `app`: تطبيق Android (compile/target 33، Core KTX 1.9.0، AppCompat 1.6.0، Lifecycle 2.5.1، coroutines-android 1.6.4) مع أوضاع متعددة الكيانات وحوارات CRUD.

#### التطبيقات والأوامر
- API: تنفيذ `./gradlew :billing-api:run` (الخادم على `http://localhost:8080`، المسارات `GET /api/health`, `/api/details`, `/api/invoices/summary/status`, `/api/snapshot`).
- الويب: `./gradlew :billing-web:browserDevelopmentRun` (اختبار الحالة وتشغيل النماذج).
- سطر الأوامر: `./gradlew :billing-console:run --args="client-crud --action CREATE --name Demo --email demo@example.com"`.
- سطح المكتب: `./gradlew :billing-desktop:run` (أزرار التحديث/الإضافة/التعديل/الحذف وإدارة تفاصيل الفواتير).
- Android: استخدام عنوان الأساس `http://10.0.2.2:8080` مع أزرار التغيير بين الأوضاع وحوارات CRUD لكل كيان.

#### أبرز ما في Kotlin 1.8
- استقرار الـ context receivers داخل DSL المشترك `issueInvoice`.
- استعمال `enumEntries()` و`Enum.entries` في تدفقات العمل الخاصة بالواجهة النصية وسطح المكتب.
- تحديث Ktor 2.2.2 وkotlinx-datetime 0.4.0 وkotlinx-serialization 1.4.1 وcoroutines 1.6.4.
- اعتماد `LocalDate` (مع desugaring) على Android و`MutableStateFlow` لحساب الإجماليات بصورة آنية.

#### التحقق
1. تشغيل `:billing-api:run`.
2. استخدام أمر CLI `detail-crud` لإضافة سطر ثم `summary`.
3. تشغيل `browserDevelopmentRun` لاختبار النماذج على الويب.
4. في سطح المكتب (Swing): إضافة/حذف تفاصيل الفاتورة.
5. في Android: التبديل بين أوضاع المنتجات/الفواتير وتجربة حوارات CRUD.

## 2022-06-15 | kotlin-1.7

### حزمة تطبيقات كوتلن للفوترة (2022)
ترقية إلى Kotlin 1.7.0 وAndroid Gradle Plugin 7.2.1 وKtor 2.0.2 مع DSL جديد `issueInvoice` يستفيد من context receivers لإبراز مزايا كوتلن لعام 2022.

#### المتطلبات الأساسية
- JDK 11 وGradle 7.4 / Android Studio Chipmunk 2021.2.1.
- حزمة تطوير أندرويد SDK 32 مع محاكي أو جهاز يعمل بإصدار API 21 أو أحدث.
- Node.js 16 أو أحدث لتشغيل هدف Kotlin/JS.

#### بنية المشروع
- `billing-domain`: يستخدم kotlinx-serialization 1.3.3 وcoroutines 1.6.2 وkotlinx-datetime 0.3.2 مع DSL مخصص لإنشاء الفواتير.
- `billing-api`: خادم Ktor 2.0.2 (Netty وResources وContentNegotiation JSON وCORS وLogback 1.2.11) مع المسار `POST /api/invoices/{clientId}/quick`.
- `billing-console`: أداة سطر أوامر تعتمد على `issueInvoice`.
- `billing-desktop`: تطبيق Swing بملخص فوري وخيار إنشاء فاتورة تجريبية.
- `billing-web`: واجهة Kotlin/JS (IR) مع kotlinx-html 0.8.0 وkotlinx-serialization 1.3.3.
- `app`: تطبيق أندرويد SDK 32 (Core KTX 1.8.0 وAppCompat 1.4.2 وLifecycle 2.5.0 وcoroutines-android 1.6.2) مزود بزر "Afficher resume".

#### التطبيقات والأوامر
- API: الأمر `./gradlew :billing-api:run`.
- الويب: `./gradlew :billing-web:browserDevelopmentRun`.
- سطر الأوامر: `./gradlew :billing-console:run --args="create-invoice ..."`.
- سطح المكتب: `./gradlew :billing-desktop:run`.
- أندرويد: استخدام العنوان `http://10.0.2.2:8080` لتنفيذ عمليات CRUD مع الملخص.

#### مستجدات Kotlin 1.7
- Context receivers (نسخة معاينة) ضمن DSL `issueInvoice`.
- تحديث منظومة Ktor 2.0.2 وkotlinx-datetime 0.3.2 وkotlinx-serialization 1.3.3 وcoroutines 1.6.2.
- تحديث مكتبات AndroidX (Core KTX 1.8.0 وLifecycle 2.5.0).

#### التحقق
1. تشغيل `:billing-api:run`.
2. تنفيذ أمر CLI `create-invoice` ثم `summary`.
3. استخدام تطبيق الويب Kotlin/JS وتطبيق Swing لمراقبة الملخص والفواتير.
4. تجربة زر الملخص داخل تطبيق أندرويد.

## 2021-12-02 | kotlin-1.6

### حزمة تطبيقات كوتلن للفوترة
تحديث جذري إلى Kotlin 1.6.0 و Android Gradle Plugin 7.0.4 مع تحويل المشروع إلى مستودع متعدد التطبيقات (واجهة برمجية Ktor، واجهة ويب Kotlin/JS، تطبيق سطح مكتب Swing، أداة سطر أوامر، وتطبيق أندرويد) تعتمد جميعها على طبقة نطاق مشتركة للفوترة.

#### المتطلبات الأساسية
- JDK 11 و Gradle 7.0.x / Android Studio Arctic Fox 2020.3.1.
- حزمة تطوير أندرويد SDK 31 ومحاكي أو جهاز يعمل بإصدار API 21 على الأقل.
- Node.js 14 أو أحدث لتشغيل هدف Kotlin/JS.

#### هيكل المشروع
- `billing-domain`: نماذج العملاء/المنتجات/الفواتير، مستودع في الذاكرة، خدمة `BillingService`، مكتبة serialization 1.3.1 و coroutines 1.5.2.
- `billing-api`: خادم REST مبني على Ktor 1.6.4 (Netty، تفاوض JSON، CORS، Logback).
- `billing-console`: أداة CLI باستخدام kotlinx-cli لعرض القوائم، استخراج الملخصات وإنشاء فواتير.
- `billing-desktop`: واجهة Swing تعتمد على Dispatchers.Swing لتحديث القوائم وإنشاء فواتير تجريبية.
- `billing-web`: واجهة ويب Kotlin/JS (IR) مع kotlinx-html و `window.fetch` للتعامل مع واجهة Ktor.
- `app`: تطبيق أندرويد (compile/target 31، Core KTX 1.7.0، AppCompat 1.4.0، Lifecycle 2.4.0، coroutines-android 1.5.2، دعم Java 11 desugaring) مبني بكوتلن 1.6.0.

#### التطبيقات والأوامر
- الواجهة البرمجية: `./gradlew :billing-api:run` → `http://localhost:8080`.
- سطر الأوامر: `./gradlew :billing-console:run --args="clients|products|invoices|summary|create-invoice ..."`.
- سطح المكتب: `./gradlew :billing-desktop:run`.
- الويب: `./gradlew :billing-web:browserDevelopmentRun` ثم فتح المتصفح.
- أندرويد: فتح مجلد `app` في Android Studio وتشغيل التطبيق (العنوان الافتراضي `http://10.0.2.2:8080`).

#### مستجدات Kotlin 1.6
- استخدام Kotlin 1.6.0 في كل الوحدات مع kotlinx-serialization 1.3.1 و coroutines 1.5.2.
- `@JvmInline value class` (`JsonString`) وتدفقات `Flow` من طبقة النطاق.
- مكتبات : Ktor 1.6.4، kotlinx-cli 0.3.4، kotlinx-html 0.7.3، Logback 1.2.7.

#### التحقق
1. تشغيل `:billing-api:run`.
2. استخدام أداة CLI (أمر `summary`)، أو واجهة الويب، أو تطبيق سطح المكتب لاختبار عمليات CRUD.
3. على أندرويد، تجربة إنشاء/تحديث/حذف العميل عبر الواجهة البرمجية المكتوبة بكوتلن.

## 2021-05-13 | kotlin-1.5

### تطبيق أندرويد بكوتلن لـ WebApiApp
هذا الإصدار يرفع المشروع إلى Kotlin 1.5.10 و Android Gradle Plugin 4.2.1 مع الحفاظ على التكامل مع خدمة .NET `WebApiApp`.

#### المتطلبات المسبقة
- Android Studio 4.2.1 (يتضمن Gradle 6.7.1)
- ملحق كوتلن 1.5.10
- Android SDK 30 (Android 11) مع أدوات البناء المطابقة
- خادم WebApiApp متاح (مثل `http://10.0.2.2:9000`) ورمز Bearer صالح عند الحاجة

#### بنية المشروع
- `build.gradle` (الجذر): Android Gradle Plugin 4.2.1، Kotlin 1.5.10 ومستودعات `google()` و`mavenCentral()` (`jcenter()` للقراءة فقط).
- `gradle.properties`: تفعّل AndroidX وJetifier، تفرض أسلوب الشفرة الرسمي لكوتلن وتضبط إعدادات JVM الخاصة بجرادل.
- `app/build.gradle`: مستوى ترجمة/استهداف SDK 30، حد أدنى 21، دعم ViewBinding، واعتماد `core-ktx:1.5.0`، `appcompat:1.3.0`، `lifecycle-runtime-ktx:2.3.1`، `kotlinx-coroutines-android:1.5.0`.
- `app/src/main/java/com/example/webapi/MainActivity.kt`: نشاط يستخدم ViewBinding و`lifecycleScope` لإدارة الـ coroutines.
- `app/src/main/java/com/example/webapi/WebApiClient.kt`: عميل `HttpURLConnection` مع `JsonString` مُعاد كتابته كـ `@JvmInline value class` لمعالجة JSON.

#### البدء
1. افتح المشروع بواسطة Android Studio 4.2.1.
2. ثبّت منصة Android 30 وأدوات البناء عبر مدير SDK.
3. نفّذ مزامنة Gradle لتنزيل مكتبات AndroidX، كوتلن 1.5.10 و`kotlinx-coroutines-android:1.5.0`.
4. شغّل التطبيق على محاكي أو جهاز أندرويد يعمل بواجهة برمجية لا تقل عن 21.

#### الاستخدام
- أدخل رابط الخدمة (`http://10.0.2.2:9000` من المحاكي) وأضف رمز Bearer إذا لزم الأمر.
- زر `Actualiser` يجلب العملاء المعروضين عبر `/api/clients`.
- اختيار عميل يملأ النموذج مسبقًا للتعديل أو الحذف.
- اكتب المعرّف والاسم والبريد الإلكتروني لإضافة عميل جديد.

#### ميزات Kotlin 1.5 المستخدمة
- اعتماد Kotlin 1.5.10 وStdlib 1.5 (مثل `buildList` وتحسينات `Result`).
- تحويل `JsonString` إلى `@JvmInline value class` لتغليف الاستجابات JSON دون كلفة إضافية.
- تحديث coroutines إلى `kotlinx-coroutines-android:1.5.0` لتحسين الإلغاء التعاوني وواجهات Flow.
- تحديث مكونات AndroidX (Core KTX 1.5.0، AppCompat 1.3.0، Lifecycle 2.3.1) لضمان التوافق مع Android 11.

#### ملاحظات تقنية
- يعتمد `WebApiClient` على `HttpURLConnection` و`org.json` لتجنب التبعيات الخارجية.
- يقوم `Dispatchers.IO` بعزل الاستدعاءات الشبكية بينما يتولى `lifecycleScope` إيقافها تلقائيًا مع دورة حياة النشاط.
- تظل الواجهة مبنية على `ListView` و`ArrayAdapter`، وهي مكونات متاحة عبر إصدارات أندرويد المستهدفة.

## 2020-09-08 | kotlin-1.4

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

## 2017-11-30 | kotlin-1.2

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

## 2017-03-24 | kotlin-1.1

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

## 2016-04-07 | kotlin-1.0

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

