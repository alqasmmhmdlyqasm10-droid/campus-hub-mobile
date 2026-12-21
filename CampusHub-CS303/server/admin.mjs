import {id,str,fail,allow} from './common.mjs'
export function admin(api,db){
 api.use('/admin',allow('admin'))
 api.get('/admin/stats',(req,res)=>res.json(db.prepare("SELECT (SELECT count(*) FROM courses) courses,(SELECT count(*) FROM enrollment) enrolled,(SELECT count(*) FROM users WHERE role='student') students,(SELECT count(*) FROM announcements) announcements").get()))
 api.get('/admin/users',(req,res)=>res.json(db.prepare('SELECT id,login,name,role,active FROM users ORDER BY id').all()))
 api.put('/admin/users/:id',(req,res)=>{
  const target=id(req.params.id),b=req.body
  const u=db.prepare('SELECT * FROM users WHERE id=?').get(target)
  if(!u||u.role==='admin'||target<=2)fail(403,'هذا الحساب محمي')
  if(typeof b.active!=='boolean'||!['student','instructor'].includes(b.role))fail()
  if(b.role!==u.role&&(db.prepare('SELECT 1 FROM enrollment WHERE student=?').get(target)||db.prepare('SELECT 1 FROM courses WHERE teacher=?').get(target)))fail(409,'راجع ارتباط الحساب بالمقررات قبل تغيير الدور')
  db.prepare('UPDATE users SET active=?,role=?,revision=revision+1 WHERE id=?').run(+b.active,b.role,target)
  res.json({ok:true})
 })
 api.get('/admin/courses',(req,res)=>res.json(db.prepare('SELECT * FROM courses').all()))
 function save(req,res){
  const b=req.body,teacher=id(b.teacher)
  if(!db.prepare("SELECT id FROM users WHERE id=? AND active=1 AND role='instructor'").get(teacher))fail(400,'راجع رقم المدرس')
  const values=[str(b.code,24).toUpperCase(),str(b.title),teacher]
  const row=req.params.id?db.prepare('UPDATE courses SET code=?,title=?,teacher=? WHERE id=? RETURNING id').get(...values,id(req.params.id)):db.prepare('INSERT INTO courses(code,title,teacher) VALUES(?,?,?) RETURNING id').get(...values)
  res.json(row||fail(404))
 }
 api.post('/admin/courses',save)
 api.put('/admin/courses/:id',save)
 api.delete('/admin/courses/:id',(req,res)=>{
  if(!db.prepare('DELETE FROM courses WHERE id=?').run(id(req.params.id)).changes)fail(404)
  res.json({ok:true})
 })
 api.get('/admin/enrollments',(req,res)=>res.json(db.prepare('SELECT e.*,s.name,c.code FROM enrollment e JOIN users s ON e.student=s.id JOIN courses c ON e.course=c.id').all()))
 api.post('/admin/enrollments',(req,res)=>{
  const {course,student}=req.body
  if(!db.prepare("SELECT 1 FROM users WHERE id=? AND active=1 AND role='student'").get(id(student)))fail()
  db.prepare('INSERT INTO enrollment VALUES(?,?)').run(id(course),id(student));res.json({ok:true})
 })
 api.delete('/admin/enrollments/:course/:student',(req,res)=>{
  if(!db.prepare('DELETE FROM enrollment WHERE course=? AND student=?').run(id(req.params.course),id(req.params.student)).changes)fail(404)
  res.json({ok:true})
 })
}
