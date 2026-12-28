package ru.white.manager.event_impl;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public record ChatMessageEntry(long timestampMs, String text) implements Comparable<ChatMessageEntry>
{
    @Override
    public int compareTo(ChatMessageEntry liliilililiilliilil2) {
        return Long.compare(this.timestampMs, liliilililiilliilil2.timestampMs);
    }
}

