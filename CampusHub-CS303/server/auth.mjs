import {randomBytes} from 'node:crypto'
import {SignJWT,jwtVerify} from 'jose'
import {password,fail,str,transaction} from './common.mjs'
export function auth(api,db,presenter){
 const key=randomBytes(32), attempts=new Map()
 const view=u=>({id:u.id,login:u.login,name:u.name,role:u.role})
 api.post(['/auth/register','/auth/login'],async(req,res)=>{
  const now=Date.now(),ip=req.ip
  let bucket=attempts.get(ip)
  if(!bucket||bucket.until<now)attempts.set(ip,bucket={until:now+60000,count:0})
  if(++bucket.count>24)fail(429,'انتظر دقيقة ثم حاول مجدداً')
  const login=str(req.body.login,30).toLowerCase()
  if(!/^[a-z0-9_]{3,30}$/.test(login))fail(400,'اسم الدخول من 3 إلى 30 حرفاً إنجليزياً أو رقماً أو _')
  let u
  if(req.path==='/auth/register'){
   if(req.body.role!==undefined)fail(403)
   const name=str(req.body.name,60),hash=await password(req.body.password)
   u=transaction(db,()=>{
    const row=db.prepare("INSERT INTO users(login,name,pass,role) VALUES(?,?,?,'student') RETURNING *").get(login,name,hash)
    db.prepare('INSERT INTO enrollment SELECT id,? FROM courses WHERE id IN(1,2)').run(row.id)
    return row
   })
  }else{
   u=db.prepare('SELECT * FROM users WHERE login=? AND active=1').get(login)
   if(!u||!await password(req.body.password,u.pass))fail(401,'تحقق من بيانات الدخول وحالة الحساب')
  }
  if(u.role!=='student'&&ip!==presenter)fail(403,'دخول الطاقم من هاتف المحاضر فقط')
  const token=await new SignJWT({rev:u.revision}).setProtectedHeader({alg:'HS256'}).setSubject(String(u.id)).setIssuer('campus').setAudience('android').setIssuedAt().setExpirationTime('8h').sign(key)
  res.json({token,user:view(u)})
 })
 api.use(async(req,res,next)=>{
  let claims
  try{claims=(await jwtVerify(req.get('authorization')?.match(/^Bearer (.+)$/)?.[1],key,{issuer:'campus',audience:'android',algorithms:['HS256']})).payload}catch{fail(401)}
  const u=db.prepare('SELECT id,name,login,role FROM users WHERE id=? AND revision=? AND active=1').get(claims.sub,claims.rev)
  if(!u)fail(401)
  if(u.role!=='student'&&req.ip!==presenter)fail(403)
  req.user=u;next()
 })
 api.post('/auth/logout',(req,res)=>{db.prepare('UPDATE users SET revision=revision+1 WHERE id=?').run(req.user.id);res.json({ok:true})})
 api.get('/users/me',(req,res)=>res.json(view(req.user)))
 api.put('/users/me',async(req,res)=>{
  if(Object.keys(req.body).some(x=>!['name','old','password'].includes(x)))fail(400)
  const name=str(req.body.name,60)
  if(req.body.password){
   const before=db.prepare('SELECT pass FROM users WHERE id=?').get(req.user.id).pass
   if(!await password(req.body.old,before))fail(400,'كلمة المرور الحالية غير صحيحة')
   if(!db.prepare('UPDATE users SET name=?,pass=?,revision=revision+1 WHERE id=? AND pass=?').run(name,await password(req.body.password),req.user.id,before).changes)fail(409)
  }else db.prepare('UPDATE users SET name=? WHERE id=?').run(name,req.user.id)
  res.json({...view(req.user),name})
 })
}
