package com.nick22985.forensics.api.source;

import com.nick22985.forensics.api.util.SourceUtil;
import com.nick22985.lib.hook.ChatKind;
import com.nick22985.lib.text.Text;
import java.time.Instant;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record ChatLine(Text text, String plain, Instant received, ChatKind kind) {
	public static ChatLine of(Text text, ChatKind kind, Instant received) {
		return new ChatLine(text, SourceUtil.plain(text.plain()), received, kind);
	}

	public static ChatLine of(String line, Instant received) {
		return new ChatLine(Text.literal(line), SourceUtil.plain(line), received, ChatKind.SYSTEM);
	}
}
