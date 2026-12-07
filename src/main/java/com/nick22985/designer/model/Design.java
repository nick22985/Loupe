package com.nick22985.designer.model;

import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class Design {
	private String name = "my_dialog";
	private Edition edition = Edition.JAVA;
	private Part dialog = new Part(PartKind.DIALOG);
	private Part exit = new Part(PartKind.EXIT);
	private final List<Part> dialogParts = new ArrayList<>();
	private Part form = new Part(PartKind.FORM);
	private final List<Part> formParts = new ArrayList<>();
	private Part data = new Part(PartKind.DATA);

	public static Design of() {
		Design design = new Design();
		design.dialogParts.add(new Part(PartKind.MESSAGE));
		design.dialogParts.add(new Part(PartKind.BUTTON));
		design.formParts.add(new Part(PartKind.FORM_BUTTON).set("text", "First"));
		design.formParts.add(new Part(PartKind.FORM_BUTTON).set("text", "Second"));
		return design;
	}

	public String name() {
		return this.name;
	}

	public void name(String name) {
		this.name = name;
	}

	public Edition edition() {
		return this.edition;
	}

	public void edition(Edition edition) {
		this.edition = edition;
	}

	public Part dialog() {
		return this.dialog;
	}

	public void dialog(Part dialog) {
		this.dialog = dialog;
	}

	public Part exit() {
		return this.exit;
	}

	public void exit(Part exit) {
		this.exit = exit;
	}

	public List<Part> dialogParts() {
		return this.dialogParts;
	}

	public Part form() {
		return this.form;
	}

	public void form(Part form) {
		this.form = form;
	}

	public List<Part> formParts() {
		return this.formParts;
	}

	public Part data() {
		return this.data;
	}

	public void data(Part data) {
		this.data = data;
	}

	public boolean templated() {
		return this.data.bool("enabled");
	}

	public Part root() {
		return this.edition == Edition.JAVA ? this.dialog : this.form;
	}

	public List<Part> parts() {
		return this.edition == Edition.JAVA ? this.dialogParts : this.formParts;
	}

	public List<Part> parts(PartGroup group) {
		List<Part> parts = new ArrayList<>();
		for (Part part : this.parts()) {
			if (part.kind().group() == group) {
				parts.add(part);
			}
		}
		return parts;
	}

	public boolean usesExit() {
		return this.edition == Edition.JAVA && this.dialog.bool("has_exit") && (this.dialog.is("type", "multi_action") || this.dialog.is("type", "server_links") || this.dialog.is("type", "dialog_list"));
	}

	public int add(Part part) {
		List<Part> parts = this.parts();
		int index = parts.size();
		for (int i = 0; i < parts.size(); i++) {
			if (parts.get(i).kind().group().ordinal() > part.kind().group().ordinal()) {
				index = i;
				break;
			}
		}
		parts.add(index, part);
		return index;
	}

	public int move(int index, int direction) {
		List<Part> parts = this.parts();
		int target = index + direction;
		if (index < 0 || index >= parts.size() || target < 0 || target >= parts.size() || parts.get(target).kind().group() != parts.get(index).kind().group()) {
			return index;
		}
		parts.add(target, parts.remove(index));
		return target;
	}

	public Design copy() {
		Design copy = new Design();
		copy.name = this.name;
		copy.edition = this.edition;
		copy.dialog = this.dialog.copy();
		copy.exit = this.exit.copy();
		copy.form = this.form.copy();
		copy.data = this.data.copy();
		for (Part part : this.dialogParts) {
			copy.dialogParts.add(part.copy());
		}
		for (Part part : this.formParts) {
			copy.formParts.add(part.copy());
		}
		return copy;
	}
}
