package me.alllex.alarmin

import org.junit.Assert.assertEquals
import org.junit.Test

class RollTest {

    @Test
    fun `a later time rolls up`() {
        assertEquals(Roll.Up, rollBetween(9, 30, 9, 45))
        assertEquals(Roll.Up, rollBetween(9, 30, 11, 0))
    }

    @Test
    fun `an earlier time rolls down`() {
        assertEquals(Roll.Down, rollBetween(9, 30, 9, 0))
        assertEquals(Roll.Down, rollBetween(21, 30, 13, 55))
    }

    @Test
    fun `flipping to PM rolls left and back to AM rolls right`() {
        assertEquals(Roll.Left, rollBetween(9, 30, 21, 30))
        assertEquals(Roll.Right, rollBetween(23, 0, 11, 0))
    }
}
