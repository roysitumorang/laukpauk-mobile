package id.laukpauk.ui.common;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** What a code box keeps of typed, pasted or autofilled text, from the box it arrived in on. */
public class CodeBoxesTest {

    @Test
    public void keepsOnlyDigits() {
        assertEquals("123456", CodeBoxes.digits("123 456", 0, 6));
        assertEquals("123456", CodeBoxes.digits("Kode: 12-34-56.", 0, 6));
        assertEquals("", CodeBoxes.digits("abc", 0, 6));
        assertEquals("", CodeBoxes.digits(null, 0, 6));
    }

    @Test
    public void stopsAtTheLastBox() {
        assertEquals("123456", CodeBoxes.digits("12345678", 0, 6));
        assertEquals("1234", CodeBoxes.digits("123456", 2, 6));
        assertEquals("1", CodeBoxes.digits("123456", 5, 6));
    }
}
