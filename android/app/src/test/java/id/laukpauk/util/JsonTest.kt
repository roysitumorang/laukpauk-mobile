package id.laukpauk.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonTest {

    private val o = Json.parseObject(
        """{"s":"x","empty":"","n":15,"d":1.5,"whole":3.0,"yes":true,"no":false,"null":null,"o":{"a":1},"l":[1,"b"]}"""
    )

    @Test
    fun parsesTextToATreeAndBadTextToNull() {
        assertNull(Json.parse(null))
        assertNull(Json.parse(" \n"))
        assertNull(Json.parse("{\"a\":"))
        assertEquals(listOf(1L, 2.5, "x", true, null), Json.parse("[1,2.5,\"x\",true,null]"))
        assertEquals("text", Json.parse("\"text\""))
    }

    @Test
    fun numbersKeepTheirKind() {
        assertEquals(listOf<Any?>(1000L, -7L, 999999999999999999L), Json.parse("[1e3,-7,999999999999999999]"))
        assertEquals(listOf<Any?>(1.0, 1e18), Json.parse("[1.0,1000000000000000000]"))
    }

    @Test
    fun parseObjectGivesAnEmptyMutableObjectForAnythingElse() {
        for (text in listOf(null, "", "nope{", "[1]", "false")) {
            val empty = Json.parseObject(text)
            assertTrue("$text", empty.isEmpty())
            empty["a"] = 1
        }
    }

    @Test
    fun writesTreesInOrderWithoutNullMembers() {
        assertEquals("""{"b":1,"a":["x",true]}""", Json.toJson(Json.of("b", 1L, "a", listOf("x", true), "c", null)))
        assertEquals("null", Json.toJson(null))
    }

    @Test
    fun ofIgnoresAKeyWithoutAValue() {
        assertEquals(mapOf("a" to 1, "2" to "b"), Json.of("a", 1, 2, "b", "last"))
        assertTrue(Json.of().isEmpty())
    }

    @Test
    fun textOfAnyElement() {
        assertEquals("x", Json.str(o, "s"))
        assertEquals("15", Json.str(o, "n"))
        assertEquals("1.5", Json.str(o, "d"))
        assertEquals("3", Json.str(o, "whole"))
        assertEquals("true", Json.str(o, "yes"))
        assertEquals("""{"a":1}""", Json.str(o, "o"))
        assertEquals("""[1,"b"]""", Json.str(o, "l"))
        assertEquals("999999999999999999", Json.asStr(999999999999999999L))
        assertEquals("", Json.asStr(null))
    }

    @Test
    fun missingAndNullTextIsTheDefault() {
        for (key in listOf("null", "missing")) {
            assertEquals("", Json.str(o, key))
            assertEquals("def", Json.str(o, key, "def"))
            assertNull(Json.strOrNull(o, key))
            assertNull(Json.get(o, key))
        }
        assertEquals("", Json.str(o, "empty", "def"))
        assertEquals("", Json.strOrNull(o, "empty"))
        assertEquals("", Json.str(null, "s"))
        assertNull(Json.strOrNull(null, "s"))
        assertNull(Json.get(null, "s"))
    }

    @Test
    fun flags() {
        for (yes in listOf(true, 1L, 0.5, "1", " TRUE ", "yes")) {
            assertTrue("$yes", Json.bool(mapOf("k" to yes), "k"))
        }
        for (no in listOf(false, 0L, "0", "false", "", "no", "2", "on", null, listOf(1))) {
            assertFalse("$no", Json.bool(mapOf("k" to no), "k"))
        }
        assertFalse(Json.bool(null, "k"))
    }

    @Test
    fun objects() {
        val inner = o["o"]
        assertTrue(Json.isObject(inner))
        assertSame(inner, Json.obj(inner))
        assertSame(inner, Json.objectOrEmpty(o, "o"))
        assertSame(inner, Json.objectOrNull(o, "o"))
        for (key in listOf("l", "no", "null", "missing")) {
            assertFalse(key, Json.isObject(o[key]))
            assertTrue(key, Json.objectOrEmpty(o, key).isEmpty())
            assertNull(key, Json.objectOrNull(o, key))
        }
        assertNotSame(Json.newObject(), Json.newObject())
    }
}
