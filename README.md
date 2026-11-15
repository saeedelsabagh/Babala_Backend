# BABALA Backend — SaaS API

الواجهة: [Babala_Frontend](https://github.com/saeedelsabagh/Babala_Frontend). إعدادات الأسرار والنشر موضحة في [SECURITY.md](SECURITY.md).

النشر المجاني للتجربة موضح في [DEPLOY_RENDER.md](DEPLOY_RENDER.md): باك Render Free وقاعدة خارجية متوافقة مع MySQL. ملف Blueprint لا ينشئ خدمة قاعدة بيانات أو قرصاً مدفوعاً.

Java 17 / Spring Boot 4.1.2 / MySQL. كل شركة حساب مستقل وكود فريد، والعميل يستطيع التعامل مع أكثر من شركة.

## ترتيب الملفات

- `entity/`: الجداول والعلاقات، بما فيها الشكاوى وجلسات الدخول.
- `repository/`: الوصول إلى قاعدة البيانات. الاستعلامات الخاصة بالتاجر تحتوي على `merchantId`.
- `service/`: منطق التشغيل والمعاملات. لا توجد interfaces إضافية أو طبقات غير مطلوبة.
- `controller/`: مسارات REST والتحقق من الطلبات و`@PreAuthorize`.
- `dto/`: طلبات واستجابات مستقلة عن الـ entities. لا ترجع الـ APIs كلمة المرور أو JPA entities.
- `security/`: JWT، الكوكي، تحميل المستخدم، تشفير كلمة المرور، تحديد محاولات الدخول، وخصوصية العميل.
- `exception/`: الأخطاء الموحدة: 400 و401 و403 و404 و409 و429 و500.
- `config/`: إعداد الكاش.
- `src/main/resources/db/migration/`: إنشاء المخطط وتحديثه باستخدام Flyway.

## التشغيل

أنشئ قاعدة MySQL فارغة بترميز `utf8mb4` وcollation غير حساس لحالة الحروف، مثل `utf8mb4_0900_ai_ci`.
اضبط متغيرات البيئة، ثم شغّل `mvn spring-boot:run` من هذا المجلد:

```powershell
$env:DB_URL='jdbc:mysql://localhost:3306/babala_db'
$env:DB_USERNAME='your_database_user'
$env:DB_PASSWORD='your_database_password'
$env:JWT_SECRET=[Convert]::ToBase64String([System.Security.Cryptography.RandomNumberGenerator]::GetBytes(48))
mvn spring-boot:run
```

احتفظ بمفتاح JWT ثابت في إعدادات الخادم حتى تظل الجلسات صالحة بعد إعادة التشغيل. لا تحفظه في Git. المنفذ الافتراضي 8081. في HTTPS اضبط `SECURE_COOKIES=true`. اضبط `CORS_ALLOWED_ORIGINS` على عناوين الواجهة المسموح بها.

Flyway يشغل V1 ثم V2؛ Hibernate يستخدم `validate`. قاعدة قديمة بدون سجل Flyway تحتاج مراجعة وترحيل صريح، وليس تفعيل baseline تلقائياً. V1 لم يتغير، وV2 يضيف الحقول والوظائف الجديدة.

## دورة العمل

1. يسجل العميل بياناته وعنوانه من مسار customer، أو يسجل صاحب الشركة من مسار merchant. دور الحساب يحدده المسار ولا يرسله العميل.
2. كود الشركة يولد من السيرفر ويحميه unique index.
3. العميل يبحث بالكود أو بداية اسم الشركة، ثم يجلب صفحة من منتجاتها.
4. يرسل IDs المنتجات والكميات وطريقة الاستلام. السعر والإجمالي يحسبان في السيرفر.
5. الشحن يقبل عنواناً محفوظاً يملكه العميل، أو نص عنوان جديد. الاستلام لا يقبل عنوان شحن.
6. إنشاء الطلب وخصم المخزون وحركاته وعلاقة العميل بالتاجر والإشعارات تتم داخل transaction واحدة.
7. بيانات العميل الكاملة تظهر فقط للتاجر الذي لديه تعامل مسجل معه.

## الصلاحيات والتزامن

JWT مخزن في cookie من نوع HttpOnly، مع CSRF token لطلبات التعديل. يدعم أيضاً Bearer token، مع بقاء CSRF مفعلاً. كلمات المرور مشفرة باستخدام BCrypt. تسجيل الخروج يلغي جلسة JWT فعلياً في قاعدة البيانات؛ لا يكتفي بمسح الكوكي. يمكن فتح عدة جلسات للحساب نفسه.

`@PreAuthorize` يتحقق من الأدوار، والخدمات تتحقق من ملكية البيانات. ليس ممكناً تعديل شركة أخرى بتغيير رقمها في URL. `CustomerPrivacyAccess` يتحقق من علاقة العميل بالتاجر قبل عرض بياناته.

المخزون يقفل أثناء الخصم، وترتب أقفال المنتجات حسب ID لتقليل deadlocks. تعديل الطلب أو المخزون أو الشكوى يتطلب `version` الحالية؛ التعديل القديم يرجع 409. إلغاء الطلب يعيد المخزون مرة واحدة. الشحن ينشأ عند انتقال طلب SHIPPING إلى SHIPPED؛ طلب PICKUP لا يسمح بحالة SHIPPED.

## Pagination والبحث والكاش

كل قوائم الـ API تعيد `PageResponse` محسوبة من قاعدة البيانات: `page` يبدأ من صفر و`size` من 1 إلى 100. لا يجلب الباك إند كل الصفوف ثم يقسمها في الذاكرة. الإحصائيات تجميع SQL لفترة محددة.

البحث بالأسماء هو **بحث ببداية النص** حتى يمكن استخدام index؛ البحث بكود الشركة مطابق تماماً. البحث بالـ ID يستخدم primary key. V2 يضيف indexes للتاجر/اسم المنتج، والتاجر/التاريخ، والتاجر/العميل، والشكاوى. الاستعلامات تتجنب تحويل أعمدة البحث إلى lower() حتى لا تمنع استخدام range index. `%` و`_` يعاملان كنصوص عند البحث، وليس wildcards من المستخدم.

الكاش يستخدم Caffeine للـ DTOs الثابتة نسبياً: إعدادات المتجر والتصنيفات. المفتاح يحتوي على هوية التاجر ومعايير الصفحة، وعند الكتابة يبطل الكاش بعد نجاح الـ commit. الحد 1000 عنصر وصلاحية 5 دقائق. المخزون والأوردرات وبيانات العملاء الخاصة ليست مخزنة في هذا الكاش. الكاش ومحدد محاولات الدخول محليان لنسخة الخادم؛ تشغيل عدة instances يحتاج كاش ومحدد محاولات مشتركين مثل Redis.

## الاختبارات

`mvn test` يشغل اختبارات validation والأخطاء وAPI على H2. اختبار Docker اختياري عند توفره. لا يتم استخدام قاعدة الإنتاج في الاختبارات.

لتشغيل نفس سيناريوهات الـ API وقيود SQL والتزامن على **قاعدة MySQL فارغة للاختبار فقط**:

```powershell
$env:BABALA_TEST_MYSQL_URL='jdbc:mysql://localhost:3308/babala_saas_test?allowPublicKeyRetrieval=true&useSSL=false'
$env:BABALA_TEST_MYSQL_USER='root'
$env:BABALA_TEST_MYSQL_PASSWORD=''
mvn test
```

كل تشغيل لهذا الاختبار يحتاج قاعدة جديدة فارغة لأن fixtures التسجيل ثابتة. تم اختبار V1/V2 وHibernate validate والـ API والتزامن على MySQL 9.6 المثبت محلياً في خادم معزول. يصدر Flyway تحذير دعم رسمي لأن 9.6 أحدث من النسخة المختبرة لديه؛ MySQL 8.4 هو اختيار التشغيل المقترح.

تفاصيل المسارات وأمثلة JSON في [API.md](API.md). الواجهة متصلة بهذه المسارات الآن باستخدام JWT cookie وCSRF، وتطلب الصفحات والإحصائيات من السيرفر. بيانات localStorage التجريبية القديمة لا تنقل تلقائياً إلى قاعدة البيانات. راجع BABALA_Frontend/README.md لإعداد proxy الواجهة.

مراجع إعداد الأمان والكاش: [Spring Security](https://docs.spring.io/spring-security/reference/6.5/servlet/authentication/architecture.html)، [Spring Cache](https://docs.spring.io/spring-framework/reference/integration/cache/annotations.html).
