package me.semx11.autotip.event.impl;

import me.semx11.autotip.Autotip;
import me.semx11.autotip.chat.MessageOption;
import me.semx11.autotip.config.Config;
import me.semx11.autotip.config.GlobalSettings;
import me.semx11.autotip.message.Message;
import me.semx11.autotip.message.MessageMatcher;
import me.semx11.autotip.message.StatsMessage;
import me.semx11.autotip.message.StatsMessageMatcher;
import me.semx11.autotip.stats.StatsDaily;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

public class EventChatReceived {

    private final Autotip autotip;

    public EventChatReceived(Autotip autotip) {
        this.autotip = autotip;
    }

    public boolean onChat(Component chatMessage) {
        Config config = autotip.getConfig();

        if (!autotip.getSessionManager().isOnHypixel()) {
            return true;
        }

        String msg = chatMessage.getString();

        if (!config.isEnabled()) {
            return true;
        }

        GlobalSettings settings = autotip.getGlobalSettings();
        MessageOption option = config.getMessageOption();

        for (Message message : settings.getMessages()) {
            MessageMatcher matcher = message.getMatcherFor(msg);
            if (matcher.matches()) {
                return !message.shouldHide(option);
            }
        }

        String hover = getHoverText(chatMessage);

        for (StatsMessage statsMessage : settings.getStatsMessages()) {
            StatsMessageMatcher matcher = statsMessage.getMatcherFor(msg);
            if (!matcher.matches()) {
                continue;
            }
            StatsDaily stats = this.getStats();
            matcher.applyStats(stats);
            statsMessage.applyHoverStats(hover, stats);
            return !statsMessage.shouldHide(option);
        }

        return true;
    }

    private String getHoverText(Component chatMessage) {
        Style style = chatMessage.getStyle();
        if (style != null) {
            var hoverEvent = style.getHoverEvent();
            if (hoverEvent != null) {
                return hoverEvent.toString();
            }
        }
        return "";
    }

    private StatsDaily getStats() {
        return this.autotip.getStatsManager().getToday();
    }

}
