package me.semx11.autotip.api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import me.semx11.autotip.Autotip;
import me.semx11.autotip.api.reply.Reply;
import me.semx11.autotip.api.request.Request;
import me.semx11.autotip.gson.adapter.impl.*;
import me.semx11.autotip.gson.exclusion.AnnotationExclusionStrategy;
import me.semx11.autotip.util.ErrorReport;
import me.semx11.autotip.util.Version;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

public class RequestHandler {

    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(LocalDate.class, new LocalDateAdapter())
            .registerTypeAdapter(Locale.class, new LocaleAdapter())
            .registerTypeAdapter(Pattern.class, new PatternAdapter())
            .registerTypeAdapter(SessionKey.class, new SessionKeyAdapter())
            .registerTypeAdapter(Version.class, new VersionAdapter())
            .setExclusionStrategies(new AnnotationExclusionStrategy())
            .create();

    private static Autotip autotip;

    public static void setAutotip(Autotip autotip) {
        RequestHandler.autotip = autotip;
    }

    public static Optional<Reply> getReply(Request request, URI uri) {
        String json = null;
        try {
            HttpURLConnection conn = (HttpURLConnection) uri.toURL().openConnection();
            conn.setRequestProperty("User-Agent", "Autotip v" + autotip.getVersion());

            InputStream input;
            if (conn.getResponseCode() < HttpURLConnection.HTTP_BAD_REQUEST) {
                input = conn.getInputStream();
            } else {
                input = conn.getErrorStream();
            }
            json = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            Autotip.LOGGER.debug(request.getType() + " JSON: " + json);

            Reply reply = GSON.fromJson(json, (Type) request.getType().getReplyClass());

            return Optional.ofNullable(reply);
        } catch (IOException | JsonParseException e) {
            ErrorReport.reportException(e);
            Autotip.LOGGER.info(request.getType() + " JSON: " + json);
            return Optional.empty();
        }
    }

}
