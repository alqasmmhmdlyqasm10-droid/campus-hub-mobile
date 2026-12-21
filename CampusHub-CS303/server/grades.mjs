import {access,allow,id,str,fail} from './common.mjs'
export function grades(api,db){
 api.get('/grades/me',allow('student'),(req,res)=>res.json(db.prepare('SELECT g.*,c.code FROM grades g JOIN courses c ON c.id=g.course WHERE student=? ORDER BY g.id DESC').all(req.user.id)))
 api.get('/grades/course/:id',allow('instructor','admin'),(req,res)=>{
  const c=access(db,req.user,req.params.id,true)
  res.json(db.prepare(`SELECT s.id student,s.name,s.login,g.title,g.score,g.total,g.id FROM enrollment e JOIN users s ON e.student=s.id LEFT JOIN grades g ON g.student=s.id AND g.course=e.course WHERE e.course=? ORDER BY s.id,g.id`).all(c.id))
 })
 api.post('/grades',allow('instructor'),(req,res)=>{
  const {course,student,title,score,total}=req.body
  const c=access(db,req.user,course,true)
  if(!Number.isFinite(score)||!Number.isFinite(total)||total<=0||score<0||score>total||total>10000)fail(400,'راجع الدرجة والنهاية العظمى')
  if(!db.prepare('SELECT 1 FROM enrollment WHERE course=? AND student=?').get(c.id,id(student)))fail(404)
  res.json(db.prepare('INSERT INTO grades(course,student,title,score,total) VALUES(?,?,?,?,?) RETURNING id').get(c.id,id(student),str(title),score,total))
 })
}
