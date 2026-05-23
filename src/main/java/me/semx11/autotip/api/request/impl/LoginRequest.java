package me.semx11.autotip.api.request.impl;

import me.semx11.autotip.Autotip;
import me.semx11.autotip.api.GetBuilder;
import me.semx11.autotip.api.RequestHandler;
import me.semx11.autotip.api.RequestType;
import me.semx11.autotip.api.reply.Reply;
import me.semx11.autotip.api.reply.impl.LoginReply;
import me.semx11.autotip.api.request.Request;

import java.net.URI;
import java.util.Optional;

public class LoginRequest implements Request<LoginReply> {

    private final Autotip autotip;
    private final String username;
    private final String uuid;
    private final String hash;
    private final int tips;

    private LoginRequest(Autotip autotip, String username, String uuid, String hash, int tips) {
        this.autotip = autotip;
        this.username = username;
        this.uuid = uuid;
        this.hash = hash;
        this.tips = tips;
    }

    public static LoginRequest of(Autotip autotip, String username, String uuid, String hash, int tips) {
        return new LoginRequest(autotip, username, uuid, hash, tips);
    }

    @Override
    public LoginReply execute() {
        URI uri = GetBuilder.of(this)
                .addParameter("username", this.username)
                .addParameter("uuid", this.uuid)
                .addParameter("tips", this.tips)
                .addParameter("v", this.autotip.getVersion())
                .addParameter("mc", "1.8.9")
                .addParameter("os", System.getProperty("os.name"))
                .addParameter("hash", this.hash)
                .build();

        Optional<Reply> optional = RequestHandler.getReply(this, uri);
        return optional
                .map(reply -> (LoginReply) reply)
                .orElseGet(() -> new LoginReply(false));
    }

    @Override
    public RequestType getType() {
        return RequestType.LOGIN;
    }

}
