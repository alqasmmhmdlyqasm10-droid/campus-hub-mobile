import test from 'node:test'
import assert from 'node:assert/strict'
import {fixture} from './setup.mjs'
test('admin',async t=>{
 const {api,a,b,teacher,admin,login,pass}=await fixture(t)
 await api('GET','admin/users',a.token,null,403)
 const c={code:'CX1',teacher:2,title:'Networks'}
 const {id}=await api('POST','admin/courses',admin,c)
 await api('PUT','admin/courses/'+id,admin,{...c,title:'Mobile'})
 const enroll={course:id,student:a.user.id}
 await api('POST','admin/enrollments',admin,enroll)
 await api('POST','admin/enrollments',admin,enroll,409)
 assert.equal((await api('GET','courses/'+id,a.token)).title,'Mobile')
 assert.equal((await api('GET','admin/stats',admin)).enrolled,5)
 await api('DELETE','admin/enrollments/'+id+'/'+a.user.id,admin)
 await api('DELETE','admin/courses/'+id,admin)
 await api('PUT','admin/users/'+a.user.id,admin,{role:'student',active:false})
 await api('GET','users/me',a.token,null,401)
})
