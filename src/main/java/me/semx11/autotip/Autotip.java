package me.semx11.autotip;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import me.semx11.autotip.api.RequestHandler;
import me.semx11.autotip.api.reply.impl.LocaleReply;
import me.semx11.autotip.api.reply.impl.SettingsReply;
import me.semx11.autotip.api.request.impl.LocaleRequest;
import me.semx11.autotip.api.request.impl.SettingsRequest;
import me.semx11.autotip.chat.LocaleHolder;
import me.semx11.autotip.chat.MessageUtil;
import me.semx11.autotip.command.CommandAbstract;
import me.semx11.autotip.command.impl.CommandAutotip;
import me.semx11.autotip.config.Config;
import me.semx11.autotip.config.GlobalSettings;
import me.semx11.autotip.core.MigrationManager;
import me.semx11.autotip.core.SessionManager;
import me.semx11.autotip.core.StatsManager;
import me.semx11.autotip.core.TaskManager;
import me.semx11.autotip.event.impl.EventChatReceived;
import me.semx11.autotip.event.impl.EventClientConnection;
import me.semx11.autotip.event.impl.EventClientTick;
import me.semx11.autotip.gson.adapter.impl.LocalDateAdapter;
import me.semx11.autotip.gson.creator.ConfigCreator;
import me.semx11.autotip.gson.creator.StatsDailyCreator;
import me.semx11.autotip.gson.exclusion.AnnotationExclusionStrategy;
import me.semx11.autotip.stats.StatsDaily;
import me.semx11.autotip.universal.UniversalUtil;
import me.semx11.autotip.util.ErrorReport;
import me.semx11.autotip.util.FileUtil;
import me.semx11.autotip.util.MinecraftVersion;
import me.semx11.autotip.util.Version;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Autotip implements ClientModInitializer {

    public static final Logger LOGGER = LogManager.getLogger("Autotip");

    static final String MOD_ID = "autotip";
    static final String NAME = "Autotip";
    static final String VERSION = "3.0";

    private final List<CommandAbstract> commands = new ArrayList<>();

    private boolean initialized = false;

    private Minecraft client;
    private MinecraftVersion mcVersion;
    private Version version;

    private Gson gson;

    private FileUtil fileUtil;
    private MessageUtil messageUtil;

    private Config config;
    private GlobalSettings globalSettings;
    private LocaleHolder localeHolder;

    private TaskManager taskManager;
    private SessionManager sessionManager;
    private MigrationManager migrationManager;
    private StatsManager statsManager;

    private EventClientTick eventClientTick;
    private EventClientConnection eventClientConnection;
    private EventChatReceived eventChatReceived;

    public boolean isInitialized() {
        return initialized;
    }

    public Minecraft getMinecraft() {
        return client;
    }

    public String getPlayerUsername() {
        return client.getUser().getName();
    }

    public String getPlayerUuid() {
        return client.getUser().getProfileId().toString();
    }

    public MinecraftVersion getMcVersion() {
        return mcVersion;
    }

    public Version getVersion() {
        return version;
    }

    public Gson getGson() {
        return gson;
    }

    public FileUtil getFileUtil() {
        return fileUtil;
    }

    public MessageUtil getMessageUtil() {
        return messageUtil;
    }

    public Config getConfig() {
        return config;
    }

    public GlobalSettings getGlobalSettings() {
        return globalSettings;
    }

    public LocaleHolder getLocaleHolder() {
        return localeHolder;
    }

    public TaskManager getTaskManager() {
        return taskManager;
    }

    public SessionManager getSessionManager() {
        return sessionManager;
    }

    public MigrationManager getMigrationManager() {
        return migrationManager;
    }

    public StatsManager getStatsManager() {
        return statsManager;
    }

    public EventClientTick getEventClientTick() {
        return eventClientTick;
    }

    public EventClientConnection getEventClientConnection() {
        return eventClientConnection;
    }

    public EventChatReceived getEventChatReceived() {
        return eventChatReceived;
    }

    @SuppressWarnings("unchecked")
    public <T extends CommandAbstract> T getCommand(Class<T> clazz) {
        return (T) commands.stream()
                .filter(command -> command.getClass().equals(clazz))
                .findFirst()
                .orElse(null);
    }

    @Override
    public void onInitializeClient() {
        ErrorReport.setAutotip(this);
        RequestHandler.setAutotip(this);
        UniversalUtil.setAutotip(this);

        this.client = Minecraft.getInstance();
        this.mcVersion = MinecraftVersion.fromString(Minecraft.getInstance().getVersionType());
        this.version = new Version(VERSION);

        this.messageUtil = new MessageUtil(this);
        this.taskManager = new TaskManager();

        this.eventClientTick = new EventClientTick(this);
        ClientTickEvents.END_CLIENT_TICK.register(eventClientTick::onClientTick);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            CommandAutotip cmdAutotip = new CommandAutotip(this);
            dispatcher.register(cmdAutotip.build());
            this.commands.add(cmdAutotip);
        });

        this.taskManager.getExecutor().execute(this::setup);
    }

    private void setup() {
        try {
            this.fileUtil = new FileUtil(this);
            this.gson = new GsonBuilder()
                    .registerTypeAdapter(LocalDate.class, new LocalDateAdapter())
                    .registerTypeAdapter(Config.class, new ConfigCreator(this))
                    .registerTypeAdapter(StatsDaily.class, new StatsDailyCreator(this))
                    .setExclusionStrategies(new AnnotationExclusionStrategy())
                    .setPrettyPrinting()
                    .create();

            this.config = new Config(this);

            this.reloadGlobalSettings();
            this.reloadLocale();

            this.sessionManager = new SessionManager(this);
            this.statsManager = new StatsManager(this);
            this.migrationManager = new MigrationManager(this);

            this.fileUtil.createDirectories();
            this.config.load();
            this.taskManager.getExecutor().execute(() -> {
                this.migrationManager.migrateLegacyFiles();
            });

            this.eventClientConnection = new EventClientConnection(this);
            ClientPlayConnectionEvents.JOIN.register((handler, sender, client) ->
                    this.eventClientConnection.onJoin(
                            (java.net.InetSocketAddress) handler.getConnection().getRemoteAddress()));
            ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                    this.eventClientConnection.onLeave());

            this.eventChatReceived = new EventChatReceived(this);
            ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) ->
                    this.eventChatReceived.onChat(message));

            Runtime.getRuntime().addShutdownHook(new Thread(sessionManager::logout));
            this.initialized = true;
        } catch (IOException e) {
            messageUtil.send("Autotip is disabled because it couldn't create the required files.");
            ErrorReport.reportException(e);
        } catch (IllegalStateException e) {
            messageUtil.send("Autotip is disabled because it couldn't connect to the API.");
            ErrorReport.reportException(e);
        }
    }

    public void reloadGlobalSettings() {
        SettingsReply reply = SettingsRequest.of(this).execute();
        if (!reply.isSuccess()) {
            throw new IllegalStateException("Connection error while fetching global settings");
        }
        this.globalSettings = reply.getSettings();
    }

    public void reloadLocale() {
        LocaleReply reply = LocaleRequest.of(this).execute();
        if (!reply.isSuccess()) {
            throw new IllegalStateException("Could not fetch locale");
        }
        this.localeHolder = reply.getLocaleHolder();
    }

}
