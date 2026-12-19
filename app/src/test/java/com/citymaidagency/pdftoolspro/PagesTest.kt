package com.citymaidagency.pdftoolspro
import org.junit.Test
import org.junit.Assert.assertEquals
class PagesTest {
 @Test fun ranges(){assertEquals(listOf(0,2,3,4),parsePages("1,3-5",5))}
 @Test fun duplicates(){assertEquals(listOf(1,0,1),parsePages("2,1,2",2))}
 @Test(expected=IllegalArgumentException::class) fun invalid(){parsePages("4",3)}
}
