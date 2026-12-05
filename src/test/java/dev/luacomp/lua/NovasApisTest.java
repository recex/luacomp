package dev.luacomp.lua;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** APIs que o mod nao tinha e que programas de ComputerCraft costumam usar. */
class NovasApisTest {

    private TestComputer pc;

    @BeforeEach
    void sobe() throws Exception {
        pc = new TestComputer().boot();
        assertTrue(pc.waitForText("/>", 8000), "o prompt nunca apareceu:\n" + pc.screen());
    }

    @AfterEach
    void desce() { pc.close(); }

    private String lua(String codigo) throws Exception { return pc.lua(codigo); }

    // ------------------------------------------------------------------ os.date
    // Valores de referencia calculados com o Python (datetime, UTC), independente do codigo Lua.

    @Test
    void dateFormataAEpocaUnix() throws Exception {
        assertEquals("1970-01-01 00:00:00", lua("print(os.date('%Y-%m-%d %H:%M:%S', 0))").trim());
        assertEquals("Thursday January", lua("print(os.date('%A %B', 0))").trim());
    }

    @Test
    void dateAcertaAnosBissextos() throws Exception {
        // 2000-02-29 e 2004-02-29 existem; 2100 nao e bissexto (divisivel por 100 mas nao por 400)
        assertEquals("2000-02-29", lua("print(os.date('%Y-%m-%d', 951782400))").trim());
        assertEquals("2004-02-29", lua("print(os.date('%Y-%m-%d', 1078012800))").trim());
        assertEquals("2024-02-29 12:34:56", lua("print(os.date('%Y-%m-%d %H:%M:%S', 1709210096))").trim());
        assertEquals("2100-01-01", lua("print(os.date('%Y-%m-%d', 4102444800))").trim());
    }

    @Test
    void dateTabelaTemCamposCertos() throws Exception {
        // 2024-02-29 12:34:56 = quinta, dia 60 do ano
        String r = lua("local d = os.date('*t', 1709210096)\n"
            + "print(d.year, d.month, d.day, d.hour, d.min, d.sec, d.wday, d.yday)");
        assertEquals("2024\t2\t29\t12\t34\t56\t5\t60", r.trim());
        // 2024-12-31 23:59:59 = terca, dia 366 (ano bissexto)
        String r2 = lua("local d = os.date('*t', 1735689599) print(d.yday, d.wday, d.month, d.day)");
        assertEquals("366\t3\t12\t31", r2.trim());
    }

    @Test
    void dateAceitaPrefixoUtcEFormatosComuns() throws Exception {
        assertEquals("2024-02-29", lua("print(os.date('!%F', 1709210096))").trim());
        assertEquals("12:34", lua("print(os.date('%R', 1709210096))").trim());
        assertEquals("12:34:56", lua("print(os.date('%T', 1709210096))").trim());
        assertEquals("12:34:56 PM", lua("print(os.date('%I:%M:%S %p', 1709210096))").trim());
        assertEquals("100%", lua("print(os.date('100%%', 0))").trim());
    }

    @Test
    void dateRejeitaFormatoInvalidoSemQuebrar() throws Exception {
        String r = lua("local ok, err = pcall(os.date, '%Q', 0) print(ok, type(err))");
        assertEquals("false\tstring", r.trim());
    }

    @Test
    void dateSemArgumentoUsaORelogioReal() throws Exception {
        String r = lua("local y = tonumber(os.date('%Y')) print(y >= 2024 and y < 2200)");
        assertEquals("true", r.trim());
    }

    // ------------------------------------------------------------------ os.setAlarm

    @Test
    void alarmeDisparaQuandoOHorarioDoJogoPassa() throws Exception {
        // programa: arma um alarme 1 h (de jogo) a frente e espera o evento "alarm"
        pc.fs.write("al.lua",
            "local alvo = (os.time() + 1) % 24\n"
          + "local id = os.setAlarm(alvo)\n"
          + "local f = fs.open('al.estado','w') f.write('esperando:'..tostring(id)) f.close()\n"
          + "local ev, got = os.pullEvent('alarm')\n"
          + "local g = fs.open('al.estado','w') g.write('disparou:'..tostring(got)..':'..tostring(got == id)) g.close()\n");
        pc.type("al");
        assertTrue(pc.waitFor(() -> pc.fs.exists("al.estado"), 5000), "o programa nao armou o alarme");
        assertTrue(pc.fs.read("al.estado").startsWith("esperando:"), pc.fs.read("al.estado"));
        Thread.sleep(200);
        assertTrue(pc.fs.read("al.estado").startsWith("esperando:"), "o alarme disparou antes da hora");
        // 1 hora de jogo = 1000 ticks; avanca 1100 em passos, como o jogo faria
        for (int i = 0; i < 11; i++) { pc.advanceTicks(100); Thread.sleep(60); }
        assertTrue(pc.waitFor(() -> pc.fs.read("al.estado").startsWith("disparou:"), 8000),
            "o alarme nao disparou depois de 1 h de jogo: " + pc.fs.read("al.estado") + "\n" + pc.screen());
        assertTrue(pc.fs.read("al.estado").endsWith(":true"), "o id do evento nao bate com o id do alarme");
    }

