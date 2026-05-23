package me.semx11.autotip.api;

import me.semx11.autotip.api.request.Request;

import java.io.UnsupportedEncodingException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class GetBuilder {

    private static final String BASE_URL = "https://api.autotip.pro/";

    private final StringBuilder urlBuilder;

    private GetBuilder(Request request) {
        this.urlBuilder = new StringBuilder(BASE_URL + request.getType().getEndpoint());
    }

    public static GetBuilder of(Request request) {
        return new GetBuilder(request);
    }

    public GetBuilder addParameter(String key, Object value) {
        if (urlBuilder.indexOf("?") < 0) {
            urlBuilder.append("?");
        } else {
            urlBuilder.append("&");
        }
        try {
            urlBuilder.append(URLEncoder.encode(key, StandardCharsets.UTF_8.name()));
            urlBuilder.append("=");
            urlBuilder.append(URLEncoder.encode(String.valueOf(value), StandardCharsets.UTF_8.name()));
        } catch (UnsupportedEncodingException e) {
            throw new RuntimeException(e);
        }
        return this;
    }

    public URI build() {
        try {
            return new URI(urlBuilder.toString());
        } catch (URISyntaxException e) {
            throw new RuntimeException(e);
        }
    }

}
