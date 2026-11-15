# نشر مجاني: Render Free وقاعدة خارجية

## التكوين الحالي

`render.yaml` ينشئ **خدمة web واحدة فقط بخطة Free**. أُزيلت خدمة MySQL المدفوعة والقرص الدائم من Blueprint؛ لا تستخدم نسخة الملف القديمة.

قاعدة البيانات المقترحة للتجربة هي **TiDB Cloud Starter بواجهة MySQL**. اختر النسخة المتوافقة مع MySQL، وليس PostgreSQL Preview. هي خدمة مختلفة عن MySQL الأصلي؛ يلزم اختبار Flyway والقيود والمعاملات على القاعدة الفعلية قبل اعتبارها جاهزة للموقع.

الخطة مجانية داخل الحصة المسموحة، وليست موارد غير محدودة. احتفظ بوضع Free وبدون تفعيل إنفاق مدفوع أو إضافة بطاقة لتجاوز الحصة. عند نفاد الحصة قد تتوقف الاتصالات حتى تجددها المنصة. حدود الخطة المعروضة في حسابك هي المرجع. Render Free يتوقف عند الخمول وقد يتأخر أول طلب بعد ذلك؛ نتائج ضغط جهاز التطوير لا تثبت سعة هذه الخطة.

## إنشاء قاعدة مجانية

1. افتح [TiDB Cloud](https://tidbcloud.com/) وسجّل بحسابك، ثم أنشئ Starter مجاني متوافقاً مع MySQL.
2. اختر منطقة قريبة من Frankfurt إن كانت متاحة بالخطة المجانية، واترك الإنفاق المدفوع غير مفعّل.
3. من SQL Editor أنشئ قاعدة جديدة فارغة:

```sql
CREATE DATABASE babala_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

4. تحقق من تفعيل FOREIGN KEY وCHECK؛ التطبيق يعتمد عليهما لحماية البيانات. في TiDB، CHECK معطّل افتراضياً وفق الوثائق، ويجب تمكينه قبل Flyway:

```sql
SET GLOBAL tidb_enable_check_constraint = ON;
SHOW GLOBAL VARIABLES LIKE 'tidb_enable_check_constraint';
SHOW VARIABLES LIKE 'foreign_key_checks';
SHOW GLOBAL VARIABLES LIKE 'tidb_enable_foreign_key';
```

يجب أن تكون القيود مفعلة. إذا لم يسمح المزود بتفعيلها، توقف عن النشر ولا تحذف القيود أو تتجاوز فشل الترحيلات. بعد أول ترحيل تحقق من وجود القيود وتجربة رفض مخزون سالب وربط بيانات شركتين مختلفتين على بيانات اختبار.

5. من Connect خذ Host وPort واسم المستخدم وكلمة المرور. احتفظ بكلمة المرور في إعدادات Render فقط. قيّد قائمة الوصول بعناوين Render الصادرة المناسبة عند توفرها في حساب المزود.

## تشغيل الباك على Render

[افتح إعداد النشر](https://render.com/deploy?repo=https%3A%2F%2Fgithub.com%2Fsaeedelsabagh%2FBabala_Backend)

راجع أن شاشة Blueprint تحتوي خدمة web مجانية واحدة فقط، ثم أدخل:

| المتغير | القيمة |
| --- | --- |
| `DB_URL` | `jdbc:mysql://HOST:PORT/babala_db?sslMode=VERIFY_IDENTITY&connectionTimeZone=UTC` |
| `DB_USERNAME` | اسم المستخدم من المزود، بما فيه أي prefix مطلوب |
| `DB_PASSWORD` | كلمة مرور قاعدة البيانات؛ لا تضعها في رابط الاتصال أو Git |
| `CORS_ALLOWED_ORIGINS` | عنوان الواجهة الموثوق بدون `/` في النهاية؛ للتطوير فقط `http://localhost:5174,http://127.0.0.1:5174` |

استبدل HOST وPORT ببيانات الخدمة الفعلية؛ منفذ TiDB Starter المعتاد 4000، لكن استخدم ما يعرضه Connect. لا تستخدم localhost لقاعدة على الإنترنت، ولا تستخدم صيغة `mysql://` مكان `jdbc:mysql://`.

`JWT_SECRET` يتولد داخل Render ويجب أن يبقى ثابتاً بين عمليات النشر. `SPRING_PROFILES_ACTIVE=prod,render` محدد في Blueprint. التطبيق يستخدم المنفذ `PORT` الذي يقدمه Render، ويستمع على `0.0.0.0`.

الاتصال الخارجي مشفر مع التحقق من هوية الخادم. لا تضف `useSSL=false` أو `sslMode=DISABLED`. إذا احتاج المزود شهادة CA خاصة، أضفها كـSecret File وإعداد truststore مناسب، بدلاً من تعطيل التحقق. لا ترفع شهادة خاصة أو truststore يحوي مفاتيح إلى Git.

## التحقق قبل الاستخدام

- Flyway يجب أن يكمل V1 وV2 بدون تجاوز أو تعديل migrations المطبقة سابقاً. القاعدة المحلية وبيانات العملاء لا تنتقل تلقائياً.
- `/api/health` يجب أن يعيد `{"status":"UP"}`؛ هذا يثبت الاتصال فقط، ولا يثبت وحده توافق جميع خصائص TiDB.
- اختبر التسجيل وإنشاء طلب وخصم المخزون وإلغاءه وعزل شركتين وصحة القيود على بيانات اختبار في المزود الفعلي.
- TiDB متوافق مع كثير من MySQL، لكن إن ظهرت فروق في الترحيلات أو الأقفال أو القيود، عالجها واختبرها قبل الاعتماد عليه. لم تُنفذ تجربة سحابية فعلية بدون حساب القاعدة.

## ربط الواجهة والنسخ الاحتياطي

الكوكي Secure وHttpOnly وSameSite=Lax. استخدم reverse proxy لمسار `/api` تحت نفس موقع الواجهة؛ إضافة دومين مختلف إلى CORS وحدها لا تتجاوز سياسة SameSite أو حظر third-party cookies. لا تغيّر واجهة التطوير إلى عنوان Render قبل اكتمال النشر واختبار الجلسة.

التحديث التلقائي معطل؛ استخدم Manual Deploy بعد رفع التغييرات. احتفظ بنسخ احتياطية خارج Git وجرّب استعادتها؛ المجانية لا تعني وجود ضمان نسخ احتياطي أو توافر دائم.

المراجع: [TiDB Starter والأسعار](https://www.pingcap.com/pricing/)، [ضبط الإنفاق](https://docs.pingcap.com/tidbcloud/manage-serverless-spend-limit/)، [قيود CHECK وFOREIGN KEY](https://docs.pingcap.com/tidbcloud/constraints/)، [قيود Render Free](https://render.com/docs/free).
