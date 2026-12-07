package com.nick22985.designer.template;

import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.text.ClickEvent;
import com.nick22985.lib.text.HoverAction;
import com.nick22985.lib.text.HoverEvent;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.text.TextSpan;
import com.nick22985.lib.util.JsonUtil;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class TemplateUtil {
	public static final String INDEX = "index";
	public static final Pattern PLACEHOLDER = Pattern.compile("\\{([A-Za-z_][A-Za-z0-9_.]*)(?:\\|([^{}]*))?}");
	private static final String[] OPERATORS = {">=", "<=", "!=", "==", ">", "<"};
	private static final double WHOLE_LIMIT = 1e15;

	private TemplateUtil() {
	}

	public static Scope data(String json) throws JsonException {
		if (json == null || json.isBlank()) {
			return Scope.EMPTY;
		}
		Object data = JsonUtil.parse(json, true);
		if (!(data instanceof Map)) {
			throw new JsonException("The sample data has to be a JSON object", 0);
		}
		return Scope.of(data);
	}

	public static Object child(Object current, String segment) {
		if (current instanceof Map) {
			return ((Map<?, ?>) current).get(segment);
		}
		if (current instanceof List) {
			List<?> list = (List<?>) current;
			if ("size".equals(segment)) {
				return list.size();
			}
			try {
				int index = Integer.parseInt(segment);
				return index >= 0 && index < list.size() ? list.get(index) : null;
			} catch (NumberFormatException e) {
				return null;
			}
		}
		if (current instanceof String && "size".equals(segment)) {
			return ((String) current).length();
		}
		return null;
	}

	public static boolean placeholders(String text) {
		return text != null && PLACEHOLDER.matcher(text).find();
	}

	public static String fill(String text, Scope scope) {
		if (text == null || text.indexOf('{') < 0) {
			return text;
		}
		Matcher matcher = PLACEHOLDER.matcher(text);
		StringBuilder out = new StringBuilder();
		while (matcher.find()) {
			Object value = scope.get(matcher.group(1));
			String replacement = value != null ? TemplateUtil.format(value) : matcher.group(2) != null ? matcher.group(2) : matcher.group();
			matcher.appendReplacement(out, Matcher.quoteReplacement(replacement));
		}
		matcher.appendTail(out);
		return out.toString();
	}

	public static Text fill(Text text, Scope scope) {
		if (text == null || !TemplateUtil.mentions(text)) {
			return text;
		}
		List<TextSpan> spans = new ArrayList<>();
		for (TextSpan span : text.flatten()) {
			spans.add(new TextSpan(TemplateUtil.fill(span.text(), scope), TemplateUtil.fill(span.style(), scope)));
		}
		return Text.fromSpans(spans);
	}

	public static Style fill(Style style, Scope scope) {
		Style out = style;
		ClickEvent click = style.clickEvent();
		if (click != null) {
			out = out.withClickEvent(new ClickEvent(click.action(), TemplateUtil.fill(click.value(), scope), TemplateUtil.fillTree(click.payload(), scope)));
		}
		HoverEvent hover = style.hoverEvent();
		if (hover != null && hover.action() == HoverAction.SHOW_TEXT && hover.text() != null) {
			out = out.withHoverEvent(HoverEvent.showText(TemplateUtil.fill(hover.text(), scope)));
		}
		return out;
	}

	public static Object fillTree(Object tree, Scope scope) {
		if (tree instanceof String) {
			return TemplateUtil.fill((String) tree, scope);
		}
		if (tree instanceof Map) {
			Map<Object, Object> out = new LinkedHashMap<>();
			for (Map.Entry<?, ?> entry : ((Map<?, ?>) tree).entrySet()) {
				out.put(entry.getKey(), TemplateUtil.fillTree(entry.getValue(), scope));
			}
			return out;
		}
		if (tree instanceof List) {
			List<Object> out = new ArrayList<>();
			for (Object element : (List<?>) tree) {
				out.add(TemplateUtil.fillTree(element, scope));
			}
			return out;
		}
		return tree;
	}

	private static boolean mentions(Text text) {
		for (TextSpan span : text.flatten()) {
			if (span.text().indexOf('{') >= 0) {
				return true;
			}
			Style style = span.style();
			if (style.clickEvent() != null || style.hoverEvent() != null) {
				return true;
			}
		}
		return false;
	}

	public static List<Scope> each(String repeat, String name, Scope scope) {
		List<Scope> scopes = new ArrayList<>();
		if (repeat == null || repeat.isBlank()) {
			scopes.add(scope);
			return scopes;
		}
		Object value = scope.get(repeat.strip());
		List<?> items = value instanceof List ? (List<?>) value : value instanceof Map ? new ArrayList<>(((Map<?, ?>) value).values()) : List.of();
		String as = name == null || name.isBlank() ? "item" : name.strip();
		for (int i = 0; i < items.size(); i++) {
			scopes.add(scope.with(INDEX, i + 1).with(as, items.get(i)));
		}
		return scopes;
	}

	public static boolean test(String condition, Scope scope) {
		if (condition == null || condition.isBlank()) {
			return true;
		}
		for (String any : condition.split("\\|\\|")) {
			boolean all = true;
			for (String atom : any.split("&&")) {
				if (!TemplateUtil.atom(atom.strip(), scope)) {
					all = false;
					break;
				}
			}
			if (all) {
				return true;
			}
		}
		return false;
	}

	private static boolean atom(String atom, Scope scope) {
		if (atom.startsWith("!") && !atom.startsWith("!=")) {
			return !TemplateUtil.atom(atom.substring(1).strip(), scope);
		}
		for (String operator : OPERATORS) {
			int at = atom.indexOf(operator);
			if (at > 0) {
				Object left = scope.get(atom.substring(0, at).strip());
				String right = TemplateUtil.unquote(atom.substring(at + operator.length()).strip());
				return TemplateUtil.compare(left, right, operator);
			}
		}
		return TemplateUtil.truthy(scope.get(atom));
	}

	private static String unquote(String value) {
		if (value.length() >= 2 && (value.startsWith("\"") && value.endsWith("\"") || value.startsWith("'") && value.endsWith("'"))) {
			return value.substring(1, value.length() - 1);
		}
		return value;
	}

	private static boolean compare(Object left, String right, String operator) {
		Double a = TemplateUtil.number(left);
		Double b = TemplateUtil.number(right);
		int order;
		if (a != null && b != null) {
			order = Double.compare(a, b);
		} else {
			order = (left == null ? "" : TemplateUtil.format(left)).compareTo(right);
		}
		switch (operator) {
			case "==":
				return order == 0;
			case "!=":
				return order != 0;
			case ">":
				return order > 0;
			case "<":
				return order < 0;
			case ">=":
				return order >= 0;
			default:
				return order <= 0;
		}
	}

	private static Double number(Object value) {
		if (value instanceof Number) {
			return ((Number) value).doubleValue();
		}
		if (value instanceof String) {
			try {
				return Double.parseDouble((String) value);
			} catch (NumberFormatException e) {
				return null;
			}
		}
		return null;
	}

	public static boolean truthy(Object value) {
		if (value == null) {
			return false;
		}
		if (value instanceof Boolean) {
			return (Boolean) value;
		}
		if (value instanceof Number) {
			return ((Number) value).doubleValue() != 0;
		}
		if (value instanceof String) {
			return !((String) value).isEmpty();
		}
		if (value instanceof Collection) {
			return !((Collection<?>) value).isEmpty();
		}
		if (value instanceof Map) {
			return !((Map<?, ?>) value).isEmpty();
		}
		return true;
	}

	public static String format(Object value) {
		if (value instanceof Double || value instanceof Float) {
			double number = ((Number) value).doubleValue();
			if (number == Math.rint(number) && Math.abs(number) < WHOLE_LIMIT) {
				return Long.toString((long) number);
			}
			return Double.toString(number);
		}
		if (value instanceof Map || value instanceof List) {
			return JsonUtil.write(value);
		}
		return String.valueOf(value);
	}
}
