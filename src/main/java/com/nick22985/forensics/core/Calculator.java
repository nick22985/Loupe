package com.nick22985.forensics.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class Calculator {
	private final String text;
	private int pos;

	public Calculator(String text) {
		this.text = text == null ? "" : text;
	}

	public double evaluate() throws CalcException {
		this.pos = 0;
		this.skip();
		if (this.pos >= this.text.length()) {
			throw new CalcException("empty expression", 0);
		}
		double value = this.expression();
		this.skip();
		if (this.pos < this.text.length()) {
			throw new CalcException("unexpected '" + this.text.charAt(this.pos) + "'", this.pos);
		}
		if (Double.isNaN(value) || Double.isInfinite(value)) {
			throw new CalcException("result is not a number", this.pos);
		}
		return value == 0 ? 0 : value;
	}

	private double expression() throws CalcException {
		double value = this.term();
		while (true) {
			if (this.eat('+')) {
				value += this.term();
			} else if (this.eat('-')) {
				value -= this.term();
			} else {
				return value;
			}
		}
	}

	private double term() throws CalcException {
		double value = this.unary();
		while (true) {
			int at = this.pos;
			if (this.eat('*')) {
				value *= this.unary();
			} else if (this.eat('/')) {
				double divisor = this.unary();
				if (divisor == 0) {
					throw new CalcException("division by zero", at);
				}
				value /= divisor;
			} else if (this.eat('%')) {
				double divisor = this.unary();
				if (divisor == 0) {
					throw new CalcException("division by zero", at);
				}
				value %= divisor;
			} else {
				return value;
			}
		}
	}

	private double unary() throws CalcException {
		if (this.eat('-')) {
			return -this.unary();
		}
		if (this.eat('+')) {
			return this.unary();
		}
		return this.power();
	}

	private double power() throws CalcException {
		double base = this.primary();
		if (this.eat('^')) {
			return Math.pow(base, this.unary());
		}
		return base;
	}

	private double primary() throws CalcException {
		this.skip();
		int start = this.pos;
		if (this.eat('(')) {
			double value = this.expression();
			this.expect(')');
			return value;
		}
		if (this.pos < this.text.length() && (Character.isDigit(this.text.charAt(this.pos)) || this.text.charAt(this.pos) == '.')) {
			return this.number();
		}
		if (this.pos < this.text.length() && Character.isLetter(this.text.charAt(this.pos))) {
			while (this.pos < this.text.length() && Character.isLetter(this.text.charAt(this.pos))) {
				this.pos++;
			}
			return this.function(this.text.substring(start, this.pos).toLowerCase(Locale.ROOT), start);
		}
		if (this.pos >= this.text.length()) {
			throw new CalcException("unexpected end", this.pos);
		}
		throw new CalcException("unexpected '" + this.text.charAt(this.pos) + "'", this.pos);
	}

	private double number() throws CalcException {
		int start = this.pos;
		while (this.pos < this.text.length() && (Character.isDigit(this.text.charAt(this.pos)) || this.text.charAt(this.pos) == '.')) {
			this.pos++;
		}
		try {
			return Double.parseDouble(this.text.substring(start, this.pos));
		} catch (NumberFormatException e) {
			throw new CalcException("bad number '" + this.text.substring(start, this.pos) + "'", start);
		}
	}

	private double function(String name, int start) throws CalcException {
		this.expect('(');
		List<Double> args = new ArrayList<>();
		if (!this.eat(')')) {
			do {
				args.add(this.expression());
			} while (this.eat(','));
			this.expect(')');
		}
		switch (name) {
			case "sqrt" -> {
				this.arity(name, args, 1, start);
				if (args.get(0) < 0) {
					throw new CalcException("square root of a negative number", start);
				}
				return Math.sqrt(args.get(0));
			}
			case "abs" -> {
				this.arity(name, args, 1, start);
				return Math.abs(args.get(0));
			}
			case "round" -> {
				this.arity(name, args, 1, start);
				return Math.round(args.get(0));
			}
			case "min", "max" -> {
				if (args.isEmpty()) {
					throw new CalcException(name + " needs at least one argument", start);
				}
				double value = args.get(0);
				for (double arg : args) {
					value = name.equals("min") ? Math.min(value, arg) : Math.max(value, arg);
				}
				return value;
			}
			default -> throw new CalcException("unknown function '" + name + "'", start);
		}
	}

	private void arity(String name, List<Double> args, int count, int start) throws CalcException {
		if (args.size() != count) {
			throw new CalcException(name + " takes " + count + " argument" + (count == 1 ? "" : "s"), start);
		}
	}

	private void expect(char c) throws CalcException {
		if (!this.eat(c)) {
			throw new CalcException("expected '" + c + "'", this.pos);
		}
	}

	private boolean eat(char c) {
		this.skip();
		if (this.pos < this.text.length() && this.text.charAt(this.pos) == c) {
			this.pos++;
			return true;
		}
		return false;
	}

	private void skip() {
		while (this.pos < this.text.length() && Character.isWhitespace(this.text.charAt(this.pos))) {
			this.pos++;
		}
	}
}
