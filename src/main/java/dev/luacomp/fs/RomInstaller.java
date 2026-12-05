package dev.luacomp.fs;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Copia os programas do sistema (assets/luacomp/rom, listados em index.txt) para a pasta "rom" do mundo. */
public final class RomInstaller {
    private RomInstaller() {}

    private static final Set<Path> DONE = ConcurrentHashMap.newKeySet();

    public static Path install(Path worldRoot) {
        Path rom = worldRoot.resolve("luacomp").resolve("rom").toAbsolutePath().normalize();
        if (!DONE.add(rom)) return rom;

        try (InputStream index = RomInstaller.class.getResourceAsStream("/assets/luacomp/rom/index.txt")) {
            Files.createDirectories(rom);
            if (index == null) return rom;
            for (String line : new String(index.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                String name = line.trim();
                if (name.isEmpty()) continue;
                try (InputStream in = RomInstaller.class.getResourceAsStream("/assets/luacomp/rom/" + name)) {
                    if (in == null) continue;
                    byte[] data = in.readAllBytes();
                    Path target = rom.resolve(name).normalize();
                    if (!target.startsWith(rom)) continue;
                    if (!Files.exists(target) || Files.size(target) != data.length) {
                        Files.createDirectories(target.getParent());
                        Files.write(target, data);
                    }
                }
            }
        } catch (IOException ignored) {
            DONE.remove(rom); // tenta de novo na próxima vez
        }
        return rom;
    }
}
