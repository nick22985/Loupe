package com.nick22985.designer.export;

import com.nick22985.designer.util.ExportUtil;
import com.nick22985.designer.util.JavaSourceUtil;
import com.nick22985.lib.nbt.Tag;
import com.nick22985.lib.text.ClickEvent;
import com.nick22985.lib.text.Content;
import com.nick22985.lib.text.HoverEvent;
import com.nick22985.lib.text.KeybindContent;
import com.nick22985.lib.text.LiteralContent;
import com.nick22985.lib.text.ScoreContent;
import com.nick22985.lib.text.SelectorContent;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.text.TextColor;
import com.nick22985.lib.text.TextSpan;
import com.nick22985.lib.text.TranslatableContent;
import com.nick22985.lib.util.JsonUtil;
import com.nick22985.lib.util.TagTreeUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PaperTextWriter {
	private static final String COMPONENT = "net.kyori.adventure.text.Component";
	private static final String STYLE = "net.kyori.adventure.text.format.Style";
	private static final String KEY = "net.kyori.adventure.key.Key";
	private static final String CLICK = "net.kyori.adventure.text.event.ClickEvent";

	private final PaperContext context;
	private final PaperExprWriter expr;

	public PaperTextWriter(PaperContext context, PaperExprWriter expr) {
		this.context = context;
		this.expr = expr;
	}

	public String empty() {
		return this.context.use(COMPONENT) + ".empty()";
	}

	public String component(Text text, CodeScope scope) {
		if (text == null || text.isEmpty() && text.style().isEmpty()) {
			return this.empty();
		}
		if (!this.dynamic(text)) {
			return this.tree(text, scope);
		}
		List<String> parts = new ArrayList<>();
		for (TextSpan span : text.flatten()) {
			if (!span.text().isEmpty()) {
				parts.add(this.literal(this.expr.string(span.text(), scope), this.style(span.style(), scope)));
			}
		}
		if (parts.isEmpty()) {
			return this.empty();
		}
		if (parts.size() == 1) {
			return parts.get(0);
		}
		StringBuilder out = new StringBuilder(this.context.use(COMPONENT) + ".text()");
		for (String part : parts) {
			out.append(".append(").append(part).append(')');
		}
		return out.append(".build()").toString();
	}

	public boolean dynamic(Text text) {
		if (!this.context.templated()) {
			return false;
		}
		for (TextSpan span : text.flatten()) {
			if (this.expr.dynamic(span.text()) || this.dynamic(span.style())) {
				return true;
			}
		}
		return false;
	}

	public boolean dynamic(Style style) {
		if (!this.context.templated() || style == null) {
			return false;
		}
		ClickEvent click = style.clickEvent();
		if (click != null && (this.expr.dynamic(click.value()) || click.payload() != null && this.expr.dynamic(this.json(click.payload())))) {
			return true;
		}
		HoverEvent hover = style.hoverEvent();
		return hover != null && hover.text() != null && this.dynamic(hover.text());
	}

	private String literal(String value, String style) {
		return this.context.use(COMPONENT) + ".text(" + value + (style == null ? "" : ", " + style) + ")";
	}

	private String tree(Text text, CodeScope scope) {
		Content content = text.content();
		String style = this.style(text.style(), scope);
		String component = this.context.use(COMPONENT);
		String out;
		if (content instanceof LiteralContent) {
			String value = ((LiteralContent) content).text();
			out = value.isEmpty() && style == null ? component + ".empty()" : this.literal(JavaSourceUtil.quote(value), style);
		} else if (content instanceof TranslatableContent) {
			TranslatableContent translatable = (TranslatableContent) content;
			List<String> args = new ArrayList<>();
			args.add(JavaSourceUtil.quote(translatable.key()));
			if (translatable.fallback() != null) {
				args.add(JavaSourceUtil.quote(translatable.fallback()));
			}
			if (style != null) {
				args.add(style);
			}
			for (Object arg : translatable.args()) {
				args.add(arg instanceof Text ? this.component((Text) arg, scope) : this.literal(JavaSourceUtil.quote(String.valueOf(arg)), null));
			}
			out = component + ".translatable(" + String.join(", ", args) + ")";
		} else if (content instanceof KeybindContent) {
			out = component + ".keybind(" + JavaSourceUtil.quote(((KeybindContent) content).key()) + (style == null ? "" : ", " + style) + ")";
		} else if (content instanceof ScoreContent) {
			ScoreContent score = (ScoreContent) content;
			out = component + ".score(" + JavaSourceUtil.quote(score.name()) + ", " + JavaSourceUtil.quote(score.objective()) + ")" + (style == null ? "" : ".style(" + style + ")");
		} else if (content instanceof SelectorContent) {
			out = component + ".selector(" + JavaSourceUtil.quote(((SelectorContent) content).pattern()) + ")" + (style == null ? "" : ".style(" + style + ")");
		} else {
			this.context.warn("NBT text components are written as plain text");
			out = this.literal(JavaSourceUtil.quote(content.plain()), style);
		}
		StringBuilder builder = new StringBuilder(out);
		for (Text sibling : text.siblings()) {
			builder.append(".append(").append(this.tree(sibling, scope)).append(')');
		}
		return builder.toString();
	}

	public String styleOrEmpty(Style style, CodeScope scope) {
		String out = this.style(style, scope);
		return out == null ? this.context.use(STYLE) + ".empty()" : out;
	}

	public String style(Style style, CodeScope scope) {
		if (style == null || style.isEmpty()) {
			return null;
		}
		String format = "net.kyori.adventure.text.format.";
		StringBuilder out = new StringBuilder(this.context.use(STYLE) + ".style()");
		TextColor color = style.color();
		if (color != null) {
			String value = color.named() != null ? this.context.use(format + "NamedTextColor") + "." + color.named().name() : this.context.use(format + "TextColor") + ".color(" + String.format(Locale.ROOT, "0x%06X", color.rgb() & 0xFFFFFF) + ")";
			out.append(".color(").append(value).append(')');
		}
		if (style.shadowColor() != null) {
			out.append(".shadowColor(").append(this.context.use(format + "ShadowColor")).append(".shadowColor(").append(String.format(Locale.ROOT, "0x%08X", style.shadowColor())).append("))");
		}
		this.decoration(out, "BOLD", style.bold());
		this.decoration(out, "ITALIC", style.italic());
		this.decoration(out, "UNDERLINED", style.underlined());
		this.decoration(out, "STRIKETHROUGH", style.strikethrough());
		this.decoration(out, "OBFUSCATED", style.obfuscated());
		if (style.font() != null) {
			out.append(".font(").append(this.key(JavaSourceUtil.quote(style.font()))).append(')');
		}
		if (style.insertion() != null) {
			out.append(".insertion(").append(JavaSourceUtil.quote(style.insertion())).append(')');
		}
		if (style.clickEvent() != null) {
			String click = this.click(style.clickEvent(), scope);
			if (click != null) {
				out.append(".clickEvent(").append(click).append(')');
			}
		}
		if (style.hoverEvent() != null) {
			String hover = this.hover(style.hoverEvent(), scope);
			if (hover != null) {
				out.append(".hoverEvent(").append(hover).append(')');
			}
		}
		String value = out.append(".build()").toString();
		return this.dynamic(style) ? value : this.context.style(value);
	}

	private void decoration(StringBuilder out, String name, Boolean value) {
		if (value != null) {
			out.append(".decoration(").append(this.context.use("net.kyori.adventure.text.format.TextDecoration")).append('.').append(name).append(", ").append(value).append(')');
		}
	}

	public String key(String value) {
		return this.context.use(KEY) + ".key(" + value + ")";
	}

	public String click(ClickEvent click, CodeScope scope) {
		String event = this.context.use(CLICK);
		String value = click.value() == null ? "" : click.value();
		switch (click.action()) {
			case OPEN_URL:
				return event + ".openUrl(" + this.expr.string(value, scope) + ")";
			case OPEN_FILE:
				this.context.warn("Servers can't send open_file click events, so the game ignores them");
				return event + ".openFile(" + this.expr.string(value, scope) + ")";
			case RUN_COMMAND:
				return event + ".runCommand(" + this.expr.string(value, scope) + ")";
			case SUGGEST_COMMAND:
				return event + ".suggestCommand(" + this.expr.string(value, scope) + ")";
			case COPY_TO_CLIPBOARD:
				return event + ".copyToClipboard(" + this.expr.string(value, scope) + ")";
			case CHANGE_PAGE:
				return event + ".changePage(" + (this.expr.dynamic(value) ? this.expr.string(value, scope) : String.valueOf(ExportUtil.parseInt(value.strip(), 1))) + ")";
			case SHOW_DIALOG:
				String dialog = this.dialog(value, scope);
				return dialog == null ? null : event + ".showDialog(" + dialog + ")";
			case CUSTOM:
				return event + ".custom(" + this.key(this.expr.string(value, scope)) + ", " + this.payload(click.payload(), "{}", scope) + ")";
			default:
				return null;
		}
	}

	public String dialog(String value, CodeScope scope) {
		if (value.strip().startsWith("{")) {
			this.context.warn("Inline dialogs in show_dialog actions are left out. Register the dialog and use its id");
			return null;
		}
		return this.context.use("io.papermc.paper.registry.RegistryAccess") + ".registryAccess().getRegistry(" + this.context.use("io.papermc.paper.registry.RegistryKey") + ".DIALOG).getOrThrow(" + this.key(this.expr.string(value.strip(), scope)) + ")";
	}

	public String payload(Object tree, String fallback, CodeScope scope) {
		String holder = this.context.use("net.kyori.adventure.nbt.api.BinaryTagHolder");
		if (tree == null) {
			return fallback == null ? "null" : holder + ".binaryTagHolder(" + JavaSourceUtil.quote(fallback) + ")";
		}
		return holder + ".binaryTagHolder(" + this.expr.escaped(this.json(tree), scope) + ")";
	}

	public String json(Object tree) {
		if (tree instanceof String) {
			return (String) tree;
		}
		return JsonUtil.write(tree instanceof Tag ? TagTreeUtil.toTree((Tag) tree) : tree);
	}

	private String hover(HoverEvent hover, CodeScope scope) {
		String event = this.context.use("net.kyori.adventure.text.event.HoverEvent");
		switch (hover.action()) {
			case SHOW_TEXT:
				return event + ".showText(" + this.component(hover.text(), scope) + ")";
			case SHOW_ITEM:
				if (hover.data() != null) {
					this.context.warn("Item components in hover events are left out");
				}
				return event + ".showItem(" + this.key(JavaSourceUtil.quote(hover.id())) + ", " + Math.max(1, hover.count()) + ")";
			case SHOW_ENTITY:
				String name = hover.text() == null ? "" : ", " + this.component(hover.text(), scope);
				return event + ".showEntity(" + this.key(JavaSourceUtil.quote(hover.id())) + ", " + this.context.use("java.util.UUID") + ".fromString(" + JavaSourceUtil.quote(hover.uuid().toString()) + ")" + name + ")";
			default:
				return null;
		}
	}
}
