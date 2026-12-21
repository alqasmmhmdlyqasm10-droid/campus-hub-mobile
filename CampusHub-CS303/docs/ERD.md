# قاعدة البيانات | SQLite

ينفذ server/common.mjs الإنشاء داخل معاملة واحدة. طبّق server/schema.sql ثم server/sample.sql على قاعدة جديدة. القيم الأولية للحسابين معطّلة حتى يضيف الخادم تجزئتي كلمتي المرور المختارتين محلياً. لا تنفّذ ملفات التهيئة مرة أخرى على قاعدة موجودة. الرسم يبين الجداول الاثني عشر وعلاقاتها وأهم الحقول. Room على الهاتف منفصل.

```mermaid
erDiagram
 roles ||--o{ users : authorizes
 users ||--o{ courses : teaches
 users ||--o{ enrollment : enrolls
 courses ||--o{ enrollment : includes
 enrollment ||--o{ grades : receives
 courses ||--o{ slots : schedules
 courses ||--o{ materials : has
 courses ||--o{ posts : contains
 users ||--o{ posts : writes
 users ||--o{ announcements : publishes
 courses |o--o{ announcements : targets
 users ||--o{ reads : opens
 announcements ||--o{ reads : records
 events ||--o{ event_rsvps : has
 users ||--o{ event_rsvps : responds
 roles {
  string code PK
 }
 users {
  int id PK
  string login UK
  string role FK
  string name
  string pass
  int active
  int revision
 }
 courses {
  int id PK
  string code UK
  int teacher FK
  string title
 }
 enrollment {
  int course PK,FK
  int student PK,FK
 }
 slots {
  int id PK
  int course FK
  int day
  string start
  string finish
  string room
 }
 grades {
  int id PK
  int student FK
  int course FK
  string title
  float score
  float total
 }
 announcements {
  int id PK
  int author FK
  int course FK
  string title
  string body
  string created
 }
 reads {
  int announcement PK,FK
  int student PK,FK
 }
 events {
  int id PK
  string title
  string body
  string place
  string starts
 }
 event_rsvps {
  int event PK,FK
  int student PK,FK
  int going
 }
 materials {
  int id PK
  int course FK
  string title
  string url
  string filename
  blob content
 }
 posts {
  int id PK
  int course FK
  int author FK
  string body
 }
```

- القيد المركب في enrollment يمنع تكرار القيد ويضمن وجود تسجيل للدرجة. لا يحذف الخادم قيداً له درجات.
- مفتاح RSVP يمنع تكرار الطالب والفعالية. غياب الصف يعني لم يقرر، و0 اعتذر، و1 سيحضر.
- الإعلان العام له course بقيمة NULL. حالة القراءة خاصة بالحساب وتُمسح عند تعديل الإعلان.
- مرجع المقرر رابط أو ملف واحد حتى 3 MiB. يمنع أسلوب التخزين الثنائي في SQLite الحاجة إلى مسار ملف مشتق من المستخدم.
- Room يخزن الجدول كاملاً في weekly بمفتاح يجمع اسم الحساب ومعرّفه، مع وقت المزامنة. لا يشمل النسخ الاحتياطي للخادم.
