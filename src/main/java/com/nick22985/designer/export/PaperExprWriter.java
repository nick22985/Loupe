package com.nick22985.designer.export;

import com.nick22985.designer.template.TemplateUtil;
import com.nick22985.designer.util.JavaSourceUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PaperExprWriter {
	private static final String[] OPERATORS = {">=", "<=", "!=", "==", ">", "<"};
	private static final String OBJECTS = "java.util.Objects";

	private final PaperContext context;

	public PaperExprWriter(PaperContext context) {
		this.context = context;
	}

	public boolean dynamic(String template) {
		return this.context.templated() && TemplateUtil.placeholders(template);
	}

	public String string(String template, CodeScope scope) {
		return this.join(template, scope, false);
	}

	public String escaped(String template, CodeScope scope) {
		return this.join(template, scope, true);
	}

	public CodeValue value(String template, CodeScope scope) {
		if (!this.dynamic(template)) {
			return null;
		}
		Matcher matcher = TemplateUtil.PLACEHOLDER.matcher(template.strip());
		return matcher.matches() && matcher.group(2) == null ? scope.resolve(matcher.group(1)) : null;
	}

	private String join(String template, CodeScope scope, boolean escape) {
		String raw = template == null ? "" : template;
		if (!this.dynamic(raw)) {
			return JavaSourceUtil.quote(raw);
		}
		Matcher matcher = TemplateUtil.PLACEHOLDER.matcher(raw);
		List<String> parts = new ArrayList<>();
		boolean first = true;
		StringBuilder literal = new StringBuilder();
		int at = 0;
		while (matcher.find()) {
			literal.append(raw, at, matcher.start());
			at = matcher.end();
			CodeValue value = scope.resolve(matcher.group(1));
			if (value == null) {
				this.missing(matcher.group());
				literal.append(matcher.group(2) != null ? matcher.group(2) : matcher.group());
				continue;
			}
			if (literal.length() > 0) {
				parts.add(JavaSourceUtil.quote(literal.toString()));
				literal.setLength(0);
			}
			String expr = this.text(value, matcher.group(2));
			boolean string = value.type().kind() == DataKind.STRING || matcher.group(2) != null && !value.type().primitive();
			if (escape) {
				this.context.escape();
				expr = "escape(" + (string ? expr : "String.valueOf(" + expr + ")") + ")";
				string = true;
			}
			if (parts.isEmpty() && !string) {
				expr = "String.valueOf(" + expr + ")";
			}
			parts.add(expr);
			first = false;
		}
		literal.append(raw.substring(at));
		if (literal.length() > 0 || first) {
			parts.add(JavaSourceUtil.quote(literal.toString()));
		}
		return String.join(" + ", parts);
	}

	private String text(CodeValue value, String fallback) {
		if (value.type().primitive()) {
			return value.expr();
		}
		if (fallback != null) {
			return this.context.use(OBJECTS) + ".toString(" + value.expr() + ", " + JavaSourceUtil.quote(fallback) + ")";
		}
		return value.type().kind() == DataKind.STRING ? value.expr() : "String.valueOf(" + value.expr() + ")";
	}

	private void missing(String placeholder) {
		this.context.warn(placeholder + " has no value in the sample data, so the code keeps it as written");
	}

	public CodeValue list(String path, CodeScope scope) {
		CodeValue value = scope.resolve(path.strip());
		if (value == null) {
			this.context.warn("Repeat for " + path.strip() + " has no list in the sample data, so the part is written once");
			return null;
		}
		if (value.type().kind() != DataKind.LIST) {
			this.context.warn("Repeat for " + path.strip() + " is not a list in the sample data, so the part is written once");
			return null;
		}
		return value;
	}

	public String condition(String condition, CodeScope scope) {
		if (!this.context.templated() || condition == null || condition.isBlank()) {
			return null;
		}
		String[] groups = condition.split("\\|\\|");
		List<String> any = new ArrayList<>();
		for (String group : groups) {
			List<String> all = new ArrayList<>();
			for (String atom : group.split("&&")) {
				all.add(this.atom(atom.strip(), scope));
			}
			String joined = String.join(" && ", all);
			any.add(groups.length > 1 && all.size() > 1 ? "(" + joined + ")" : joined);
		}
		return String.join(" || ", any);
	}

	private String atom(String atom, CodeScope scope) {
		if (atom.startsWith("!") && !atom.startsWith("!=")) {
			String inner = this.atom(atom.substring(1).strip(), scope);
			return inner.matches("[\\w.()]+") ? "!" + inner : "!(" + inner + ")";
		}
		for (String operator : OPERATORS) {
			int at = atom.indexOf(operator);
			if (at > 0) {
				return this.compare(atom.substring(0, at).strip(), operator, this.unquote(atom.substring(at + operator.length()).strip()), scope);
			}
		}
		CodeValue value = scope.resolve(atom);
		if (value == null) {
			this.context.warn("Show if " + atom + " has no value in the sample data, so the code treats it as false");
			return "false";
		}
		return this.truthy(value);
	}

	private String truthy(CodeValue value) {
		switch (value.type().kind()) {
			case BOOLEAN:
				return value.expr();
			case INT:
			case LONG:
			case DOUBLE:
				return value.expr() + " != 0";
			case STRING:
			case LIST:
				return value.expr() + " != null && !" + value.expr() + ".isEmpty()";
			default:
				return value.expr() + " != null";
		}
	}

	private String compare(String path, String operator, String right, CodeScope scope) {
		CodeValue left = scope.resolve(path);
		if (left == null) {
			this.context.warn("Show if " + path + " has no value in the sample data, so the code treats the comparison as false");
			return "false";
		}
		DataType type = left.type();
		if (type.numeric() && right.matches("-?\\d+(\\.\\d+)?")) {
			return left.expr() + " " + operator + " " + right;
		}
		boolean equality = "==".equals(operator) || "!=".equals(operator);
		if (type.kind() == DataKind.BOOLEAN && equality && ("true".equals(right) || "false".equals(right))) {
			return "true".equals(right) == "==".equals(operator) ? left.expr() : "!" + left.expr();
		}
		if (equality) {
			String text = type.kind() == DataKind.STRING ? left.expr() : "String.valueOf(" + left.expr() + ")";
			return ("!=".equals(operator) ? "!" : "") + JavaSourceUtil.quote(right) + ".equals(" + text + ")";
		}
		return this.context.use(OBJECTS) + ".toString(" + left.expr() + ", \"\").compareTo(" + JavaSourceUtil.quote(right) + ") " + operator + " 0";
	}

	private String unquote(String value) {
		if (value.length() >= 2 && (value.startsWith("\"") && value.endsWith("\"") || value.startsWith("'") && value.endsWith("'"))) {
			return value.substring(1, value.length() - 1);
		}
		return value;
	}
}