    @Test
    void alarmeCanceladoNaoDispara() throws Exception {
        pc.fs.write("ac.lua",
            "local id = os.setAlarm((os.time() + 1) % 24)\n"
          + "os.cancelAlarm(id)\n"
          + "local t = os.startTimer(30)\n"      // espera um timer longo; so ele deve chegar
          + "local ev = os.pullEvent()\n"
          + "local g = fs.open('ac.estado','w') g.write(tostring(ev)) g.close()\n");
        pc.type("ac");
        Thread.sleep(300);
        for (int i = 0; i < 12; i++) { pc.advanceTicks(100); Thread.sleep(40); }
        assertTrue(pc.waitFor(() -> pc.fs.exists("ac.estado"), 8000), "o programa nao recebeu nenhum evento");
        assertNotEquals("alarm", pc.fs.read("ac.estado"), "um alarme cancelado disparou");
    }

    @Test
    void alarmeNaoQuebraProgramasQueFiltramOutrosEventos() throws Exception {
        // regressao: o wrapper de pullEventRaw nao pode engolir nem atrasar eventos normais
        String r = lua(
            "os.setAlarm((os.time() + 5) % 24)\n"
          + "os.queueEvent('meu_evento', 7)\n"
          + "local ev, v = os.pullEvent('meu_evento')\n"
          + "print(ev, v)");
        assertEquals("meu_evento\t7", r.trim());
    }

    // ------------------------------------------------------------------ colors.rgb8
    // Referencias calculadas com Python: rgb(1,.5,0)=0xff8000, rgb(1,1,1)=0xffffff.

    @Test
    void rgb8ConverteEntreTresComponentesEInteiro() throws Exception {
        assertEquals("16744448\t0\t16777215", lua("print(colors.rgb8(1, 0.5, 0), colors.rgb8(0, 0, 0), colors.rgb8(1, 1, 1))").trim());
        // 0xF0A010 -> (240/255, 160/255, 16/255)
        String r = lua("local r, g, b = colors.rgb8(0xF0A010)\n"
            + "print(math.floor(r * 255 + 0.5), math.floor(g * 255 + 0.5), math.floor(b * 255 + 0.5))");
        assertEquals("240\t160\t16", r.trim(), "0xF0A010 = (240, 160, 16)");
    }

    @Test
    void rgb8IdaEVoltaNaoPerdeCor() throws Exception {
        String r = lua("local ok = true\n"
            + "for _, n in ipairs({0, 1, 255, 0x123456, 0xABCDEF, 0xFFFFFF}) do\n"
            + "  if colors.rgb8(colors.rgb8(n)) ~= n then ok = false print('falhou', n) end\n"
            + "end print(ok)");
        assertEquals("true", r.trim());
    }

    // ------------------------------------------------------------------ fs.complete

    @Test
    void fsCompleteDevolveSufixosDeArquivosEPastas() throws Exception {
        pc.fs.makeDir("proj");
        pc.fs.write("proj/alfa.lua", "x");
        pc.fs.write("proj/alicate.txt", "x");
        pc.fs.makeDir("proj/aula");
        pc.fs.write("proj/beta.lua", "x");
        String r = lua("print(table.concat(fs.complete('al', 'proj'), ','))");
        assertEquals("fa.lua,icate.txt", r.trim(), "so arquivos que comecam com 'al', sem a pasta 'aula'");
        String r2 = lua("print(table.concat(fs.complete('a', 'proj'), ','))");
        assertEquals("lfa.lua,licate.txt,ula/", r2.trim(), "pasta termina com / e entra por padrao");
        String r3 = lua("print(table.concat(fs.complete('a', 'proj', true, false), ','))");
        assertEquals("lfa.lua,licate.txt", r3.trim(), "includeDirs=false tira as pastas");
        String r4 = lua("print(#fs.complete('zzz', 'proj'))");
        assertEquals("0", r4.trim());
    }

    @Test
    void fsCompleteEntraEmSubpastaESeguraCaminhoInvalido() throws Exception {
        pc.fs.makeDir("proj");
        pc.fs.write("proj/alfa.lua", "x");
        assertEquals("fa.lua", lua("print(table.concat(fs.complete('proj/al', ''), ','))").trim());
        assertEquals("0", lua("print(#fs.complete('naoexiste/x', ''))").trim());
    }

    // ------------------------------------------------------------------ textutils.tabulate

    @Test
    void tabulateAlinhaColunasPeloMaiorItem() throws Exception {
        pc.fs.write("tb.lua",
            "textutils.tabulate({'nome','id'}, {'a','1'}, {'cabide','22'})\n"
          + "local f = fs.open('tb.ok','w') f.write('1') f.close()\n");
        pc.type("tb");
        assertTrue(pc.waitFor(() -> pc.fs.exists("tb.ok"), 5000), pc.screen());
        // coluna 1 tem largura 6 ('cabide'); colunas separadas por 1 espaco; ultima coluna sem padding
        assertTrue(pc.screen().contains("nome   id"), "cabecalho desalinhado:\n" + pc.screen());
        assertTrue(pc.screen().contains("a      1"), "linha 'a' desalinhada:\n" + pc.screen());
        assertTrue(pc.screen().contains("cabide 22"), "linha 'cabide' desalinhada:\n" + pc.screen());
    }

