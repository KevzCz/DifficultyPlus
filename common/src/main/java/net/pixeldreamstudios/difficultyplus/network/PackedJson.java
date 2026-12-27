package net.pixeldreamstudios.difficultyplus.network;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public final class PackedJson {

    private static final int LARGEST_TEXT = 16 * 1024 * 1024;

    private PackedJson() {}

    public static <T> StreamCodec<ByteBuf, T> of(Codec<T> codec) {
        return ByteBufCodecs.BYTE_ARRAY.map(bytes -> unpack(codec, bytes), value -> pack(codec, value));
    }

    public static <T> byte[] pack(Codec<T> codec, T value) {
        JsonElement json = codec.encodeStart(JsonOps.INSTANCE, value).getOrThrow(EncoderException::new);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (GZIPOutputStream packed = new GZIPOutputStream(bytes)) {
            packed.write(json.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new EncoderException(e);
        }
        return bytes.toByteArray();
    }

    private static <T> T unpack(Codec<T> codec, byte[] bytes) {
        try (GZIPInputStream packed = new GZIPInputStream(new ByteArrayInputStream(bytes))) {
            byte[] text = packed.readNBytes(LARGEST_TEXT);
            JsonElement json = JsonParser.parseString(new String(text, StandardCharsets.UTF_8));
            return codec.parse(JsonOps.INSTANCE, json).getOrThrow(DecoderException::new);
        } catch (IOException e) {
            throw new DecoderException(e);
        }
    }
}
