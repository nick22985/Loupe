package com.nick22985.designer.util;

import com.nick22985.designer.model.Design;
import com.nick22985.designer.model.Part;
import com.nick22985.designer.model.PartGroup;
import com.nick22985.designer.model.PartKind;
import com.nick22985.lib.util.JsonUtil;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
class DialogJsonUtilTest {
	@Test
	@SuppressWarnings("unchecked")
	void readsASingleBodyElementWrittenAsAnObject() throws Exception {
		String json = "{\"type\":\"minecraft:multi_action\",\"title\":\"Jobs\",\"body\":{\"type\":\"minecraft:plain_message\",\"contents\":\"Top players\",\"width\":250},"
			+ "\"actions\":[{\"label\":\"This month\"},{\"label\":\"All time\"}]}";
		Design design = DialogJsonUtil.decode((Map<String, Object>) JsonUtil.parse(json, true), Design.of());
		List<Part> body = design.parts(PartGroup.BODY);
		assertEquals(1, body.size());
		assertEquals(PartKind.MESSAGE, body.get(0).kind());
		assertEquals("Top players", body.get(0).text("contents").plain());
		assertEquals(250, body.get(0).integer("width"));
		assertEquals(2, design.parts(PartGroup.BUTTON).size());
	}

	@Test
	@SuppressWarnings("unchecked")
	void readsNestedExtrasWithBareStringsAndConfirmationButtons() throws Exception {
		String json = "{\"type\":\"minecraft:confirmation\",\"title\":{\"text\":\"\",\"extra\":[{\"text\":\"News\",\"bold\":true},{\"text\":\" board\",\"color\":\"gray\"}]},"
			+ "\"body\":[{\"type\":\"minecraft:plain_message\",\"width\":324,\"contents\":{\"text\":\"\",\"extra\":[{\"text\":\"\\n\",\"color\":\"white\"},"
			+ "{\"text\":\"Page 1\",\"color\":\"gray\",\"extra\":[{\"text\":\"\",\"click_event\":{\"action\":\"custom\",\"id\":\"demo:page/2\",\"payload\":{}},"
			+ "\"hover_event\":{\"action\":\"show_text\",\"value\":{\"text\":\"Next\",\"color\":\"gray\"}},\"extra\":[{\"text\":\">\",\"color\":\"#24AFFF\"}]},\"\\n\"]},"
			+ "{\"text\":\"Fixed a thing\\n\",\"color\":\"#DBF9FF\"}]}}],"
			+ "\"yes\":{\"label\":\"Next page\",\"width\":148,\"action\":{\"type\":\"dynamic/custom\",\"id\":\"demo:callback\",\"additions\":{\"id\":[1,2,3,4]}}},"
			+ "\"no\":{\"label\":\"Close\",\"width\":148}}";
		Design design = DialogJsonUtil.decode((Map<String, Object>) JsonUtil.parse(json, true), Design.of());
		assertEquals("confirmation", design.dialog().string("type"));
		assertEquals("News board", design.dialog().text("title").plain());
		Part message = design.parts(PartGroup.BODY).get(0);
		assertEquals(324, message.integer("width"));
		assertEquals("\nPage 1>\nFixed a thing\n", message.text("contents").plain());
		List<Part> buttons = design.parts(PartGroup.BUTTON);
		assertEquals(2, buttons.size());
		assertEquals("dynamic/custom", buttons.get(0).string("action"));
		assertEquals("demo:callback", buttons.get(0).string("value"));
		assertEquals("{\"id\":[1,2,3,4]}", buttons.get(0).string("payload"));
	}

	@Test
	void dropsPrivateUseGlyphsFromSummaries() {
		assertEquals("This month", PartFieldUtil.readable("\uE000\uF801This\nmonth \uDB80\uDC00"));
	}
}
