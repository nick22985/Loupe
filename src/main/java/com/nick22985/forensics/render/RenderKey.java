package com.nick22985.forensics.render;

import com.nick22985.forensics.api.Session;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record RenderKey(Session session, long sessionRevision, long settings, long selection, long colours, long timeline, long redraws) {
}
