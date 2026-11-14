# دليل API

العنوان الافتراضي `http://localhost:8081/api`. معظم المسارات تحتاج تسجيل دخول. المسارات التي تبدأ بـ `/merchant` للتاجر، والتي تبدأ بـ `/customer` للعميل.

## الدخول من المتصفح

اطلب `GET /auth/csrf` أولاً مع `credentials: 'include'`. الاستجابة تحتوي على `token` و`headerName`. أرسل هذا الـ token في الهيدر المحدد مع POST/PUT/PATCH/DELETE، وأرسل الكوكيز في كل طلب. `POST /auth/login` يضع كوكي JWT؛ لا تحفظ كلمة المرور أو JWT في localStorage.

```js
const base = 'http://localhost:8081/api'
const csrf = await fetch(base + '/auth/csrf', { credentials: 'include' }).then(r => r.json())
const response = await fetch(base + '/auth/login', {
  method: 'POST', credentials: 'include',
  headers: { 'Content-Type': 'application/json', [csrf.headerName]: csrf.token },
  body: JSON.stringify({ identifier: 'customer@example.com', password: 'your-password' })
})
```

## التسجيل

`POST /auth/register/customer` يرجع 201:

```json
{
  "email": "customer@example.com",
  "password": "a-strong-password",
  "fullName": "اسم العميل بالكامل",
  "phone": "01012345678",
  "backupPhone": "01112345678",
  "address": {
    "addressName": "المنزل",
    "governorate": "القاهرة",
    "city": "مدينة نصر",
    "street": "اسم الشارع ورقم المبنى",
    "floorNumber": "2",
    "apartmentNumber": "5",
    "additionalDetails": "علامة مميزة"
  }
}
```

`backupPhone` وتفاصيل الدور والشقة اختيارية؛ احذفها أو أرسل null إن لم توجد. كلمة المرور على الأقل 8 أحرف وبحد أقصى 72 بايت UTF-8. الإيميل والهاتف فريدان على مستوى النظام.

`POST /auth/register/merchant` يستخدم نفس كائن العميل داخل `account` بالإضافة إلى `businessName` و`description` الاختيارية. العنوان هنا هو مقر الشركة:

```json
{
  "account": { "email": "owner@example.com", "password": "a-strong-password", "fullName": "اسم صاحب الحساب", "phone": "01087654321", "address": { "addressName": "المقر", "governorate": "القاهرة", "city": "المعادي", "street": "شارع الشركة" } },
  "businessName": "اسم الشركة",
  "description": "وصف الشركة"
}
```

التسجيل لا يحدد role من المستخدم ولا يقبل merchantCode. بعد التسجيل استخدم login. الدخول يقبل إيميل أو رقم هاتف في `identifier`. `/auth/me` يرجع بيانات الحساب، وPOST `/auth/logout` يلغي الجلسة الحالية فقط.

## شكل الصفحات

```json
{ "content": [], "page": 0, "size": 20, "totalElements": 0, "totalPages": 0, "last": true }
```

أضف `?page=0&size=20` للقوائم. الترتيب ثابت من الأحدث إلى الأقدم. في البحث أضف `query` لبداية اسم المنتج/الشركة/العميل أو رقم الطلب.

## المسارات

| الوظيفة | المسار |
|---|---|
| بحث الشركات | GET `/merchants/search?query=اسم` |
| البحث بالكود | GET `/merchants/code/{code}` |
| بيانات عامة لشركة | GET `/merchants/{id}` |
| إعدادات ظهور المنتجات للشركة | GET `/merchants/{id}/settings` |
| بيانات التاجر الخاصة والحساب البنكي | GET/PUT `/merchant/me` |
| تعديل إعدادات المتجر | PUT `/merchant/settings` |
| منتجات شركة (صفحة، مع إخفاء السعر/المخزون حسب الإعدادات) | GET `/merchants/{id}/products` |
| إضافة منتج | POST `/merchant/products` |
| تعديل منتج أو إيقاف إتاحته | PUT `/merchant/products/{id}` |
| تعديل المخزون مع version | PUT `/merchant/products/{id}/stock` |
| حركات مخزون منتج | GET `/merchant/products/{id}/movements` |
| التصنيفات | GET `/merchants/{id}/categories` |
| إضافة/تعديل تصنيف | POST `/merchant/categories`، PUT `/merchant/categories/{id}` |
| بيانات العميل الحالي | GET/PUT `/customer/me` |
| عناوين العميل | GET/POST `/customer/addresses` |
| عنوان افتراضي | PATCH `/customer/addresses/{id}/default` |
| حذف عنوان غير مستخدم في طلب | DELETE `/customer/addresses/{id}` |
| إنشاء/جلب طلبات العميل | POST/GET `/customer/orders` |
| طلبات التاجر، مع query وstatus | GET `/merchant/orders` |
| تفاصيل طلب حسب مالكه | GET `/orders/{id}` |
| سجل حالات الطلب | GET `/orders/{id}/history` |
| تعديل حالة الطلب | PATCH `/merchant/orders/{id}/status` |
| إلغاء طلب NEW بواسطة صاحبه | POST `/customer/orders/{id}/cancel` |
| عملاء التاجر الذين تعاملوا معه | GET `/merchant/customers` |
| بيانات العميل وإحصائياته وعنوانه الافتراضي | GET `/merchant/customers/{id}` |
| ملاحظات وحظر عميل لدى التاجر | PUT `/merchant/customers/{id}` |
| طلبات/شكاوى عميل لدى التاجر | GET `/merchant/customers/{id}/orders`، GET `/merchant/customers/{id}/complaints` |
| إنشاء/جلب الشكاوى لصاحب الحساب | POST/GET `/complaints` |
| حل/إعادة فتح شكوى | PATCH `/complaints/{id}/status` |
| الشحنات | GET `/merchant/shipments` |
| رقم التتبع وموعد التسليم والملاحظات | PUT `/merchant/shipments/{id}` |
| ملخص لوحة التحكم | GET `/merchant/dashboard` |
| الرسم اليومي/الشهري | GET `/merchant/dashboard/statistics?view=daily&offset=0` |
| الإشعارات | GET `/notifications` |
| عدد الإشعارات غير المقروءة | GET `/notifications/unread-count` |
| قراءة إشعار | PATCH `/notifications/{id}/read` |

