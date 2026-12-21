import {create} from '../main.mjs'
import {randomBytes} from 'node:crypto'
import assert from 'node:assert/strict'
import {once} from 'node:events'
export async function fixture(t){
 const pass=randomBytes(20).toString('hex')
 const {app,db}=await create(':memory:','127.0.0.1',[pass+'x',pass])
 const s=app.listen(0,'127.0.0.1');await once(s,'listening')
 t.after(()=>{s.close();db.close()})
 async function api(method,path,token,body,expected=200){
  const r=await fetch('http://127.0.0.1:'+s.address().port+'/api/'+path,{method,headers:{'Content-Type':'application/json',...(token?{Authorization:'Bearer '+token}:{})},body:body?JSON.stringify(body):undefined})
  assert.equal(r.status,expected,method+' '+path+' HTTP '+r.status)
  return r.headers.get('content-type').includes('pdf')?await r.text():r.json()
 }
 const login=(login,password)=>api('POST','auth/login',null,{login,password})
 const join=login=>api('POST','auth/register',null,{login,name:login,password:pass})
 const teacher=(await login('faculty',pass)).token,admin=(await login('admin',pass+'x')).token
 const a=await join('alpha'),b=await join('beta')
 return {api,join,login,teacher,admin,a,b,pass,db}
}
