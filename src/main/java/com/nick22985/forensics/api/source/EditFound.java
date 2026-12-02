package com.nick22985.forensics.api.source;

import com.nick22985.forensics.api.Edit;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record EditFound(Edit edit, String rule) implements ParseResult {
}
