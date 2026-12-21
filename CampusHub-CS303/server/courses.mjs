import {id,str,access,fail} from './common.mjs'
export function courses(api,db){
 api.get('/courses',(req,res)=>{
  const u=req.user
  res.json(db.prepare(`SELECT c.*,u.name teacherName FROM courses c JOIN users u ON u.id=c.teacher WHERE
  (?='admin' OR (?='instructor' AND teacher=?) OR (?='student' AND EXISTS(SELECT 1 FROM enrollment WHERE student=? AND course=c.id)))
  AND instr(lower(c.code||' '||c.title),lower(?))>0 ORDER BY code`).all(u.role,u.role,u.id,u.role,u.id,String(req.query.q||'')))
 })
 api.get('/courses/:id',(req,res)=>res.json(access(db,req.user,req.params.id)))
 api.get('/courses/:id/materials',(req,res)=>{
  const c=access(db,req.user,req.params.id)
  res.json(db.prepare("SELECT id,title,course,url,filename FROM materials WHERE course=? AND instr(lower(title),lower(?))>0 ORDER BY id DESC").all(c.id,String(req.query.q||'')))
 })
 api.post('/courses/:id/materials',(req,res)=>{
  const c=access(db,req.user,req.params.id,true),b=req.body
  let url=null,filename=null,data=null
  if(b.url){
   if(b.content)fail()
   try{url=new URL(str(b.url,1500))}catch{fail()}
   if(url.protocol!=='https:'||url.username||url.password)fail(400,'استخدم رابط HTTPS')
  }else{
   filename=str(b.filename,96)
   if(!/^[\p{L}\p{N}_ .-]+\.pdf$/iu.test(filename))fail(400,'اسم ملف PDF غير صالح')
   data=Buffer.from(str(b.content,4194304),'base64')
   if(data.length>3145728||data.subarray(0,5).toString()!=='%PDF-')fail(400,'اختر PDF حتى 3 ميجابايت')
  }
  res.json(db.prepare('INSERT INTO materials(course,title,url,filename,content) VALUES(?,?,?,?,?) RETURNING id').get(c.id,str(b.title),url?.href||null,filename,data))
 })
 api.get('/materials/:id/file',(req,res)=>{
  const row=db.prepare('SELECT * FROM materials WHERE id=?').get(id(req.params.id))
  if(!row?.content)fail(404)
  access(db,req.user,row.course)
  res.type('application/pdf').attachment('material.pdf').send(Buffer.from(row.content))
 })
 api.get('/courses/:id/posts',(req,res)=>{
  const c=access(db,req.user,req.params.id)
  res.json(db.prepare('SELECT p.*,u.name FROM posts p JOIN users u ON u.id=p.author WHERE course=? ORDER BY p.id DESC LIMIT 100').all(c.id))
 })
 api.post('/courses/:id/posts',(req,res)=>{
  const c=access(db,req.user,req.params.id)
  db.prepare('INSERT INTO posts(course,author,body) VALUES(?,?,?)').run(c.id,req.user.id,str(req.body.body,800));res.json({ok:true})
 })
}
