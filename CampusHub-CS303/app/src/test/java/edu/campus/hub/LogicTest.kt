package edu.campus.hub
import org.junit.Test
import org.junit.Assert.*
class LogicTest {
 @Test fun retrofitSignatures(){ assertNotNull(client{""}) }
 @Test fun marks(){
  assertEquals(12.5,parseMark("١٢٫٥")!!,0.0)
  assertTrue(validMark(0.0,10.0));assertTrue(validMark(10.0,10.0))
  assertFalse(validMark(11.0,10.0));assertFalse(validMark(Double.NaN,1.0))
  assertFalse(validMark(1.0,0.0))
 }
 @Test fun search(){
  val row=Row().apply{addProperty("title","Lecture");addProperty("id",7)}
  assertEquals(7,listOf(row).matching("leC","title").single().n())
  assertTrue(listOf(row).matching("xyz","title").isEmpty())
 }
 @Test fun cacheFormat(){
  val row=Row().apply{addProperty("day",4);addProperty("room","A2")}
  val saved=Weekly("abc#12",gson.toJson(listOf(row)),1L)
  assertEquals("A2",com.google.gson.JsonParser.parseString(saved.slots).rows().single().s("room"))
 }
}

