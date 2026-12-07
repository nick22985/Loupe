package com.nick22985.designer.model;

import com.nick22985.designer.util.PartFieldUtil;
import com.nick22985.lib.text.Text;
import java.util.List;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public enum PartKind {
	DIALOG(Edition.JAVA, PartGroup.ROOT, "dialog", List.of(
		FieldSpec.choice("type", "notice", PartFieldUtil.DIALOG_TYPES),
		FieldSpec.of("title", FieldType.TEXT, Text.literal("My dialog")),
		FieldSpec.of("external_title", FieldType.TEXT, Text.EMPTY),
		FieldSpec.of("can_close_with_escape", FieldType.BOOL, true),
		FieldSpec.of("pause", FieldType.BOOL, true),
		FieldSpec.choice("after_action", "close", PartFieldUtil.AFTER_ACTIONS),
		FieldSpec.of("columns", FieldType.INT, 2).when(part -> PartFieldUtil.listType(part.string("type"))),
		FieldSpec.of("button_width", FieldType.INT, 150).when(part -> part.is("type", "server_links") || part.is("type", "dialog_list")),
		FieldSpec.of("dialogs", FieldType.STRING, "#minecraft:pause_screen_additions").when(part -> part.is("type", "dialog_list")),
		FieldSpec.of("has_exit", FieldType.BOOL, true).when(part -> PartFieldUtil.listType(part.string("type"))).structural()
	)),
	MESSAGE(Edition.JAVA, PartGroup.BODY, "minecraft:plain_message", List.of(
		FieldSpec.of("contents", FieldType.TEXT, Text.literal("Hello there!")),
		FieldSpec.of("width", FieldType.INT, 200),
		FieldSpec.of("layout", FieldType.STRING, "").when(part -> false)
	)),
	ITEM(Edition.JAVA, PartGroup.BODY, "minecraft:item", List.of(
		FieldSpec.of("item", FieldType.STRING, "minecraft:diamond"),
		FieldSpec.of("count", FieldType.INT, 1),
		FieldSpec.of("components", FieldType.STRING, ""),
		FieldSpec.of("description", FieldType.TEXT, Text.EMPTY),
		FieldSpec.of("description_width", FieldType.INT, 200),
		FieldSpec.of("show_decorations", FieldType.BOOL, true),
		FieldSpec.of("show_tooltip", FieldType.BOOL, true),
		FieldSpec.of("width", FieldType.INT, 16),
		FieldSpec.of("height", FieldType.INT, 16)
	)),
	TEXT_INPUT(Edition.JAVA, PartGroup.INPUT, "minecraft:text", List.of(
		FieldSpec.of("key", FieldType.STRING, "name"),
		FieldSpec.of("label", FieldType.TEXT, Text.literal("Name")),
		FieldSpec.of("label_visible", FieldType.BOOL, true),
		FieldSpec.of("width", FieldType.INT, 200),
		FieldSpec.of("initial", FieldType.STRING, ""),
		FieldSpec.of("max_length", FieldType.INT, 32),
		FieldSpec.of("multiline", FieldType.BOOL, false).structural(),
		FieldSpec.of("max_lines", FieldType.INT, 0).when(part -> part.bool("multiline")),
		FieldSpec.of("height", FieldType.INT, 0).when(part -> part.bool("multiline"))
	)),
	BOOLEAN_INPUT(Edition.JAVA, PartGroup.INPUT, "minecraft:boolean", List.of(
		FieldSpec.of("key", FieldType.STRING, "enabled"),
		FieldSpec.of("label", FieldType.TEXT, Text.literal("Enabled")),
		FieldSpec.of("initial", FieldType.BOOL, false),
		FieldSpec.of("on_true", FieldType.STRING, "true"),
		FieldSpec.of("on_false", FieldType.STRING, "false")
	)),
	OPTION_INPUT(Edition.JAVA, PartGroup.INPUT, "minecraft:single_option", List.of(
		FieldSpec.of("key", FieldType.STRING, "choice"),
		FieldSpec.of("label", FieldType.TEXT, Text.literal("Choice")),
		FieldSpec.of("label_visible", FieldType.BOOL, true),
		FieldSpec.of("width", FieldType.INT, 200),
		FieldSpec.of("options", FieldType.LINES, "red=Red\ngreen=Green\nblue=Blue"),
		FieldSpec.of("initial", FieldType.STRING, "")
	)),
	RANGE_INPUT(Edition.JAVA, PartGroup.INPUT, "minecraft:number_range", List.of(
		FieldSpec.of("key", FieldType.STRING, "amount"),
		FieldSpec.of("label", FieldType.TEXT, Text.literal("Amount")),
		FieldSpec.of("label_format", FieldType.STRING, "options.generic_value"),
		FieldSpec.of("width", FieldType.INT, 200),
		FieldSpec.of("start", FieldType.DECIMAL, 0.0),
		FieldSpec.of("end", FieldType.DECIMAL, 10.0),
		FieldSpec.of("step", FieldType.DECIMAL, 1.0),
		FieldSpec.of("initial", FieldType.STRING, "")
	)),
	BUTTON(Edition.JAVA, PartGroup.BUTTON, "button", PartFieldUtil.button("Button", "run_command", "say Hello")),
	EXIT(Edition.JAVA, PartGroup.EXIT, "exit", PartFieldUtil.button("Back", "none", "")),
	FORM(Edition.BEDROCK, PartGroup.ROOT, "form", List.of(
		FieldSpec.choice("type", "form", PartFieldUtil.FORM_TYPES),
		FieldSpec.of("title", FieldType.LEGACY, "My form"),
		FieldSpec.of("content", FieldType.LEGACY, "Pick an option").when(part -> !part.is("type", "custom_form")),
		FieldSpec.of("button1", FieldType.LEGACY, "Yes").when(part -> part.is("type", "modal")),
		FieldSpec.of("button2", FieldType.LEGACY, "No").when(part -> part.is("type", "modal"))
	)),
	FORM_BUTTON(Edition.BEDROCK, PartGroup.ELEMENT, "button", List.of(
		FieldSpec.of("text", FieldType.LEGACY, "Button"),
		FieldSpec.choice("image_type", "none", PartFieldUtil.IMAGE_TYPES),
		FieldSpec.of("image", FieldType.STRING, "textures/items/apple").when(part -> !part.is("image_type", "none"))
	)),
	LABEL(Edition.BEDROCK, PartGroup.ELEMENT, "label", List.of(
		FieldSpec.of("text", FieldType.LEGACY, "Some text")
	)),
	INPUT(Edition.BEDROCK, PartGroup.ELEMENT, "input", List.of(
		FieldSpec.of("text", FieldType.LEGACY, "Name"),
		FieldSpec.of("placeholder", FieldType.STRING, "Type here"),
		FieldSpec.of("default", FieldType.STRING, "")
	)),
	TOGGLE(Edition.BEDROCK, PartGroup.ELEMENT, "toggle", List.of(
		FieldSpec.of("text", FieldType.LEGACY, "Enabled"),
		FieldSpec.of("default", FieldType.BOOL, false)
	)),
	DROPDOWN(Edition.BEDROCK, PartGroup.ELEMENT, "dropdown", List.of(
		FieldSpec.of("text", FieldType.LEGACY, "Pick one"),
		FieldSpec.of("options", FieldType.LINES, "Red\nGreen\nBlue"),
		FieldSpec.of("default", FieldType.INT, 0)
	)),
	SLIDER(Edition.BEDROCK, PartGroup.ELEMENT, "slider", List.of(
		FieldSpec.of("text", FieldType.LEGACY, "Amount"),
		FieldSpec.of("min", FieldType.DECIMAL, 0.0),
		FieldSpec.of("max", FieldType.DECIMAL, 10.0),
		FieldSpec.of("step", FieldType.DECIMAL, 1.0),
		FieldSpec.of("default", FieldType.DECIMAL, 0.0)
	)),
	STEP_SLIDER(Edition.BEDROCK, PartGroup.ELEMENT, "step_slider", List.of(
		FieldSpec.of("text", FieldType.LEGACY, "Size"),
		FieldSpec.of("steps", FieldType.LINES, "Small\nMedium\nLarge"),
		FieldSpec.of("default", FieldType.INT, 0)
	)),
	DATA(Edition.JAVA, PartGroup.DATA, "data", List.of(
		FieldSpec.of("enabled", FieldType.BOOL, false).structural(),
		FieldSpec.of("json", FieldType.LINES, "{}")
	));

	private final Edition edition;
	private final PartGroup group;
	private final String id;
	private final List<FieldSpec> fields;

	PartKind(Edition edition, PartGroup group, String id, List<FieldSpec> fields) {
		this.edition = edition;
		this.group = group;
		this.id = id;
		this.fields = PartFieldUtil.templated(group, fields);
	}

	public Edition edition() {
		return this.edition;
	}

	public PartGroup group() {
		return this.group;
	}

	public String id() {
		return this.id;
	}

	public String key() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	public List<FieldSpec> fields() {
		return this.fields;
	}

	public FieldSpec field(String key) {
		for (FieldSpec spec : this.fields) {
			if (spec.key().equals(key)) {
				return spec;
			}
		}
		return null;
	}
}
