import express from 'express'
import {existsSync} from 'node:fs'
import {fileURLToPath,pathToFileURL} from 'node:url'
import {database,fail} from './common.mjs'
import {auth} from './auth.mjs'
import {announcements} from './announcements.mjs'
import {timetable} from './timetable.mjs'
import {courses} from './courses.mjs'
import {grades} from './grades.mjs'
import {admin} from './admin.mjs'

export async function create(path,presenter,seeds){
 const db=await database(path,seeds),app=express(),api=express.Router()
 app.disable('x-powered-by')
 app.use((req,res,next)=>{
  res.set('Cache-Control','no-store')
  res.set('X-Content-Type-Options','nosniff')
  if(req.get('origin'))fail(403)
  next()
 })
 const apk=fileURLToPath(new URL('../Campus-Students.apk',import.meta.url))
 app.get('/',(req,res)=>res.send(`<!doctype html><html lang="ar" dir="rtl"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Campus Students</title><style>body{font:18px/1.9 system-ui;background:#eff6f7;color:#102f42;padding:7vw}main{max-width:520px;margin:auto;background:white;padding:30px;border-radius:28px}a{display:block;text-align:center;background:#006b63;padding:12px;color:white;text-decoration:none;border-radius:14px}</style><main><small>بوابة الجامعة المحلية • 2.0</small><h1>Campus Students</h1><p>ابقَ على شبكة اللاب. استخدم اسماً مستعاراً وكلمة مرور خاصة بهذا المشروع وحده.</p><a href="/students.apk">تحميل تطبيق الطالب</a><p>بعد التثبيت اختر إنشاء حساب، ثم ادخل إلى الرئيسية لتصلك الإعلانات.</p></main></html>`))
 app.get('/students.apk',(req,res)=>{if(!existsSync(apk))fail(503,'لم يجهز ملف الطالب الموقع بعد');res.download(apk)})
 app.use('/api',api)
 api.use(express.json({limit:'4300kb'}))
 api.get('/health',(req,res)=>res.json({service:'CampusHub',version:2}))
 api.use((req,res,next)=>{req.body??={};next()})
 for(const module of [auth,announcements,timetable,courses,grades,admin])module(api,db,presenter)
 app.use((req,res)=>fail(404))
 app.use((e,req,res,next)=>{
  const code=String(e.message).includes('constraint failed')?409:e.status||500
  res.status(code).json({error:e.publicMessage||({401:'انتهت الجلسة',403:'ليس لديك صلاحية',404:'غير موجود',409:'بيانات مكررة أو مرتبطة بسجلات أخرى',413:'حجم الملف كبير'})[code]||'تعذر إتمام الطلب'})
 })
 return {app,db}
}
if(process.argv[1]&&import.meta.url===pathToFileURL(process.argv[1]).href){
 const host='192.168.137.1',port=18744
 const {app}=await create(new URL('../hub-v2.sqlite',import.meta.url),process.argv[2],[process.env.CAMPUS_ADMIN,process.env.CAMPUS_INSTRUCTOR])
 const listener=app.listen(port,host,()=>console.log('Campus Hub 2.0 | http://'+host+':'+port+'/'))
 listener.keepAliveTimeout=65000
}