    @Test
    void tabulateRejeitaTipoInvalidoSemQuebrarOComputador() throws Exception {
        String r = lua("local ok, err = pcall(textutils.tabulate, 'texto solto') print(ok, type(err))");
        assertEquals("false\tstring", r.trim());
    }

    @Test
    void tabulateRestauraACorDoTexto() throws Exception {
        String r = lua("local antes = term.getTextColor()\n"
            + "textutils.tabulate(colors.red, {'x'}, colors.lime, {'y'})\n"
            + "print(term.getTextColor() == antes)");
        assertEquals("true", r.trim().lines().reduce((a, b) -> b).orElse(""));
    }

    // ------------------------------------------------------------------ slowWrite / slowPrint

    @Test
    void slowWriteEscreveTodoOTextoDevagar() throws Exception {
        pc.fs.write("sw.lua",
            "textutils.slowPrint('lento', 50)\n"
          + "local f = fs.open('sw.ok','w') f.write('1') f.close()\n");
        pc.type("sw");
        // sleep() espera timers do jogo; o teste faz o relogio andar (5 letras a 50/s = 0,1 s cada)
        assertTrue(pc.waitFor(() -> { try { pc.advanceTicks(2); } catch (Exception e) { throw new RuntimeException(e); }
            return pc.fs.exists("sw.ok"); }, 10000), "slowPrint nao terminou:\n" + pc.screen());
        assertTrue(pc.screen().lines().anyMatch(l -> l.trim().equals("lento")), pc.screen());
    }

    @Test
    void slowWriteRejeitaTaxaInvalida() throws Exception {
        String r = lua("local ok = pcall(textutils.slowWrite, 'x', 0) print(ok)");
        assertEquals("false", r.trim());
    }

    // ------------------------------------------------------------------ shell.complete e Tab

    @Test
    void shellCompleteCompletaComandosEProgramas() throws Exception {
        pc.fs.write("meuprog.lua", "x");
        String r = lua("print(table.concat(shell.complete('ec'), ','))");
        assertEquals("ho", r.trim(), "ec -> echo");
        String r2 = lua("print(table.concat(shell.complete('meup'), ','))");
        assertEquals("rog", r2.trim(), "programa da pasta atual");
        String r3 = lua("print(table.concat(shell.complete('sna'), ','))");
        assertEquals("ke", r3.trim(), "programa do rom (snake)");
    }

    @Test
    void shellCompleteCompletaArquivosNosArgumentos() throws Exception {
        pc.fs.write("relatorio.txt", "x");
        String r = lua("print(table.concat(shell.complete('cat rel'), ','))");
        assertEquals("atorio.txt", r.trim());
    }

    @Test
    void teclaTabCompletaOComandoNoPrompt() throws Exception {
        for (char ch : "ech".toCharArray()) pc.machine.queueEvent("char", String.valueOf(ch));
        pc.machine.queueEvent("key", 258, false); // Tab
        assertTrue(pc.waitFor(() -> pc.screen().lines().anyMatch(l -> l.contains("echo")), 5000),
            "Tab nao completou 'ech' para 'echo':\n" + pc.screen());
    }

    // ------------------------------------------------------------------ pagedPrint

    @Test
    void pagedPrintPausaQuandoATelaEncheERetomaComUmaTecla() throws Exception {
        pc.fs.write("pg.lua",
            "local linhas = {}\n"
          + "for i = 1, 40 do linhas[#linhas + 1] = 'linha ' .. i end\n"
          + "local n = textutils.pagedPrint(table.concat(linhas, '\\n'))\n"
          + "local f = fs.open('pg.ok','w') f.write(tostring(n)) f.close()\n");
        pc.type("pg");
        // a tela tem 19 linhas: tem que parar no aviso antes de chegar ao fim
        assertTrue(pc.waitFor(() -> pc.screen().contains("tecle algo para continuar"), 8000),
            "pagedPrint nao pausou ao encher a tela:\n" + pc.screen());
        assertFalse(pc.fs.exists("pg.ok"), "pagedPrint terminou sem esperar tecla");
        assertFalse(pc.screen().contains("linha 40"), "imprimiu tudo sem pausar:\n" + pc.screen());
        // varias teclas ate acabar
        for (int i = 0; i < 6 && !pc.fs.exists("pg.ok"); i++) {
            pc.machine.queueEvent("char", "x");
            Thread.sleep(250);
        }
        assertTrue(pc.waitFor(() -> pc.fs.exists("pg.ok"), 8000), "pagedPrint nao terminou:\n" + pc.screen());
        assertEquals("40", pc.fs.read("pg.ok"), "devolveu a quantidade errada de linhas");
    }

    @Test
    void pagedPrintComTextoCurtoNaoPausa() throws Exception {
        String r = lua("local n = textutils.pagedPrint('a\\nb\\nc') print(n)");
        assertEquals("3", r.trim());
    }
}
