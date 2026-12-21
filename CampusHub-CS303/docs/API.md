# API الإصدار 2

الأساس http://192.168.137.1:18744/api/ . JSON في الاتجاهين ما عدا ملف PDF. الردود قائمة أو كائن. بعد الدخول استخدم ترويسة Authorization بقيمة Bearer ثم JWT. لا تسجّلها في التقرير. الرد الخاطئ يتضمن error. فحص الخدمة من GET health. المساران خارج /api هما / و/students.apk للطلاب فقط.

|الطريقة والمسار|المحتوى والصلاحية|
|---|---|
|POST auth/register|login وname وpassword. ينشئ طالباً فقط. الرد token وuser|
|POST auth/login|login وpassword. الطاقم من IP المحدد فقط|
|POST auth/logout|إلغاء الجلسات عبر revision|
|GET وPUT users/me|قراءة المستخدم، تعديل name وإرسال old وpassword عند تغيير المرور|
|GET announcements|q وcourseId اختياريان. يرجع authorName وcode وseen. التصفية حسب العضوية من الخادم|
|POST announcements أو PUT announcements/:id|title وbody وcourse اختياري. الدكتور أو المسؤول، التعديل للمالك أو المسؤول|
|GET وDELETE announcements/:id|التفاصيل تسجل القراءة، الحذف للمخول فقط|
|GET timetable|حصص الحساب مرتبة. اليوم 1 الاثنين حتى 7 الأحد|
|POST admin/slots وDELETE admin/slots/:id|course وday وstart وfinish بصيغة HH:mm وroom|
|GET events وevents/:id|القائمة والتفاصيل بما فيها going وattendees|
|POST events وPUT أو DELETE events/:id|إدارة فقط. title وbody وplace وstarts بصيغة YYYY-MM-DDTHH:mm|
|POST events/:id/rsvp|طالب. going قيمة منطقية تحدث نفس القيد|
|GET courses وcourses/:id|q اختياري للقائمة. الطالب يرى مقرراته|
|GET وPOST courses/:id/materials|بحث q. رفع الطاقم title وurl أو title وfilename وcontent بنظام Base64 للـPDF|
|GET materials/:id/file|PDF ثنائي بحد 3 MiB وعضوية مطلوبة|
|GET وPOST courses/:id/posts|مناقشة. body|
|GET grades/me|درجات الطالب الحالي|
|GET grades/course/:id|الطلاب ودرجاتهم للمدرس المختص أو المسؤول|
|POST grades|course وstudent وtitle وscore وtotal. للمدرس المختص|
|GET admin/stats وadmin/users|الأعداد والحسابات دون كلمات المرور|
|PUT admin/users/:id|active قيمة منطقية وrole يساوي student أو instructor|
|GET وPOST admin/courses وPUT أو DELETE admin/courses/:id|code وtitle وteacher رقم المدرس|
|GET وPOST admin/enrollments وDELETE admin/enrollments/:course/:student|course وstudent رقمان، قيود الدرجات محمية|

أكواد الأخطاء: 400 بيانات، 401 جلسة، 403 صلاحيات، 404 غير موجود، 409 تعارض، 413 حجم، 429 كثرة محاولات، 503 ملف غير موجود. مثال صالح لطلب إنشاء إعلان مقرر:

```json
{"title":"موعد المناقشة","body":"القاعة A1","course":1}
```
لا تستخدم كلمات مرور حقيقية على HTTP.
