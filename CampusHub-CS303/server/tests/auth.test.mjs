import test from 'node:test'
import assert from 'node:assert/strict'
import {fixture} from './setup.mjs'
test('auth',async t=>{
 const {api,a,b,teacher,admin,login,pass}=await fixture(t)
 await api('POST','auth/register',null,{name:'hi',login:'rogue',password:pass,role:'admin'},403)
 await api('POST','auth/login',null,{login:'alpha',password:pass}).then(r=>assert.equal(r.user.role,'student'))
 assert.equal((await api('PUT','users/me',a.token,{name:'Updated'})).name,'Updated')
 assert.equal((await api('GET','users/me',a.token)).name,'Updated')
 await api('PUT','users/me',a.token,{role:'admin'},400)
 await api('PUT','users/me',a.token,{name:'Updated',old:pass,password:pass+'2'})
 await api('GET','users/me',a.token,null,401)
 const u=await login('alpha',pass+'2')
 await api('POST','auth/logout',u.token,{})
 await api('GET','users/me',u.token,null,401)
 assert.equal((await api('GET','users/me',b.token)).name,'beta')
})
