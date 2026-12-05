package dev.luacomp;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Garante que as traducoes nao divergem do codigo: chave que o Java usa e nao existe no lang
 * aparece crua no jogo ("message.luacomp.x"), e chave so em um idioma quebra o outro.
 */
class LangConsistenciaTest {

    private static final Pattern CHAVE = Pattern.compile("(?:translatable|TranslatableComponent)\\(\\s*\"([^\"]+)\"");
    private static final Pattern PAR = Pattern.compile("\"([^\"]+)\"\\s*:");

    private static Set<String> chavesDoLang(String idioma) throws IOException {
        try (InputStream in = LangConsistenciaTest.class
                .getResourceAsStream("/assets/luacomp/lang/" + idioma + ".json")) {
            assertNotNull(in, "arquivo de idioma ausente: " + idioma);
            String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            Set<String> out = new TreeSet<>();
            Matcher m = PAR.matcher(json);
            while (m.find()) out.add(m.group(1));
            return out;
        }
    }

    private static Set<String> chavesUsadasNoJava() throws IOException {
        Set<String> out = new TreeSet<>();
        Path raiz = Path.of("src/main/java");
        try (Stream<Path> arquivos = Files.walk(raiz)) {
            for (Path p : (Iterable<Path>) arquivos.filter(f -> f.toString().endsWith(".java"))::iterator) {
                Matcher m = CHAVE.matcher(Files.readString(p));
                while (m.find()) out.add(m.group(1));
            }
        }
        return out;
    }

    @Test
    void todaChaveUsadaNoJavaExisteNosDoisIdiomas() throws Exception {
        Set<String> usadas = chavesUsadasNoJava();
        assertFalse(usadas.isEmpty(), "nenhuma chave translatable encontrada: o regex ficou desatualizado?");
        for (String idioma : new String[]{"pt_br", "en_us"}) {
            Set<String> faltando = new TreeSet<>(usadas);
            faltando.removeAll(chavesDoLang(idioma));
            assertTrue(faltando.isEmpty(), "chaves usadas no Java e ausentes em " + idioma + ": " + faltando);
        }
    }

    @Test
    void osDoisIdiomasTemExatamenteAsMesmasChaves() throws Exception {
        Set<String> pt = chavesDoLang("pt_br");
        Set<String> en = chavesDoLang("en_us");
        Set<String> soPt = new TreeSet<>(pt); soPt.removeAll(en);
        Set<String> soEn = new TreeSet<>(en); soEn.removeAll(pt);
        assertTrue(soPt.isEmpty() && soEn.isEmpty(), "so em pt_br: " + soPt + " | so em en_us: " + soEn);
    }

    @Test
    void todoBlocoEItemRegistradoTemNomeNosDoisIdiomas() throws Exception {
        String[] blocos = {"computer", "monitor", "wireless_modem", "wired_modem", "cable", "speaker", "sensor",
                "lamp", "chat_box", "camera", "disk_drive", "turtle", "printer"};
        for (String idioma : new String[]{"pt_br", "en_us"}) {
            Set<String> lang = chavesDoLang(idioma);
            for (String b : blocos) assertTrue(lang.contains("block.luacomp." + b), idioma + " sem nome do bloco " + b);
            assertTrue(lang.contains("item.luacomp.disk"), idioma + " sem nome do disquete");
            assertTrue(lang.contains("item.luacomp.printout"), idioma + " sem nome da pagina impressa");
        }
    }

    @Test
    void textoFixoNaoVoltaAosItensQueOJogadorVe() throws Exception {
        // regressao: "Disk #", "Nenhuma pagina pronta." e afins nao podem voltar como literais
        String[] proibidos = {"\"Disk #\"", "Component.literal(\"Nenhuma", "Component.literal(\"Câmera fora"};
        for (String arq : new String[]{"item/DiskItem.java", "block/PrinterBlock.java", "client/CameraClient.java"}) {
            String src = Files.readString(Path.of("src/main/java/dev/luacomp/" + arq));
            for (String p : proibidos) assertFalse(src.contains(p), arq + " voltou a usar texto fixo: " + p);
        }
    }
}
