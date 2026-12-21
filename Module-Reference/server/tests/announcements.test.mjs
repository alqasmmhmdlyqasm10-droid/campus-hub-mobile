import test from 'node:test'
import assert from 'node:assert/strict'
import {fixture} from './setup.mjs'
test('announcements',async t=>{
 const {api,a,b,teacher,admin,login,pass}=await fixture(t)
 const post={title:'Class notice',body:'Hall 4',course:1}
 await api('POST','announcements',a.token,post,403)
 const g=await api('POST','announcements',teacher,{...post,course:null})
 for(const s of [a,b]) assert.equal((await api('GET','announcements',s.token))[0].id,g.id)
 await api('DELETE','admin/enrollments/1/'+b.user.id,admin)
 const {id}=await api('POST','announcements',teacher,post)
 assert.equal((await api('GET','announcements?courseId=1&q=notice',a.token))[0].id,id)
 assert.equal((await api('GET','announcements',b.token)).some(x=>x.id===id),false)
 await api('GET','announcements/'+id,b.token,null,404)
 await api('GET','announcements/'+id,a.token)
 assert.equal((await api('GET','announcements',a.token))[0].seen,1)
 await api('PUT','announcements/'+id,teacher,{...post,title:'Changed'})
 assert.equal((await api('GET','announcements',a.token))[0].seen,0)
 await api('DELETE','announcements/'+id,teacher)
 await api('GET','announcements/'+id,a.token,null,404)
})
