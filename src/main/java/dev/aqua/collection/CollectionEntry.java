package dev.aqua.collection;

/**
 * One player's progress on a single fish: how many times they've caught it,
 * and whether it has been discovered (i.e. caught at least once).
 */
public record CollectionEntry(int catches, boolean discovered) {
}
