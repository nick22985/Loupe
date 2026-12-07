package com.nick22985.designer.export;

import com.nick22985.designer.model.Design;
import com.nick22985.designer.model.FieldSpec;
import com.nick22985.designer.model.Part;
import com.nick22985.designer.model.PartGroup;
import com.nick22985.designer.model.PartKind;
import com.nick22985.designer.template.TemplateUtil;
import com.nick22985.designer.util.ExportUtil;
import com.nick22985.designer.util.JavaSourceUtil;
import com.nick22985.designer.util.PartFieldUtil;
import com.nick22985.lib.nbt.CompoundTag;
import com.nick22985.lib.nbt.SnbtDialect;
import com.nick22985.lib.nbt.SnbtException;
import com.nick22985.lib.nbt.SnbtWriter;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.util.SnbtUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PaperDialogWriter {
	private static final String DIALOG = "io.papermc.paper.registry.data.dialog.";
	private static final String CLICK = "net.kyori.adventure.text.event.ClickEvent";

	private final PaperContext context;
	private final PaperExprWriter expr;
	private final PaperTextWriter text;
	private final PaperLayoutWriter layout;

	public PaperDialogWriter(PaperContext context) {
		this.context = context;
		this.expr = new PaperExprWriter(context);
		this.text = new PaperTextWriter(context, this.expr);
		this.layout = new PaperLayoutWriter(context, this.expr, this.text);
	}

	public CodeWriter create(Design design, CodeScope scope) {
		CodeWriter out = new CodeWriter();
		Part root = design.dialog();
		String type = root.string("type");
		List<Part> body = design.parts(PartGroup.BODY);
		List<Part> inputs = design.parts(PartGroup.INPUT);
		List<Part> buttons = "server_links".equals(type) || "dialog_list".equals(type) ? List.of() : design.parts(PartGroup.BUTTON);
		String list = this.context.use("java.util.List");
		String arrayList = this.context.use("java.util.ArrayList");
		if (!body.isEmpty()) {
			out.line(list + "<" + this.context.use(DIALOG + "body.DialogBody") + "> body = new " + arrayList + "<>();");
			for (Part part : body) {
				this.part(part, scope, out, (each, writer) -> this.body(part, each, writer));
			}
			out.blank();
		}
		if (!inputs.isEmpty()) {
			out.line(list + "<" + this.context.use(DIALOG + "input.DialogInput") + "> inputs = new " + arrayList + "<>();");
			for (Part part : inputs) {
				this.part(part, scope, out, (each, writer) -> this.input(part, each, writer));
			}
			out.blank();
		}
		boolean fixed = true;
		boolean always = false;
		for (Part part : buttons) {
			fixed &= !this.templated(part);
			always |= !this.templated(part);
		}
		if (!buttons.isEmpty() || "multi_action".equals(type)) {
			out.line(list + "<" + this.context.use(DIALOG + "ActionButton") + "> buttons = new " + arrayList + "<>();");
			for (Part part : buttons) {
				this.part(part, scope, out, (each, writer) -> writer.line("buttons.add(" + this.button(part, each, writer) + ");"));
			}
			if ("multi_action".equals(type) && !always && !buttons.isEmpty()) {
				out.open("if (buttons.isEmpty())");
				out.line("buttons.add(" + this.fallback("Button", "say Hello") + ");");
				out.close();
			} else if ("multi_action".equals(type) && buttons.isEmpty()) {
				out.line("buttons.add(" + this.fallback("Button", "say Hello") + ");");
			}
			out.blank();
		}
		String exit = null;
		if (design.usesExit()) {
			exit = "exit";
			out.line(this.context.use(DIALOG + "ActionButton") + " exit = " + this.button(design.exit(), scope, out) + ";");
		}
		this.base(root, scope, !body.isEmpty(), !inputs.isEmpty(), out);
		out.line(this.context.use(DIALOG + "type.DialogType") + " type = " + this.type(root, buttons.size(), fixed, exit) + ";");
		out.line("return " + this.context.use("io.papermc.paper.dialog.Dialog") + ".create(builder -> builder.empty().base(base).type(type));");
		return out;
	}

	private boolean templated(Part part) {
		return this.context.templated() && (!part.string("repeat").isBlank() || !part.string("show_if").isBlank());
	}

	private void part(Part part, CodeScope scope, CodeWriter out, BiConsumer<CodeScope, CodeWriter> emit) {
		if (!this.context.templated()) {
			emit.accept(scope, out);
			return;
		}
		CodeValue list = part.string("repeat").isBlank() ? null : this.expr.list(part.string("repeat"), scope);
		if (list == null) {
			String condition = this.expr.condition(part.string("show_if"), scope);
			if (condition == null) {
				emit.accept(scope, out);
				return;
			}
			out.open("if (" + condition + ")");
			emit.accept(scope, out);
			out.close();
			return;
		}
		String index = this.context.local(TemplateUtil.INDEX);
		String as = part.string("as").isBlank() ? "item" : part.string("as").strip();
		String item = this.context.local(JavaSourceUtil.member(as));
		CodeScope indexed = scope.with(TemplateUtil.INDEX, index, DataType.INT);
		CodeScope each = indexed.with(as, item, list.type().element());
		CodeWriter inner = new CodeWriter();
		String condition = this.expr.condition(part.string("show_if"), each);
		if (condition != null) {
			inner.open("if (" + condition + ")");
		}
		emit.accept(each, inner);
		if (condition != null) {
			inner.close();
		}
		if (indexed.used()) {
			out.line("int " + index + " = 0;");
		}
		out.open("for (" + list.type().element().boxed() + " " + item + " : " + list.expr() + ")");
		if (indexed.used()) {
			out.line(index + "++;");
		}
		out.append(inner);
		out.close();
	}

	private void body(Part part, CodeScope scope, CodeWriter out) {
		String body = this.context.use(DIALOG + "body.DialogBody");
		if (part.kind() == PartKind.MESSAGE) {
			String name = this.layout.write(part, "contents", scope, out);
			if (name != null) {
				out.line("body.add(" + body + ".plainMessage(" + name + ".build(), " + name + ".width()));");
				return;
			}
			String width = this.differs(part, "width") ? ", " + part.integer("width") : "";
			out.line("body.add(" + body + ".plainMessage(" + this.text.component(part.text("contents"), scope) + width + "));");
			return;
		}
		StringBuilder item = new StringBuilder(body + ".item(" + this.item(part, scope) + ")");
		if (!part.text("description").isEmpty()) {
			String width = this.differs(part, "description_width") ? ", " + part.integer("description_width") : "";
			item.append(".description(").append(body).append(".plainMessage(").append(this.text.component(part.text("description"), scope)).append(width).append("))");
		}
		if (!part.bool("show_decorations")) {
			item.append(".showDecorations(false)");
		}
		if (!part.bool("show_tooltip")) {
			item.append(".showTooltip(false)");
		}
		if (this.differs(part, "width")) {
			item.append(".width(").append(part.integer("width")).append(')');
		}
		if (this.differs(part, "height")) {
			item.append(".height(").append(part.integer("height")).append(')');
		}
		out.line("body.add(" + item.append(".build()") + ");");
	}

	private String item(Part part, CodeScope scope) {
		String id = part.string("item").strip();
		String components = part.string("components").strip();
		String stack = id;
		if (!components.isEmpty()) {
			try {
				CompoundTag tag = SnbtUtil.parseCompound(components, SnbtDialect.MODERN);
				List<String> entries = new ArrayList<>();
				SnbtWriter writer = SnbtWriter.compact(SnbtDialect.MODERN);
				for (String key : tag.keys()) {
					entries.add(key + "=" + writer.write(tag.get(key)));
				}
				stack = id + "[" + String.join(",", entries) + "]";
			} catch (SnbtException | RuntimeException e) {
				this.context.warn("The components of " + id + " don't parse as SNBT, so the item is written without them");
			}
		}
		String out = this.context.use("org.bukkit.Bukkit") + ".getItemFactory().createItemStack(" + this.expr.string(stack, scope) + ")";
		return part.integer("count") == 1 ? out : out + ".asQuantity(" + part.integer("count") + ")";
	}

	private void input(Part part, CodeScope scope, CodeWriter out) {
		String input = this.context.use(DIALOG + "input.DialogInput");
		String key = this.expr.string(part.string("key"), scope);
		String label = this.text.component(part.text("label"), scope);
		StringBuilder builder = new StringBuilder(input);
		switch (part.kind()) {
			case TEXT_INPUT:
				builder.append(".text(").append(key).append(", ").append(label).append(')');
				this.width(part, builder);
				if (!part.bool("label_visible")) {
					builder.append(".labelVisible(false)");
				}
				if (!part.string("initial").isEmpty()) {
					builder.append(".initial(").append(this.expr.string(part.string("initial"), scope)).append(')');
				}
				if (this.differs(part, "max_length")) {
					builder.append(".maxLength(").append(part.integer("max_length")).append(')');
				}
				if (part.bool("multiline")) {
					String lines = part.integer("max_lines") > 0 ? String.valueOf(part.integer("max_lines")) : "null";
					String height = part.integer("height") > 0 ? String.valueOf(part.integer("height")) : "null";
					builder.append(".multiline(").append(this.context.use(DIALOG + "input.TextDialogInput")).append(".MultilineOptions.create(").append(lines).append(", ").append(height).append("))");
				}
				break;
			case BOOLEAN_INPUT:
				builder.append(".bool(").append(key).append(", ").append(label).append(')');
				if (part.bool("initial")) {
					builder.append(".initial(true)");
				}
				if (this.differs(part, "on_true")) {
					builder.append(".onTrue(").append(this.expr.string(part.string("on_true"), scope)).append(')');
				}
				if (this.differs(part, "on_false")) {
					builder.append(".onFalse(").append(this.expr.string(part.string("on_false"), scope)).append(')');
				}
				break;
			case OPTION_INPUT:
				String entry = this.context.use(DIALOG + "input.SingleOptionDialogInput") + ".OptionEntry.create(";
				String initial = part.string("initial");
				List<String> options = new ArrayList<>();
				for (String line : PartFieldUtil.lines(part.string("options"))) {
					String id = PartFieldUtil.optionId(line);
					String display = PartFieldUtil.optionDisplay(line);
					String selected = this.expr.dynamic(id) || this.expr.dynamic(initial) ? this.expr.string(id, scope) + ".equals(" + this.expr.string(initial, scope) + ")" : String.valueOf(id.equals(initial));
					String shown = display == null ? "null" : this.text.component(PartFieldUtil.optionText(display), scope);
					options.add(entry + this.expr.string(id, scope) + ", " + shown + ", " + selected + ")");
				}
				builder.append(".singleOption(").append(key).append(", ").append(label).append(", ").append(this.context.use("java.util.List")).append(".of(").append(String.join(", ", options)).append("))");
				this.width(part, builder);
				if (!part.bool("label_visible")) {
					builder.append(".labelVisible(false)");
				}
				break;
			case RANGE_INPUT:
				builder.append(".numberRange(").append(key).append(", ").append(label).append(", ").append(this.decimal(part.decimal("start"))).append(", ").append(this.decimal(part.decimal("end"))).append(')');
				this.width(part, builder);
				if (this.differs(part, "label_format")) {
					builder.append(".labelFormat(").append(this.expr.string(part.string("label_format"), scope)).append(')');
				}
				String start = part.string("initial").strip();
				CodeValue value = this.expr.value(start, scope);
				if (value != null && value.type() != null && value.type().numeric()) {
					builder.append(".initial((float) ").append(value.expr()).append(')');
				} else if (this.expr.dynamic(start)) {
					builder.append(".initial(Float.parseFloat(").append(this.expr.string(start, scope)).append("))");
				} else if (!start.isEmpty()) {
					try {
						builder.append(".initial(").append(this.decimal(Double.parseDouble(start))).append(')');
					} catch (NumberFormatException e) {
						this.context.warn("The initial value of slider " + part.string("key") + " isn't a number, so it's left out");
					}
				}
				if (part.decimal("step") > 0) {
					builder.append(".step(").append(this.decimal(part.decimal("step"))).append(')');
				}
				break;
			default:
				return;
		}
		out.line("inputs.add(" + builder.append(".build()") + ");");
	}

	private void width(Part part, StringBuilder builder) {
		if (this.differs(part, "width")) {
			builder.append(".width(").append(part.integer("width")).append(')');
		}
	}

	private String decimal(double value) {
		return (float) value + "f";
	}

	private boolean differs(Part part, String key) {
		FieldSpec spec = part.kind().field(key);
		Object value = part.get(key);
		return value != null && (spec == null || !Objects.equals(value, spec.fallback()));
	}

	private void base(Part root, CodeScope scope, boolean body, boolean inputs, CodeWriter out) {
		StringBuilder base = new StringBuilder(this.context.use(DIALOG + "DialogBase") + ".builder(" + this.text.component(root.text("title"), scope) + ")");
		if (!root.text("external_title").isEmpty()) {
			base.append(".externalTitle(").append(this.text.component(root.text("external_title"), scope)).append(')');
		}
		if (!root.bool("can_close_with_escape")) {
			base.append(".canCloseWithEscape(false)");
		}
		if (!root.bool("pause")) {
			base.append(".pause(false)");
		}
		if (this.differs(root, "after_action")) {
			base.append(".afterAction(DialogBase.DialogAfterAction.").append(root.string("after_action").toUpperCase(Locale.ROOT)).append(')');
		}
		if (body) {
			base.append(".body(body)");
		}
		if (inputs) {
			base.append(".inputs(inputs)");
		}
		out.line(this.context.use(DIALOG + "DialogBase") + " base = " + base.append(".build()") + ";");
	}

	private String type(Part root, int count, boolean fixed, String exit) {
		String type = this.context.use(DIALOG + "type.DialogType");
		int columns = root.integer("columns");
		int width = root.integer("button_width");
		switch (root.string("type")) {
			case "confirmation":
				String yes = this.fallback(Text.translatable("gui.yes"), "say Hello");
				String no = this.fallback(Text.translatable("gui.no"), null);
				if (fixed) {
					return type + ".confirmation(" + (count > 0 ? "buttons.get(0)" : yes) + ", " + (count > 1 ? "buttons.get(1)" : no) + ")";
				}
				return type + ".confirmation(buttons.size() > 0 ? buttons.get(0) : " + yes + ", buttons.size() > 1 ? buttons.get(1) : " + no + ")";
			case "multi_action":
				StringBuilder multi = new StringBuilder(type + ".multiAction(buttons)");
				if (exit != null) {
					multi.append(".exitAction(").append(exit).append(')');
				}
				if (columns != 2) {
					multi.append(".columns(").append(columns).append(')');
				}
				return multi.append(".build()").toString();
			case "server_links":
				return type + ".serverLinks(" + (exit == null ? "null" : exit) + ", " + columns + ", " + width + ")";
			case "dialog_list":
				StringBuilder list = new StringBuilder(type + ".dialogList(" + this.dialogs(root.string("dialogs")) + ")");
				if (exit != null) {
					list.append(".exitAction(").append(exit).append(')');
				}
				if (columns != 2) {
					list.append(".columns(").append(columns).append(')');
				}
				if (width != 150) {
					list.append(".buttonWidth(").append(width).append(')');
				}
				return list.append(".build()").toString();
			default:
				if (count == 0) {
					return type + ".notice()";
				}
				return fixed ? type + ".notice(buttons.get(0))" : "buttons.isEmpty() ? " + type + ".notice() : " + type + ".notice(buttons.get(0))";
		}
	}

	private String dialogs(String value) {
		String registry = this.context.use("io.papermc.paper.registry.RegistryKey") + ".DIALOG";
		List<String> ids = new ArrayList<>();
		for (String id : value.split("[,\\s]+")) {
			if (!id.isEmpty()) {
				ids.add(id);
			}
		}
		if (ids.size() == 1 && ids.get(0).startsWith("#")) {
			return this.context.use("io.papermc.paper.registry.RegistryAccess") + ".registryAccess().getRegistry(" + registry + ").getTag(" + this.context.use("io.papermc.paper.registry.tag.TagKey") + ".create(" + registry + ", " + this.text.key(JavaSourceUtil.quote(ids.get(0).substring(1))) + "))";
		}
		List<String> keys = new ArrayList<>();
		for (String id : ids) {
			if (id.startsWith("#")) {
				this.context.warn("A dialog list can hold one tag or a list of ids, so " + id + " is left out");
				continue;
			}
			keys.add(this.context.use("io.papermc.paper.registry.TypedKey") + ".create(" + registry + ", " + this.text.key(JavaSourceUtil.quote(id)) + ")");
		}
		return this.context.use("io.papermc.paper.registry.set.RegistrySet") + ".keySet(" + registry + (keys.isEmpty() ? "" : ", " + String.join(", ", keys)) + ")";
	}

	private String fallback(String label, String command) {
		return this.fallback(Text.literal(label), command);
	}

	private String fallback(Text label, String command) {
		StringBuilder out = new StringBuilder(this.context.use(DIALOG + "ActionButton") + ".builder(" + this.text.component(label, null) + ")");
		if (command != null) {
			out.append(".action(").append(this.staticAction(this.context.use(CLICK) + ".runCommand(" + JavaSourceUtil.quote(command) + ")")).append(')');
		}
		return out.append(".build()").toString();
	}

	private String staticAction(String click) {
		return this.context.use(DIALOG + "action.DialogAction") + ".staticAction(" + click + ")";
	}

	private String button(Part part, CodeScope scope, CodeWriter out) {
		String label = this.label(part, "label", scope, out);
		StringBuilder button = new StringBuilder(this.context.use(DIALOG + "ActionButton") + ".builder(" + label + ")");
		if (!part.text("tooltip").isEmpty()) {
			button.append(".tooltip(").append(this.text.component(part.text("tooltip"), scope)).append(')');
		}
		if (part.integer("width") != 150) {
			button.append(".width(").append(part.integer("width")).append(')');
		}
		String action = this.action(part, scope);
		if (action != null) {
			button.append(".action(").append(action).append(')');
		}
		return button.append(".build()").toString();
	}

	private String label(Part part, String key, CodeScope scope, CodeWriter out) {
		String name = this.layout.write(part, key, scope, out);
		return name == null ? this.text.component(part.text(key), scope) : name + ".build()";
	}

	private String action(Part part, CodeScope scope) {
		String click = this.context.use(CLICK);
		String value = part.string("value");
		String type = part.string("action");
		String payload = part.string("payload").isBlank() ? null : part.string("payload");
		switch (type) {
			case "run_command":
				return this.staticAction(click + ".runCommand(" + this.expr.string(value, scope) + ")");
			case "suggest_command":
				return this.staticAction(click + ".suggestCommand(" + this.expr.string(value, scope) + ")");
			case "open_url":
				return this.staticAction(click + ".openUrl(" + this.expr.string(value, scope) + ")");
			case "copy_to_clipboard":
				return this.staticAction(click + ".copyToClipboard(" + this.expr.string(value, scope) + ")");
			case "change_page":
				return this.staticAction(click + ".changePage(" + ExportUtil.parseInt(value.strip(), 1) + ")");
			case "show_dialog":
				String dialog = this.text.dialog(value, scope);
				return dialog == null ? null : this.staticAction(click + ".showDialog(" + dialog + ")");
			case "custom":
				return this.staticAction(click + ".custom(" + this.text.key(this.expr.string(value, scope)) + ", " + this.text.payload(payload, "{}", scope) + ")");
			case "dynamic/run_command":
				return this.context.use(DIALOG + "action.DialogAction") + ".commandTemplate(" + this.expr.string(value, scope) + ")";
			case "dynamic/custom":
				return this.context.use(DIALOG + "action.DialogAction") + ".customClick(" + this.text.key(this.expr.string(value, scope)) + ", " + this.text.payload(payload, null, scope) + ")";
			default:
				return null;
		}
	}
}
