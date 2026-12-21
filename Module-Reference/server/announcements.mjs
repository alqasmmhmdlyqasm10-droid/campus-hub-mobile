import {access,allow,id,str,fail} from './common.mjs'
export function announcements(api,db){
 const staff=allow('admin','instructor')
 function list(req){
  let filter=req.query.courseId?id(req.query.courseId):null
  if(filter)access(db,req.user,filter)
  const u=req.user
  return db.prepare(`SELECT a.*,c.code,u.name AS authorName,r.student IS NOT NULL AS seen FROM announcements a
   JOIN users u ON u.id=a.author LEFT JOIN courses c ON c.id=a.course
   LEFT JOIN reads r ON r.student=? AND r.announcement=a.id
   WHERE (a.course IS NULL OR ?='admin' OR (c.teacher=? AND ?='instructor')
    OR (?='student' AND EXISTS(SELECT 1 FROM enrollment WHERE student=? AND course=a.course)))
   AND (? IS NULL OR a.course=?) AND instr(lower(a.title||' '||a.body),lower(?))>0 ORDER BY a.id DESC`)
   .all(u.id,u.role,u.id,u.role,u.role,u.id,filter,filter,String(req.query.q||''))
 }
 api.get('/announcements',(req,res)=>res.json(list(req)))
 api.get('/announcements/:id',(req,res)=>{
  const a=list(req).find(x=>x.id===id(req.params.id))
  if(!a)fail(404)
  db.prepare('INSERT OR IGNORE INTO reads VALUES(?,?)').run(a.id,req.user.id)
  res.json({...a,seen:1})
 })
 function owned(req){
  const row=db.prepare('SELECT * FROM announcements WHERE id=?').get(id(req.params.id))
  if(!row)fail(404)
  if(req.user.role!=='admin'&&row.author!==req.user.id)fail(403)
  if(row.course)access(db,req.user,row.course,true)
  return row.id
 }
 function save(req,res){
  const b=req.body,c=b.course==null?null:id(b.course)
  if(c)access(db,req.user,c,true)
  const fields=[str(b.title),str(b.body,1600),c]
  if(req.method==='PUT'){
   const n=owned(req)
   db.prepare('UPDATE announcements SET title=?,body=?,course=? WHERE id=?').run(...fields,n)
   db.prepare('DELETE FROM reads WHERE announcement=?').run(n)
   res.json({id:n})
  }else res.json(db.prepare('INSERT INTO announcements(title,body,course,author) VALUES(?,?,?,?) RETURNING id').get(...fields,req.user.id))
 }
 api.post('/announcements',staff,save)
 api.put('/announcements/:id',staff,save)
 api.delete('/announcements/:id',staff,(req,res)=>{db.prepare('DELETE FROM announcements WHERE id=?').run(owned(req));res.json({ok:true})})
}
