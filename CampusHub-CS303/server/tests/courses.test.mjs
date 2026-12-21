import test from 'node:test'
import assert from 'node:assert/strict'
import {fixture} from './setup.mjs'
test('courses',async t=>{
 const {api,a,b,teacher,admin,login,pass}=await fixture(t)
 assert.equal((await api('GET','courses?q=303',a.token)).length,1)
 const p='courses/1/materials'
 const file={filename:'notes.pdf',title:'Lecture',content:Buffer.from('%PDF-1.4\\n%%EOF').toString('base64')}
 await api('POST',p,a.token,file,403)
 await api('POST',p,teacher,{title:'Notes',url:'https://example.invalid/notes'})
 await api('POST',p,teacher,{title:'Notes',url:'http://example.invalid'},400)
 const {id}=await api('POST',p,teacher,file)
 assert.equal((await api('GET',p+'?q=lec',a.token))[0].id,id)
 assert.match(await api('GET','materials/'+id+'/file',a.token),/^%PDF/)
 await api('DELETE','admin/enrollments/1/'+b.user.id,admin)
 await api('GET','materials/'+id+'/file',b.token,null,403)
 await api('POST','courses/1/posts',a.token,{body:'Question'})
 assert.equal((await api('GET','courses/1/posts',teacher))[0].body,'Question')
})
