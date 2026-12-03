package de.uni_passau.fim.se2.se.test_prioritisation.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

// LLM-generated, see LLM/02_generator_and_dof.md
class UtilsTest {

    @Test
    void degreesOfFreedomIsNumberOfTestsMinusOne() {
        assertEquals(1, Utils.degreesOfFreedom(2));
        assertEquals(2, Utils.degreesOfFreedom(3));
        assertEquals(3, Utils.degreesOfFreedom(4));
        assertEquals(31, Utils.degreesOfFreedom(32));
        assertEquals(99, Utils.degreesOfFreedom(100));
    }

    @Test
    void degreesOfFreedomOfSingleTestIsZero() {
        assertEquals(0, Utils.degreesOfFreedom(1));
    }

    @Test
    void degreesOfFreedomOfNoTestsIsZero() {
        assertEquals(0, Utils.degreesOfFreedom(0));
    }

    @Test
    void degreesOfFreedomOfNegativeNumberOfTestsIsZero() {
        assertEquals(0, Utils.degreesOfFreedom(-1));
        assertEquals(0, Utils.degreesOfFreedom(-5));
    }

    @Test
    void degreesOfFreedomDoesNotOverflow() {
        assertEquals(Integer.MAX_VALUE - 1, Utils.degreesOfFreedom(Integer.MAX_VALUE));
        assertEquals(0, Utils.degreesOfFreedom(Integer.MIN_VALUE));
    }
}
