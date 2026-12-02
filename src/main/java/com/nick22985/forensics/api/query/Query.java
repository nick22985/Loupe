package com.nick22985.forensics.api.query;

import com.nick22985.forensics.api.source.ParseResult;
import java.util.function.Consumer;
import java.util.function.IntFunction;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record Query(String command, IntFunction<String> pages, Consumer<ParseResult> results, Consumer<QueryStatus> done, boolean waits) {
	public static Query of(String command) {
		return new Query(command, null, result -> {
		}, status -> {
		}, true);
	}

	public static Query fire(String command) {
		return new Query(command, null, result -> {
		}, status -> {
		}, false);
	}

	public Query paged(IntFunction<String> pages) {
		return new Query(this.command, pages, this.results, this.done, this.waits);
	}

	public Query onResult(Consumer<ParseResult> results) {
		return new Query(this.command, this.pages, results, this.done, this.waits);
	}

	public Query onDone(Consumer<QueryStatus> done) {
		return new Query(this.command, this.pages, this.results, done, this.waits);
	}
}
