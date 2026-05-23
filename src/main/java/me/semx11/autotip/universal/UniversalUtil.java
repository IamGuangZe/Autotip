package me.semx11.autotip.universal;

import me.semx11.autotip.Autotip;
import me.semx11.autotip.util.StringUtil;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.*;

import java.net.URI;

public class UniversalUtil {

    private static Autotip autotip;

    public static void setAutotip(Autotip autotip) {
        UniversalUtil.autotip = autotip;
    }

    public static void addChatMessage(String text) {
        addChatMessage(newComponent(text));
    }

    public static void addChatMessage(String text, String url, String hoverText) {
        addChatMessage(newComponent(text, url, hoverText));
    }

    private static void addChatMessage(Component component) {
        LocalPlayer player = autotip.getMinecraft().player;
        if (player != null) {
            player.displayClientMessage(component, false);
        }
    }

    private static Component newComponent(String text) {
        return Component.literal(StringUtil.format(text));
    }

    private static Component newComponent(String text, String url, String hoverText) {
        MutableComponent component = Component.literal(StringUtil.format(text));
        Style style = Style.EMPTY;

        if (url != null && !url.isEmpty()) {
            style = style.withClickEvent(new ClickEvent.OpenUrl(URI.create(url)));
        }

        if (hoverText != null && !hoverText.isEmpty()) {
            style = style.withHoverEvent(new HoverEvent.ShowText(
                    Component.literal(hoverText)));
        }

        if (!style.isEmpty()) {
            component.setStyle(style);
        }

        return component;
    }

}
