package me.semx11.autotip.util;

import com.google.gson.JsonObject;
import me.semx11.autotip.Autotip;
import me.semx11.autotip.event.impl.EventClientConnection;
import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class ErrorReport {

    private static Autotip autotip;

    public static void setAutotip(Autotip autotip) {
        ErrorReport.autotip = autotip;
    }

    public static void reportException(Throwable t) {
        Autotip.LOGGER.error(t.getMessage(), t);
        try {
            URL url = new URL("https://api.autotip.pro/error_report.php");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();

            conn.setRequestMethod("POST");
            conn.setDoOutput(true);

            JsonObjectBuilder builder = JsonObjectBuilder.newBuilder()
                    .addString("username", autotip.getPlayerUsername())
                    .addString("uuid", autotip.getPlayerUuid())
                    .addString("v", autotip.getVersion())
                    .addString("mc", autotip.getMcVersion())
                    .addString("os", System.getProperty("os.name"))
                    .addString("fabric", FabricLoader.getInstance()
                            .getModContainer("fabricloader")
                            .map(c -> c.getMetadata().getVersion().getFriendlyString())
                            .orElse("unknown"))
                    .addString("stackTrace", getStackTrace(t))
                    .addNumber("time", System.currentTimeMillis());

            if (autotip.isInitialized()) {
                EventClientConnection event = autotip.getEventClientConnection();
                builder.addString("sessionKey", autotip.getSessionManager().getKey())
                        .addString("serverIp", event.getServerIp());
            }

            byte[] jsonBytes = builder.build().toString().getBytes(StandardCharsets.UTF_8);

            conn.setFixedLengthStreamingMode(jsonBytes.length);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("User-Agent", "Autotip v" + autotip.getVersion());
            conn.connect();

            try (OutputStream out = conn.getOutputStream()) {
                out.write(jsonBytes);
            }

            InputStream input;
            if (conn.getResponseCode() < HttpURLConnection.HTTP_BAD_REQUEST) {
                input = conn.getInputStream();
            } else {
                input = conn.getErrorStream();
            }
            String json = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            Autotip.LOGGER.info("Error JSON: " + json);

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static String getStackTrace(Throwable t) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        t.printStackTrace(pw);
        return sw.toString();
    }

    private static class JsonObjectBuilder {

        private final JsonObject obj;

        private JsonObjectBuilder(JsonObject obj) {
            this.obj = obj;
        }

        static JsonObjectBuilder newBuilder() {
            return new JsonObjectBuilder(new JsonObject());
        }

        JsonObjectBuilder addString(String property, Object value) {
            obj.addProperty(property, String.valueOf(value));
            return this;
        }

        JsonObjectBuilder addNumber(String property, Number value) {
            obj.addProperty(property, value);
            return this;
        }

        JsonObject build() {
            return obj;
        }

    }

}
