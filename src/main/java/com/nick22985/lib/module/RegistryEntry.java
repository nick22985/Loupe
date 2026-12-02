package com.nick22985.lib.module;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public record RegistryEntry<T>(String id, T value, int order, String owner, long sequence) {
}
