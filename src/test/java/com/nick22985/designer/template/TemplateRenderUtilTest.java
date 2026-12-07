package com.nick22985.designer.template;

import com.nick22985.designer.model.Design;
import com.nick22985.designer.model.Part;
import com.nick22985.designer.model.PartGroup;
import com.nick22985.designer.model.PartKind;
import com.nick22985.designer.util.ExportUtil;
import com.nick22985.designer.util.PartJsonUtil;
import com.nick22985.lib.text.Text;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
class TemplateRenderUtilTest {
	private static final String DATA = "{\"player\":\"Alex\",\"shop\":[{\"name\":\"Apple\",\"stock\":4},{\"name\":\"Bread\",\"stock\":0},{\"name\":\"Cake\",\"stock\":2}]}";

	private static Design design() {
		Design design = new Design();
		design.dialog().set("type", "multi_action").set("title", Text.literal("{player}'s shop"));
		design.add(new Part(PartKind.MESSAGE).set("contents", Text.literal("Welcome back, {player}")));
		design.add(new Part(PartKind.MESSAGE).set("contents", Text.literal("Sold out")).set("show_if", "shop.size == 0"));
		design.add(new Part(PartKind.BUTTON).set("label", Text.literal("{index}. {entry.name}")).set("value", "buy {entry.name}")
			.set("repeat", "shop").set("as", "entry").set("show_if", "entry.stock > 0"));
		design.data().set("enabled", true).set("json", DATA);
		return design;
	}

	@Test
	void repeatsAndHidesParts() {
		Design design = design();
		Rendered rendered = TemplateRenderUtil.render(design, null);
		Design out = rendered.design();
		assertEquals("Alex's shop", out.dialog().text("title").plain());
		List<Part> body = out.parts(PartGroup.BODY);
		assertEquals(1, body.size());
		assertEquals("Welcome back, Alex", body.get(0).text("contents").plain());
		List<Part> buttons = out.parts(PartGroup.BUTTON);
		assertEquals(2, buttons.size());
		assertEquals("1. Apple", buttons.get(0).text("label").plain());
		assertEquals("3. Cake", buttons.get(1).text("label").plain());
		assertEquals("buy Cake", buttons.get(1).string("value"));
		assertFalse(buttons.get(0).has("repeat"));
		Part template = design.parts(PartGroup.BUTTON).get(0);
		assertSame(template, rendered.origin(buttons.get(0)));
		assertSame(template, rendered.origin(buttons.get(1)));
		assertEquals(2, TemplateRenderUtil.sources(rendered, template).size());
		assertEquals("{index}. {entry.name}", template.text("label").plain());
		assertTrue(ExportUtil.dialogJson(out).contains("3. Cake"));
		assertFalse(ExportUtil.dialogJson(out).contains("repeat"));
	}

	@Test
	void leavesDesignsWithoutTemplatesAlone() {
		Design design = design();
		design.data().set("enabled", false);
		Rendered rendered = TemplateRenderUtil.render(design, null);
		assertSame(design, rendered.design());
		design.data().set("enabled", true).set("json", "{broken");
		Design out = TemplateRenderUtil.render(design, null).design();
		assertEquals("Welcome back, {player}", out.parts(PartGroup.BODY).get(0).text("contents").plain());
		assertTrue(out.parts(PartGroup.BUTTON).isEmpty());
	}

	@Test
	void savesTheDataWithTheDesign() throws Exception {
		Design design = design();
		Design back = PartJsonUtil.decode(PartJsonUtil.encode(design));
		assertTrue(back.templated());
		assertEquals(DATA, back.data().string("json"));
		Part button = back.parts(PartGroup.BUTTON).get(0);
		assertEquals("shop", button.string("repeat"));
		assertEquals("entry", button.string("as"));
		assertEquals("entry.stock > 0", button.string("show_if"));
		assertTrue(design.copy().templated());
		assertFalse(PartJsonUtil.encode(new Design()).containsKey("data"));
	}
}
