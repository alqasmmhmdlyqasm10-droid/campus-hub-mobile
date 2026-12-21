import test from 'node:test'
import assert from 'node:assert/strict'
import {fixture} from './setup.mjs'

test('announcements additional acceptance case',async t=>{
 const {api,admin,teacher,a,b}=await fixture(t)
 const {id}=await api('POST','announcements',teacher,{title:'Read status',body:'Hello'})
 await api('GET','announcements/'+id,a.token)
 const items=await api('GET','announcements',b.token)
 assert.equal(items.find(x=>x.id===id).seen,0)
})

