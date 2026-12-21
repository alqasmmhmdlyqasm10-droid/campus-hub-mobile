import {DatabaseSync} from 'node:sqlite'
import {readFileSync} from 'node:fs'
import {randomBytes,scrypt,timingSafeEqual} from 'node:crypto'
import {promisify} from 'node:util'
const derive=promisify(scrypt)
export function fail(status=400,message='راجع بيانات الطلب'){throw Object.assign(Error(message),{status,publicMessage:message})}
export function str(v,n=120){
 if(typeof v!=='string'||!v.trim()||v.trim().length>n)fail()
 return v.trim()
}
export function id(v){if(!/^[1-9][0-9]{0,8}$/.test(String(v)))fail();return Number(v)}
export function allow(...roles){return (req,res,next)=>{if(!roles.includes(req.user.role))fail(403);next()}}
export function access(db,u,c,edit=false){
 const row=db.prepare('SELECT * FROM courses WHERE id=?').get(id(c))
 if(!row)fail(404)
 if(u.role==='admin'||(u.role==='instructor'&&row.teacher===u.id))return row
 if(!edit&&u.role==='student'&&db.prepare('SELECT 1 FROM enrollment WHERE course=? AND student=?').get(row.id,u.id))return row
 fail(403)
}
export async function password(raw,encoded){
 if(typeof raw!=='string'||raw.length<10||raw.length>128)fail(400,'كلمة المرور من 10 إلى 128 حرفاً')
 const salt=encoded?encoded.split(':')[0]:randomBytes(16).toString('hex')
 const digest=await derive(raw,salt,64,{N:32768,r:8,p:3,maxmem:67108864})
 if(!encoded)return salt+':'+digest.toString('hex')
 const saved=Buffer.from(encoded.split(':')[1]||'','hex')
 return saved.length===digest.length&&timingSafeEqual(saved,digest)
}
export function transaction(db,fn){
 db.exec('BEGIN IMMEDIATE')
 try{const out=fn();db.exec('COMMIT');return out}catch(e){db.exec('ROLLBACK');throw e}
}
export async function database(path,seeds){
 const db=new DatabaseSync(path)
 db.exec('PRAGMA foreign_keys=ON; PRAGMA busy_timeout=3000')
 if(!db.prepare("SELECT 1 FROM sqlite_master WHERE type='table' AND name='users'").get()){
  if(!seeds||seeds[0]===seeds[1])throw Error('Set two different initial staff passwords')
  const hashes=await Promise.all(seeds.map(x=>password(x)))
  transaction(db,()=>{
   for(const f of ['schema.sql','sample.sql'])db.exec(readFileSync(new URL(f,import.meta.url),'utf8'))
   hashes.forEach((x,i)=>db.prepare('UPDATE users SET pass=?,active=1 WHERE id=?').run(x,i+1))
  })
 }
 return db
}
