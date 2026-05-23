package me.semx11.autotip.command.impl;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import me.semx11.autotip.Autotip;
import me.semx11.autotip.chat.MessageOption;
import me.semx11.autotip.chat.MessageUtil;
import me.semx11.autotip.command.CommandAbstract;
import me.semx11.autotip.config.Config;
import me.semx11.autotip.config.GlobalSettings;
import me.semx11.autotip.core.SessionManager;
import me.semx11.autotip.core.StatsManager;
import me.semx11.autotip.core.TaskManager;
import me.semx11.autotip.core.TaskManager.TaskType;
import me.semx11.autotip.event.impl.EventClientConnection;
import me.semx11.autotip.stats.StatsDaily;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public class CommandAutotip extends CommandAbstract {

    private static final DateTimeFormatter WAVE_FORMAT = DateTimeFormatter.ofPattern("mm:ss");

    public CommandAutotip(Autotip autotip) {
        super(autotip);
    }

    private boolean checkReady() {
        if (!autotip.isInitialized()) {
            autotip.getMessageUtil().send("&cAutotip is not initialized. Please wait or check the API connection.");
            return false;
        }
        return true;
    }

    @Override
    public LiteralArgumentBuilder<FabricClientCommandSource> build() {
        return literal("autotip")
                .executes(this::showUsage)
                .then(literal("stats")
                        .executes(ctx -> safeStats(ctx, "today"))
                        .then(literal("day").executes(ctx -> safeStats(ctx, "day")))
                        .then(literal("yesterday").executes(ctx -> safeStats(ctx, "yesterday")))
                        .then(literal("week").executes(ctx -> safeStats(ctx, "week")))
                        .then(literal("month").executes(ctx -> safeStats(ctx, "month")))
                        .then(literal("year").executes(ctx -> safeStats(ctx, "year")))
                        .then(literal("lifetime").executes(ctx -> safeStats(ctx, "lifetime"))))
                .then(literal("info").executes(this::safeInfo))
                .then(literal("messages").executes(ctx -> safeToggleMessages(ctx, null)))
                .then(literal("toggle").executes(this::safeToggle))
                .then(literal("wave").executes(this::safeWave))
                .then(literal("changelog").executes(this::safeChangelog))
                .then(literal("debug").executes(this::safeDebug))
                .then(literal("reload").executes(this::reload));
    }

    private int showUsage(CommandContext<FabricClientCommandSource> ctx) {
        autotip.getMessageUtil().sendKey("command.usage");
        return 0;
    }

    private int safeStats(CommandContext<FabricClientCommandSource> ctx, String range) {
        if (!checkReady()) return 0;
        return stats(range);
    }

    private int stats(String range) {
        StatsManager stats = autotip.getStatsManager();
        LocalDate now = LocalDate.now();
        switch (range) {
            case "day":
            case "today":
                stats.get(now).print();
                break;
            case "yesterday":
                stats.get(now.minusDays(1)).print();
                break;
            case "week":
                stats.getRange(now.with(DayOfWeek.MONDAY), now.with(DayOfWeek.SUNDAY)).print();
                break;
            case "month":
                stats.getRange(now.withDayOfMonth(1), now.withDayOfMonth(now.lengthOfMonth())).print();
                break;
            case "year":
                stats.getRange(now.withDayOfYear(1), now.withDayOfYear(now.lengthOfYear())).print();
                break;
            case "lifetime":
                stats.getAll().print();
                break;
        }
        return 0;
    }

    private int safeInfo(CommandContext<FabricClientCommandSource> ctx) {
        if (!checkReady()) return 0;
        return info();
    }

    private int info() {
        StatsDaily today = autotip.getStatsManager().get();
        Config config = autotip.getConfig();
        MessageUtil messageUtil = autotip.getMessageUtil();
        messageUtil.getKeyHelper("command.info")
                .separator()
                .sendKey("version", autotip.getVersion())
                .withKey("credits", context -> context.getBuilder()
                        .setHover(context.getKey("creditsHover"))
                        .send())
                .sendKey("status." + (config.isEnabled() ? "enabled" : "disabled"))
                .sendKey("messages", config.getMessageOption())
                .sendKey("tipsSent", today.getTipsSent())
                .sendKey("tipsReceived", today.getTipsReceived())
                .sendKey("statsCommand")
                .separator();
        return 0;
    }

    private int safeToggleMessages(CommandContext<FabricClientCommandSource> ctx, String option) {
        if (!checkReady()) return 0;
        return toggleMessages(option);
    }

    private int toggleMessages(String option) {
        Config config = autotip.getConfig();
        MessageUtil messageUtil = autotip.getMessageUtil();
        try {
            if (option != null) {
                MessageOption msgOption = MessageOption.valueOfIgnoreCase(option);
                config.setMessageOption(msgOption).save();
            } else {
                config.nextMessageOption().save();
            }
            messageUtil.sendKey("command.messages.next", config.getMessageOption());
        } catch (IllegalArgumentException e) {
            messageUtil.sendKey("command.messages.error", option);
        }
        return 0;
    }

    private int safeToggle(CommandContext<FabricClientCommandSource> ctx) {
        if (!checkReady()) return 0;
        return toggle();
    }

    private int toggle() {
        Config config = autotip.getConfig();
        SessionManager manager = autotip.getSessionManager();
        TaskManager taskManager = autotip.getTaskManager();
        MessageUtil messageUtil = autotip.getMessageUtil();

        if (!manager.isOnHypixel()) {
            config.toggleEnabled().save();
            messageUtil.getKeyHelper("command.toggle")
                    .sendKey(config.isEnabled() ? "enabled" : "disabled");
            return 0;
        }
        if (!config.isEnabled()) {
            if (!manager.isLoggedIn()) {
                taskManager.executeTask(TaskType.LOGIN, manager::login);
                config.setEnabled(true).save();
                messageUtil.sendKey("command.toggle.enabled");
            } else {
                messageUtil.sendKey("command.toggle.error");
            }
        } else {
            if (manager.isLoggedIn()) {
                taskManager.executeTask(TaskType.LOGOUT, manager::logout);
                config.setEnabled(false).save();
                messageUtil.sendKey("command.toggle.disabled");
            } else {
                messageUtil.sendKey("command.toggle.error");
            }
        }
        return 0;
    }

    private int safeWave(CommandContext<FabricClientCommandSource> ctx) {
        if (!checkReady()) return 0;
        return wave();
    }

    private int wave() {
        MessageUtil messageUtil = autotip.getMessageUtil();
        SessionManager manager = autotip.getSessionManager();
        if (!autotip.getConfig().isEnabled()) {
            messageUtil.sendKey("error.disabled");
            return 0;
        }
        if (!manager.isOnHypixel()) {
            messageUtil.sendKey("error.disabledHypixel");
            return 0;
        }
        if (manager.getNextTipWave() == 0) {
            messageUtil.sendKey("command.wave.error");
            return 0;
        }
        long t = System.currentTimeMillis();
        String next = LocalTime.MIN.plusSeconds((manager.getNextTipWave() - t) / 1000 + 1)
                .format(WAVE_FORMAT);
        String last = LocalTime.MIN.plusSeconds((t - manager.getLastTipWave()) / 1000)
                .format(WAVE_FORMAT);
        messageUtil.getKeyHelper("command.wave")
                .separator()
                .sendKey("nextWave", next)
                .sendKey("lastWave", last)
                .separator();
        return 0;
    }

    private int safeChangelog(CommandContext<FabricClientCommandSource> ctx) {
        if (!checkReady()) return 0;
        return changelog();
    }

    private int changelog() {
        GlobalSettings settings = autotip.getGlobalSettings();
        MessageUtil messageUtil = autotip.getMessageUtil();
        messageUtil.getKeyHelper("command.changelog")
                .separator()
                .sendKey("version", autotip.getVersion())
                .withKey("entry", context -> settings.getVersionInfo(autotip.getVersion())
                        .getChangelog()
                        .forEach(context::send))
                .separator();
        return 0;
    }

    private int safeDebug(CommandContext<FabricClientCommandSource> ctx) {
        if (!checkReady()) return 0;
        return debug();
    }

    private int debug() {
        EventClientConnection event = autotip.getEventClientConnection();
        Component header = event.getHeader();
        MessageUtil messageUtil = autotip.getMessageUtil();
        messageUtil.getKeyHelper("command.debug")
                .separator()
                .sendKey("serverIp", event.getServerIp())
                .sendKey("mcVersion", autotip.getMcVersion())
                .sendKey("header." + (header == null ? "none" : "present"),
                        header != null ? header.getString() : null)
                .separator();
        return 0;
    }

    private int reload(CommandContext<FabricClientCommandSource> ctx) {
        MessageUtil messageUtil = autotip.getMessageUtil();
        try {
            autotip.reloadGlobalSettings();
            autotip.reloadLocale();
            messageUtil.sendKey("command.reload.success");
        } catch (IllegalStateException e) {
            messageUtil.sendKey("command.reload.error");
        }
        return 0;
    }

}
