import test from 'node:test'
import assert from 'node:assert/strict'
import {fixture} from './setup.mjs'
test('grades',async t=>{
 const {api,a,b,teacher,admin,login,pass}=await fixture(t)
 const mark={course:1,student:a.user.id,title:'Quiz',score:8,total:10}
 await api('POST','grades',a.token,mark,403)
 await api('POST','grades',teacher,{...mark,score:11},400)
 await api('POST','grades',teacher,mark)
 await api('POST','grades',teacher,mark,409)
 assert.equal((await api('GET','grades/me',a.token))[0].score,8)
 assert.equal((await api('GET','grades/me',b.token)).length,0)
 assert.equal((await api('GET','grades/course/1',teacher)).length,2)
 await api('DELETE','admin/enrollments/1/'+a.user.id,admin,null,409)
})
