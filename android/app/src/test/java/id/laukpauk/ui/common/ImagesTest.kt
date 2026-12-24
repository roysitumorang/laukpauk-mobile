package id.laukpauk.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test

class ImagesTest {

    @Test
    fun `the small copy of a stored photo, and other URLs as they are`() {
        assertEquals("https://cdn/a_thumb.webp", Images.smallCopy("https://cdn/a.webp"))
        assertEquals("https://cdn/a_thumb.webp", Images.smallCopy("https://cdn/a_thumb.webp"))
        assertEquals("https://cdn/a.jpg", Images.smallCopy("https://cdn/a.jpg"))
        assertEquals("", Images.smallCopy(null))
    }

    @Test
    fun `cleartext URLs are upgraded`() {
        assertEquals("https://cdn/a.webp", Images.product(" HTTP://cdn/a.webp "))
        assertEquals("https://cdn/a.webp", Images.product("https://cdn/a.webp"))
        assertEquals("", Images.product(null))
    }
}
