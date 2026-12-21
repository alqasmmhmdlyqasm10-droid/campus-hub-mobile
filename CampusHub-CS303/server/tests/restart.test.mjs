import {create} from '../main.mjs'
import {once} from 'node:events'
import {tmpdir} from 'node:os'
import {join} from 'node:path'
import {mkdtempSync,unlinkSync,rmdirSync} from 'node:fs'
import {randomBytes} from 'node:crypto'
import test from 'node:test'
import assert from 'node:assert/strict'
test('restart: records survive, sessions expire, fresh login succeeds',async()=>{
 const dir=mkdtempSync(join(tmpdir(),'hub-cs303-')),file=join(dir,'sample.sqlite')
 const password=randomBytes(20).toString('hex')
 let token
 for(const first of [true,false]){
  const {app,db}=await create(file,'127.0.0.1',first?[password+'a',password]:undefined)
  const s=app.listen(0,'127.0.0.1');await once(s,'listening')
  const url='http://127.0.0.1:'+s.address().port+'/api/'
  try{
   if(!first){
    const res=await fetch(url+'users/me',{headers:{Authorization:'Bearer '+token}})
    assert.equal(res.status,401)
   }
   const auth=await fetch(url+'auth/login',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({login:'faculty',password})})
   assert.equal(auth.status,200);token=(await auth.json()).token
   const headers={Authorization:'Bearer '+token,'Content-Type':'application/json'}
   if(first)assert.equal((await fetch(url+'announcements',{method:'POST',headers,body:JSON.stringify({title:'Persistent',body:'Hello'})})).status,200)
   else assert.equal((await (await fetch(url+'announcements',{headers})).json())[0].title,'Persistent')
  }finally{s.close();db.close()}
 }
 unlinkSync(file);rmdirSync(dir)
})
