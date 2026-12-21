import {allow,id,str,fail} from './common.mjs'
export function timetable(api,db){
 const admin=allow('admin'), student=allow('student')
 api.get('/timetable',(req,res)=>{
  const u=req.user
  res.json(db.prepare(`SELECT s.*,c.title,c.code FROM slots s JOIN courses c ON c.id=s.course
   WHERE ?='admin' OR c.teacher=? OR EXISTS(SELECT 1 FROM enrollment WHERE course=c.id AND student=?)
   ORDER BY s.day,s.start`).all(u.role,u.id,u.id))
 })
 api.post('/admin/slots',admin,(req,res)=>{
  const {day,start,finish,room,course}=req.body,clock=/^([01]\d|2[0-3]):[0-5]\d$/
  if(id(day)>7||!clock.test(start)||!clock.test(finish)||start>=finish)fail()
  res.json(db.prepare('INSERT INTO slots(course,day,start,finish,room) VALUES(?,?,?,?,?) RETURNING id').get(id(course),day,start,finish,str(room)))
 })
 api.delete('/admin/slots/:id',admin,(req,res)=>{
  if(!db.prepare('DELETE FROM slots WHERE id=?').run(id(req.params.id)).changes)fail(404)
  res.json({ok:true})
 })
 const events=db.prepare('SELECT e.*,r.going,(SELECT COUNT(*) FROM event_rsvps WHERE event=e.id AND going=1) attendees FROM events e LEFT JOIN event_rsvps r ON r.event=e.id AND r.student=? ORDER BY starts')
 api.get('/events',(req,res)=>res.json(events.all(req.user.id)))
 api.get('/events/:id',(req,res)=>res.json(events.all(req.user.id).find(e=>e.id===id(req.params.id))||fail(404)))
 function save(req,res){
  const b=req.body,time=str(b.starts,16)
  if(!/^\d{4}-\d\d-\d\dT\d\d:\d\d$/.test(time)||!Number.isFinite(Date.parse(time+'Z'))||new Date(time+'Z').toISOString().slice(0,16)!==time)fail(400,'اكتب التاريخ والوقت مثل 2027-05-20T14:00')
  const vals=[str(b.title),str(b.body,1000),str(b.place),time]
  const row=req.params.id?db.prepare('UPDATE events SET title=?,body=?,place=?,starts=? WHERE id=? RETURNING id').get(...vals,id(req.params.id)):db.prepare('INSERT INTO events(title,body,place,starts) VALUES(?,?,?,?) RETURNING id').get(...vals)
  res.json(row||fail(404))
 }
 api.post('/events',admin,save)
 api.put('/events/:id',admin,save)
 api.delete('/events/:id',admin,(req,res)=>{
  if(!db.prepare('DELETE FROM events WHERE id=?').run(id(req.params.id)).changes)fail(404)
  res.json({ok:true})
 })
 api.post('/events/:id/rsvp',student,(req,res)=>{
  if(typeof req.body.going!=='boolean')fail()
  const event=id(req.params.id)
  if(!db.prepare('SELECT id FROM events WHERE id=?').get(event))fail(404)
  db.prepare('INSERT INTO event_rsvps VALUES(?,?,?) ON CONFLICT(event,student) DO UPDATE SET going=excluded.going').run(event,req.user.id,+req.body.going)
  res.json({ok:true})
 })
}
