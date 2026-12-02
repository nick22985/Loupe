package com.nick22985.forensics.api;

import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record SessionData(Map<String, String> header, List<Edit> edits, List<Annotation> annotations, List<String> warnings) {
	public static final String SERVER = "server";
	public static final String ZONE = "zone";

	public String server() {
		return this.header.get(SERVER);
	}
}
