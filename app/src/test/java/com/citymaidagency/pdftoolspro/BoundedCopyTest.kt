package com.citymaidagency.pdftoolspro
import org.junit.Test
import org.junit.Assert.*
import java.io.*
class BoundedCopyTest {
 @Test fun copiesWithinLimit(){val out=ByteArrayOutputStream();assertEquals(3L,copyBounded(ByteArrayInputStream(byteArrayOf(1,2,3)),out,3));assertArrayEquals(byteArrayOf(1,2,3),out.toByteArray())}
 @Test(expected=IllegalArgumentException::class) fun rejectsOversize(){copyBounded(ByteArrayInputStream(ByteArray(4)),ByteArrayOutputStream(),3)}
}
