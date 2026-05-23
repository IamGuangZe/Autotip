package me.semx11.autotip.event.impl;

import me.semx11.autotip.Autotip;
import me.semx11.autotip.core.SessionManager;
import me.semx11.autotip.core.TaskManager;
import me.semx11.autotip.core.TaskManager.TaskType;
import me.semx11.autotip.mixin.PlayerTabOverlayAccessor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.network.chat.Component;

import java.net.InetSocketAddress;

public class EventClientConnection {

    private final Autotip autotip;
    private final String hypixelHeader;

    private String serverIp;
    private long lastLogin;

    public EventClientConnection(Autotip autotip) {
        this.autotip = autotip;
        this.hypixelHeader = autotip.getGlobalSettings().getHypixelHeader();
    }

    public String getServerIp() {
        return serverIp;
    }

    public long getLastLogin() {
        return lastLogin;
    }

    public Component getHeader() {
        PlayerTabOverlay tabList = autotip.getMinecraft().gui.getTabList();
        if (tabList == null) {
            return null;
        }
        return ((PlayerTabOverlayAccessor) tabList).getHeader();
    }

    public void onJoin(InetSocketAddress remoteAddress) {
        TaskManager taskManager = autotip.getTaskManager();
        SessionManager manager = autotip.getSessionManager();

        autotip.getMessageUtil().clearQueues();

        this.serverIp = remoteAddress.getHostString().toLowerCase();
        this.lastLogin = System.currentTimeMillis();

        taskManager.getExecutor().execute(() -> {
            Component header;
            int attempts = 0;
            while ((header = this.getHeader()) == null) {
                if (attempts > 15) {
                    Autotip.LOGGER.warn("[Autotip] Timed out waiting for tab header");
                    return;
                }
                try {
                    Thread.sleep(500);
                } catch (InterruptedException ignored) {
                }
                attempts++;
            }

            String headerText = header.getString();
            Autotip.LOGGER.info("[Autotip] Header: '{}' | Expected: '{}'",
                    headerText, hypixelHeader);
            if (headerText.equals(hypixelHeader)) {
                Autotip.LOGGER.info("[Autotip] Hypixel detected!");
                manager.setOnHypixel(true);
                if (autotip.getConfig().isEnabled()) {
                    taskManager.executeTask(TaskType.LOGIN, manager::login);
                    taskManager.schedule(manager::checkVersions, 5);
                }
            } else {
                Autotip.LOGGER.info("[Autotip] Not Hypixel, header mismatch");
                manager.setOnHypixel(false);
            }
        });
    }

    public void onLeave() {
        TaskManager taskManager = autotip.getTaskManager();
        SessionManager manager = autotip.getSessionManager();
        manager.setOnHypixel(false);
        taskManager.executeTask(TaskType.LOGOUT, manager::logout);
    }

}
