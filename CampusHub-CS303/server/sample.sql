-- Seed identities are disabled until bootstrap sets salted passwords in one transaction.
INSERT INTO roles VALUES ('student'),('instructor'),('admin');
INSERT INTO users(id,login,name,role,pass,active) VALUES
 (1,'admin','مسؤول الجامعة','admin','!',0),
 (2,'faculty','عضو هيئة التدريس','instructor','!',0);
INSERT INTO courses VALUES(1,'CS303','تطبيقات الموبايل',2),(2,'CS301','هندسة البرمجيات',2);
INSERT INTO slots VALUES (1,1,1,'09:00','10:30','A1'),(2,2,3,'11:00','12:30','B2');
INSERT INTO events(title,body,place,starts) VALUES('معرض المشروعات','اعرض تطبيقك مع فريقك','قاعة المشروعات',strftime('%Y-%m-%dT11:00','now','+2 days'));
INSERT INTO announcements(title,body,author) VALUES('أهلاً بكم','تابع هنا أخبار الجامعة وإعلانات مقرراتك.',2);
