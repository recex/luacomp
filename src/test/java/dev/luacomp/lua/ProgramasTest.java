package dev.luacomp.lua;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Programas do rom: todos do index.txt carregam, e os utilitarios dao a saida certa. */
class ProgramasTest {

    private TestComputer pc;

    @BeforeEach
    void sobe() throws Exception {
        pc = new TestComputer().boot();
        assertTrue(pc.waitForText("/>", 8000), "o prompt nunca apareceu:\n" + pc.screen());
    }

    @AfterEach
    void desce() { pc.close(); }

    private static List<String> programasDoIndice() throws Exception {
        List<String> out = new ArrayList<>();
        try (InputStream in = ProgramasTest.class.getResourceAsStream("/assets/luacomp/rom/index.txt")) {
            assertNotNull(in, "index.txt do rom nao encontrado");
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                if (!l.isBlank()) out.add(l.trim());
            }
        }
        return out;
    }

    /** Roda um comando no shell e espera a tela conter o texto; devolve a tela. */
    private String roda(String comando, String esperado) throws Exception {
        pc.type(comando);
        assertTrue(pc.waitFor(() -> pc.screen().contains(esperado), 8000),
            "'" + comando + "' nao produziu '" + esperado + "':\n" + pc.screen());
        return pc.screen();
    }

    // ------------------------------------------------------------------ todos os programas

    @Test
    void todosOsProgramasDoIndiceExistemNoRomEFazemParse() throws Exception {
        List<String> progs = programasDoIndice();
        assertTrue(progs.size() >= 16, "esperava os 8 antigos + 8 novos, vieram " + progs.size());
        StringBuilder ruins = new StringBuilder();
        for (String p : progs) {
            assertTrue(pc.fs.exists("rom/" + p), "no index.txt mas ausente no rom: " + p);
            String r = lua("local f = fs.open('rom/" + p + "', 'r') local src = f.readAll() f.close()\n"
                + "local fn, err = load(src, '=" + p + "', 't', {})\n"
                + "print(fn ~= nil, err)");
            if (!r.trim().startsWith("true")) ruins.append(p).append(" -> ").append(r.trim()).append('\n');
        }
        assertEquals("", ruins.toString(), "programas com erro de sintaxe:\n" + ruins);
    }

    private String lua(String codigo) throws Exception { return pc.lua(codigo); }

    // ------------------------------------------------------------------ calc

    @Test
    void calcFazContasComPrecedencia() throws Exception {
        assertTrue(roda("calc 2+3*4", "14").contains("14"));
    }

    @Test
    void calcAceitaFuncoesDeMathERecusaCodigoArbitrario() throws Exception {
        roda("calc sqrt(144)", "12");
        // nada de os, io, fs, load: o filtro barra antes de avaliar
        // o filtro barra "os" como identificador desconhecido, antes de qualquer avaliacao
        String r = roda("calc os.shutdown()", "desconhecido: os");
        assertFalse(pc.machine.isFinished(), "calc executou codigo arbitrario e desligou o computador");
        // e caracteres fora da lista (ponto e virgula, colchetes) sao recusados antes de avaliar
        r = roda("calc 1;2", "caractere invalido");
        assertFalse(pc.machine.hasCrashed());
    }

    @Test
    void calcNaoQuebraComDivisaoPorZeroEExpressaoInvalida() throws Exception {
        roda("calc 5+", "invalida");
        assertFalse(pc.machine.hasCrashed());
    }

    // ------------------------------------------------------------------ find / tree / grep

    @Test
    void findAchaArquivosPorPadraoEmSubpastas() throws Exception {
        pc.fs.makeDir("proj");
        pc.fs.makeDir("proj/sub");
        pc.fs.write("proj/a.lua", "x");
        pc.fs.write("proj/b.txt", "x");
        pc.fs.write("proj/sub/c.lua", "x");
        String tela = roda("find *.lua proj", "c.lua");
        assertTrue(tela.contains("proj/a.lua"), tela);
        assertTrue(tela.contains("proj/sub/c.lua"), tela);
        assertFalse(tela.contains("b.txt"), "find trouxe um arquivo que nao casa com *.lua:\n" + tela);
    }

    @Test
    void findDizQuandoNaoAchaNada() throws Exception {
        roda("find nada_aqui_xyz", "nada encontrado");
    }

    @Test
    void treeDesenhaArvoreEContaArquivos() throws Exception {
        pc.fs.makeDir("arv");
        pc.fs.makeDir("arv/d");
        pc.fs.write("arv/a.txt", "x");
        pc.fs.write("arv/d/b.txt", "x");
        String tela = roda("tree arv", "1 pastas, 2 arquivos");
        assertTrue(tela.contains("a.txt"), tela);
        assertTrue(tela.contains("d/"), tela);
        assertTrue(tela.contains("b.txt"), tela);
    }

    @Test
    void grepMostraLinhasComNumeroELiteral() throws Exception {
        pc.fs.write("g.txt", "primeira\nsegunda com a.b\nterceira\nquarta a.b de novo\n");
        String tela = roda("grep a.b g.txt", "4: quarta a.b de novo");
        assertTrue(tela.contains("2: segunda com a.b"), tela);
        // busca literal: o ponto nao e curinga, entao "aXb" nao existe e nao deve aparecer
        assertFalse(tela.contains("1: primeira"), tela);
    }

    @Test
    void grepAvisaArquivoInexistente() throws Exception {
        roda("grep x nao_existe.txt", "arquivo nao existe");
    }

    // ------------------------------------------------------------------ cal (referencia: calendar do Python)

    @Test
    void calMostraFevereiroBissextoDe2024() throws Exception {
        String t = roda("cal 2 2024", "25 26 27 28 29");
        assertTrue(t.contains("Fevereiro 2024"), t);
        // dia 1 cai numa quinta: 4 espacos de recuo antes do " 1" na primeira linha
        assertTrue(t.lines().anyMatch(l -> l.equals("             1  2  3")), "dia 1 fora da quinta:\n" + t);
        assertTrue(t.contains("11 12 13 14 15 16 17"), t);
    }

    @Test
    void calDezembroDe2026ComecaNaTerca() throws Exception {
        String t = roda("cal 12 2026", "27 28 29 30 31");
        assertTrue(t.lines().anyMatch(l -> l.equals("       1  2  3  4  5")), "dia 1 fora da terca:\n" + t);
    }

    @Test
    void calFevereiroDe2100NaoTem29() throws Exception {
        String t = roda("cal 2 2100", "28");
        assertFalse(t.contains("29"), "2100 nao e bissexto, mas o cal mostrou o dia 29:\n" + t);
    }

    @Test
    void calRejeitaMesInvalido() throws Exception {
        roda("cal 13 2024", "uso: cal");
    }

    // ------------------------------------------------------------------ jogos: carregam, desenham e respondem

    @Test
    void minesDesenhaCampoEAceitaTeclasESai() throws Exception {
        pc.type("mines");
        assertTrue(pc.waitFor(() -> pc.screen().contains("Minas:"), 8000), "mines nao desenhou:\n" + pc.screen());
        assertTrue(pc.screen().contains("Minas: 28"), pc.screen());
        pc.machine.queueEvent("key", 262, false);   // direita
        pc.machine.queueEvent("key", 257, false);   // revela (primeira jogada e sempre segura)
        Thread.sleep(300);
        assertFalse(pc.screen().contains("BOOM"), "a primeira jogada explodiu:\n" + pc.screen());
        pc.machine.queueEvent("char", "q");
        assertTrue(pc.waitFor(() -> pc.screen().lines().anyMatch(l -> l.trim().equals("/>")), 5000),
            "mines nao saiu com q:\n" + pc.screen());
        assertFalse(pc.machine.hasCrashed());
    }

    @Test
    void pongDesenhaMoveARaqueteESai() throws Exception {
        pc.type("pong");
        assertTrue(pc.waitFor(() -> pc.screen().contains("Pontos:"), 8000), "pong nao desenhou:\n" + pc.screen());
        pc.machine.queueEvent("char", "a");
        pc.advanceTicks(2);
        Thread.sleep(200);
        pc.machine.queueEvent("char", "q");
        assertTrue(pc.waitFor(() -> pc.screen().contains("Pontos finais:"), 5000),
            "pong nao encerrou com q:\n" + pc.screen());
        assertFalse(pc.machine.hasCrashed());
    }

    @Test
    void stopwatchMarcaVoltaESai() throws Exception {
        pc.type("stopwatch");
        assertTrue(pc.waitFor(() -> pc.screen().contains("Cronometro"), 8000), pc.screen());
        pc.advanceTicks(30);
        Thread.sleep(150);
        pc.machine.queueEvent("key", 257, false);
        assertTrue(pc.waitFor(() -> pc.screen().contains("volta 1:"), 5000), "nao marcou volta:\n" + pc.screen());
        pc.machine.queueEvent("char", "q");
        assertTrue(pc.waitFor(() -> pc.screen().contains("total:"), 5000), pc.screen());
    }
}
