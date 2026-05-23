package me.semx11.autotip.event.impl;

import me.semx11.autotip.Autotip;
import net.minecraft.client.Minecraft;

public class EventClientTick {

    private final Autotip autotip;

    public EventClientTick(Autotip autotip) {
        this.autotip = autotip;
    }

    public void onClientTick(Minecraft client) {
        autotip.getMessageUtil().flushQueues();
        if (autotip.isInitialized()) {
            autotip.getStatsManager().saveCycle();
        }
    }

}
