package me.semx11.autotip.gson.adapter.impl;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import me.semx11.autotip.gson.adapter.TypeAdapter;

import java.time.LocalDate;

public class LocalDateAdapter implements TypeAdapter<LocalDate> {

    @Override
    public LocalDate deserialize(JsonElement json) {
        if (json.isJsonObject()) {
            JsonObject obj = json.getAsJsonObject();
            return LocalDate.of(obj.get("year").getAsInt(),
                    obj.get("month").getAsInt(),
                    obj.get("day").getAsInt());
        }
        return LocalDate.parse(json.getAsString());
    }

    @Override
    public JsonElement serialize(LocalDate src) {
        return new JsonPrimitive(src.toString());
    }

}