## إنشاء طلب

```json
{
  "merchantId": 1,
  "fulfillmentType": "SHIPPING",
  "shippingAddress": "القاهرة، مدينة نصر، شارع 1، مبنى 2، الدور 3",
  "items": [{ "productId": 5, "quantity": 2 }],
  "customerNotes": "الاتصال قبل الوصول"
}
```

يمكن استبدال `shippingAddress` بـ `shippingAddressId` من عناوين العميل. لا ترسل الاثنين. للاستلام أرسل `fulfillmentType: "PICKUP"` واحذف حقول الشحن. لا تحتاج إرسال customerId؛ السيرفر يستخرجه من الحساب. لو أرسلته يجب أن يطابق الحساب الحالي. لا ترسل أسعاراً أو إجماليات؛ السيرفر يحسبها.

الاستجابة تحتوي على `order` و`items` ونسخة عنوان الشحن. `order.version` مطلوبة عند تعديل الحالة أو الإلغاء. إذا أوقف التاجر إظهار الأسعار ترجع الحقول المالية null للعميل، وتظل ظاهرة للتاجر صاحب الطلب.

```json
{ "status": "PREPARING", "version": 1, "notes": "بدأ تجهيز الطلب" }
```

التسلسل المعتاد: NEW → CONFIRMED أو PREPARING. من PREPARING ينتقل الشحن إلى SHIPPED ثم DELIVERED ثم COMPLETED، والاستلام إلى READY_FOR_PICKUP ثم COMPLETED. الإلغاء قبل الشحن فقط. العميل يمكنه إلغاء NEW فقط.

## إضافة منتج والمخزون

```json
{ "name": "سكر", "sku": "SUG-001", "unitName": "kg", "price": 35, "initialQuantity": 100, "categoryId": null }
```

تعديل المخزون يأخذ الكمية الجديدة ونسخة المخزون:

```json
{ "quantity": 80, "version": 0, "notes": "تسوية جرد" }
```

version ترجع في `stockVersion` للمنتجات الخاصة بالتاجر. SKU فريد داخل الشركة. تعديل بيانات المنتج يستخدم `UpdateProductRequest` بما فيه `available`؛ تصنيف المنتج يجب أن يخص نفس الشركة.

## الإعدادات والشكاوى والإحصائيات

```json
{ "acceptsOrders": true, "allowsShipping": true, "allowsPickup": true, "showProductPrices": true, "showProductQuantities": false, "estimatedPreparationMinutes": 30 }
```

الشكوى: `{ "merchantId": 1, "subject": "عنوان", "message": "التفاصيل" }` للعميل. التاجر يضيف أيضاً `customerId` لعميل سبق أن تعامل معه. حل الشكوى: `{ "status": "RESOLVED", "version": 0 }`. إعادة الفتح تستخدم OPEN.

للرسم: `view=daily` يعرض أيام الأسبوع من السبت للجمعة؛ offset=0 للأسبوع الحالي، -1 للسابق و1 للقادم. `view=monthly` يعرض شهور السنة الحالية ويصبح offset عدد السنوات. كل bucket يتضمن count وpreviousCount للفترة السابقة؛ تشمل الأعداد كل حالات الطلبات. ملخص المبيعات يستبعد الطلبات الملغاة. التوقيت المرجعي Africa/Cairo.

## التعامل مع الأخطاء

400 للبيانات وقواعد العمل، 401 للدخول المفقود/الخاطئ، 403 للصلاحيات/CSRF، 404 لسجل غير موجود داخل نطاق الحساب، 409 لتعارض البيانات أو version قديمة، و429 لتكرار محاولات الدخول. لا تعاود إرسال تعديل version قديمة تلقائياً؛ اجلب السجل واعرض التحديث للمستخدم.
## عرض الأوردرات حسب مرحلة التسليم

`GET /api/merchant/orders` يقبل `view=ACTIVE|SHIPPING|PICKUP|ALL` مع `page` و`size` و`query` وفلتر `status` الاختياري. الافتراضي `ALL` للحفاظ على توافق عملاء API الحاليين.

- `ACTIVE`: جديد، مؤكد، قيد التجهيز، وملغي.
- `SHIPPING`: طلبات الشحن بحالات SHIPPED وDELIVERED وCOMPLETED.
- `PICKUP`: طلبات الاستلام بحالتي READY_FOR_PICKUP وCOMPLETED.

واجهة الأوردرات تستخدم ACTIVE، وصفحة الشحنات تستخدم الفلترين SHIPPING وPICKUP. التصفية والعدّ وتقسيم الصفحات تتم في قاعدة البيانات وتبقى مقيدة بالتاجر الحالي. الوصول لتفاصيل الطلب وتاريخه لا يتغير بنقله بين الصفحات.

قائمة المنتجات تشمل المنتجات غير المتاحة للعميل وتعيد `available=false` لها، مع استمرار تطبيق إعدادات إخفاء الأسعار والكميات. إنشاء أوردر بمنتج غير متاح يرفض بـ400 دون خصم المخزون.

