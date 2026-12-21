import test from 'node:test'
import assert from 'node:assert/strict'
import {fixture} from './setup.mjs'
test('timetable',async t=>{
 const {api,a,b,teacher,admin,login,pass}=await fixture(t)
 assert.equal((await api('GET','timetable',a.token)).length,2)
 const slot=await api('POST','admin/slots',admin,{course:1,day:6,start:'10:00',finish:'11:00',room:'C'})
 assert.equal((await api('GET','timetable',a.token))[2].room,'C')
 await api('DELETE','admin/slots/'+slot.id,admin)
 const e={title:'Show',body:'Bring work',place:'A',starts:'2027-10-20T09:30'}
 const {id}=await api('POST','events',admin,e)
 const p='events/'+id
 await api('POST',p+'/rsvp',a.token,{going:true})
 assert.equal((await api('GET',p,b.token)).attendees,1)
 await api('POST',p+'/rsvp',a.token,{going:false})
 assert.equal((await api('GET',p,b.token)).attendees,0)
 await api('PUT',p,admin,{...e,title:'New'})
 assert.equal((await api('GET',p,a.token)).title,'New')
 await api('DELETE',p,admin)
 await api('GET',p,a.token,null,404)
})
