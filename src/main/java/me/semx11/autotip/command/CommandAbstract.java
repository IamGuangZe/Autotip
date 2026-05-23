package me.semx11.autotip.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import me.semx11.autotip.Autotip;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

public abstract class CommandAbstract {

    protected final Autotip autotip;

    public CommandAbstract(Autotip autotip) {
        this.autotip = autotip;
    }

    public abstract LiteralArgumentBuilder<FabricClientCommandSource> build();

}
