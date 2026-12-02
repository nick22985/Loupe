package com.nick22985.forensics.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
class CalculatorTest {
	private static double eval(String text) throws CalcException {
		return new Calculator(text).evaluate();
	}

	@Test
	void precedence() throws Exception {
		assertEquals(14, eval("2 + 3 * 4"));
		assertEquals(20, eval("(2 + 3) * 4"));
		assertEquals(1, eval("7 % 3"));
		assertEquals(2.5, eval("10 / 4"));
		assertEquals(5, eval("10 - 3 - 2"));
		assertEquals(1, eval("8 / 4 / 2"));
		assertEquals(18, eval("2 * 3 ^ 2"));
	}

	@Test
	void powerIsRightAssociative() throws Exception {
		assertEquals(512, eval("2 ^ 3 ^ 2"));
		assertEquals(0.5, eval("2^-1"));
	}

	@Test
	void unaryMinus() throws Exception {
		assertEquals(-4, eval("-2 ^ 2"));
		assertEquals(4, eval("(-2) ^ 2"));
		assertEquals(5, eval("2 - -3"));
		assertEquals(-6, eval("-(2 * 3)"));
		assertEquals(0, eval("-0"));
	}

	@Test
	void decimalsAndFunctions() throws Exception {
		assertEquals(0.75, eval(".5 + 0.25"));
		assertEquals(3, eval("sqrt(9)"));
		assertEquals(1, eval("min(4, 1, 7)"));
		assertEquals(7, eval("MAX(4, 1, 7)"));
		assertEquals(3, eval("abs(-3)"));
		assertEquals(3, eval("round(2.5)"));
		assertEquals(5, eval("sqrt(3^2 + 4^2)"));
	}

	@Test
	void errors() {
		assertTrue(assertThrows(CalcException.class, () -> eval("1 / 0")).getMessage().contains("division by zero"));
		assertTrue(assertThrows(CalcException.class, () -> eval("5 % (2 - 2)")).getMessage().contains("division by zero"));
		assertThrows(CalcException.class, () -> eval(""));
		assertThrows(CalcException.class, () -> eval("2 +"));
		assertThrows(CalcException.class, () -> eval("(2"));
		assertThrows(CalcException.class, () -> eval("2 2"));
		assertThrows(CalcException.class, () -> eval("1.2.3"));
		assertThrows(CalcException.class, () -> eval("foo(1)"));
		assertThrows(CalcException.class, () -> eval("sqrt(1, 2)"));
		assertThrows(CalcException.class, () -> eval("sqrt(-1)"));
		assertThrows(CalcException.class, () -> eval("10 ^ 400"));
		assertEquals(2, assertThrows(CalcException.class, () -> eval("1 $ 2")).position());
	}
}
