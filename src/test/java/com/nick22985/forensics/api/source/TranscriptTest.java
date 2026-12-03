package com.nick22985.forensics.api.source;

import com.nick22985.forensics.api.BlockId;
import com.nick22985.forensics.api.util.ParseResultUtil;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TranscriptTest {
	static final Instant BASE = Instant.parse("2024-11-03T00:00:00Z");

	@ParameterizedTest
	@ValueSource(strings = {"logblock-coords", "logblock-toolblock", "logblock-shapes", "logblock-sum", "logblock-negative", "coreprotect-inspector", "coreprotect-lookup", "coreprotect-modern", "coreprotect-items", "coreprotect-negative"})
	void parsesTranscript(String name) throws Exception {
		PatternPack pack = PatternPack.fromResource(PatternPack.FOLDER + name.substring(0, name.indexOf('-')) + ".json");
		assertEquals(read(name + ".expected.txt"), run(pack, read(name + ".txt")));
	}

	@ParameterizedTest
	@ValueSource(strings = {"logblock", "coreprotect"})
	void everyRuleHasAMatchingExample(String id) throws Exception {
		PatternPack pack = PatternPack.fromResource(PatternPack.FOLDER + id + ".json");
		assertEquals(List.of(), pack.check(pack.examples()));
		for (PatternRule rule : pack.rules()) {
			assertTrue(!rule.examples().isEmpty(), rule.id() + " has no example");
		}
		assertNotNull(pack.queries().page(2));
	}

	static List<String> run(PatternPack pack, List<String> lines) {
		LogParser parser = new PackParser(pack, context());
		List<String> out = new ArrayList<>();
		for (int i = 0; i < lines.size(); i++) {
			for (ParseResult result : parser.accept(ChatLine.of(lines.get(i), BASE.plusSeconds(i)))) {
				out.add(ParseResultUtil.describe(result));
			}
		}
		return out;
	}

	static ParserContext context() {
		return new ParserContext(() -> ZoneOffset.UTC, name -> BlockId.of("minecraft:" + name.toLowerCase(Locale.ROOT).replace(' ', '_')), () -> "minecraft:overworld");
	}

	static List<String> read(String name) throws IOException {
		try (InputStream in = TranscriptTest.class.getClassLoader().getResourceAsStream("transcripts/" + name)) {
			assertNotNull(in, name);
			List<String> lines = new ArrayList<>();
			for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
				if (!line.isEmpty()) {
					lines.add(line);
				}
			}
			return lines;
		}
	}
}
