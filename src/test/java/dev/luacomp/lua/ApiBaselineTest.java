package dev.luacomp.lua;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Linha de base: o que o README promete que existe, executado dentro de um computador de verdade. */
class ApiBaselineTest {

    TestComputer pc;

    @BeforeEach
    void sobe() throws Exception {
        pc = new TestComputer().boot();
        assertTrue(pc.waitForText("/>", 8000), "o prompt nunca apareceu:\n" + pc.screen());
    }

    @AfterEach
    void desce() { pc.close(); }

    private String lua(String codigo) throws Exception { return pc.lua(codigo); }

    // ------------------------------------------------------------------ textutils

    @Test
    void serializeEUnserializeFazemIdaEVolta() throws Exception {
        String r = lua("local t = {a=1, b={2,3,'x'}, c=true}\n"
            + "local s = textutils.serialize(t)\n"
            + "local u = textutils.unserialize(s)\n"
            + "print(u.a, u.b[1], u.b[2], u.b[3], u.c)");
        assertEquals("1\t2\t3\tx\ttrue", r);
    }

    @Test
    void jsonIdaEVolta() throws Exception {
        String r = lua("local s = textutils.serializeJSON({n=5, s='oi', l={1,2}})\n"
            + "local u = textutils.unserializeJSON(s)\n"
            + "print(u.n, u.s, u.l[2])");
        assertEquals("5\toi\t2", r);
    }

    @Test
    void formatTimeFormata() throws Exception {
        String r = lua("print(textutils.formatTime(13.5, true))");
        assertEquals("13:30", r);
    }

    @Test
    void urlEncodeEscapaEspacos() throws Exception {
        assertEquals("a%20b%26c", lua("print(textutils.urlEncode('a b&c'))"));
    }

    // ------------------------------------------------------------------ colors

    @Test
    void colorsCombineSubtractTest() throws Exception {
        String r = lua("local c = colors.combine(colors.red, colors.blue)\n"
            + "print(colors.test(c, colors.red), colors.test(c, colors.green))\n"
            + "local d = colors.subtract(c, colors.red)\n"
            + "print(colors.test(d, colors.red), colors.test(d, colors.blue))");
        assertEquals("true\tfalse\nfalse\ttrue", r);
    }

    @Test
    void colorsToBlitEFromBlitSaoInversos() throws Exception {
        String r = lua("print(colors.toBlit(colors.red), colors.fromBlit('e') == colors.red)");
        assertEquals("e\ttrue", r);
    }

    // ------------------------------------------------------------------ fs

    @Test
    void fsEscreveELe() throws Exception {
        String r = lua("local f = fs.open('x.txt','w') f.write('ola') f.close()\n"
            + "local g = fs.open('x.txt','r') print(g.readAll()) g.close()\n"
            + "print(fs.exists('x.txt'), fs.isDir('x.txt'), fs.getSize('x.txt'))");
        assertEquals("ola\ntrue\tfalse\t3", r);
    }

    @Test
    void fsCombineENameDirNormalizam() throws Exception {
        String r = lua("print(fs.combine('a/b','../c'), fs.getName('a/b/c.lua'), fs.getDir('a/b/c.lua'))");
        assertEquals("a/c\tc.lua\ta/b", r);
    }

    @Test
    void fsListaEApaga() throws Exception {
        String r = lua("fs.makeDir('d') local f = fs.open('d/a','w') f.close()\n"
            + "print(#fs.list('d'), fs.list('d')[1])\n"
            + "fs.delete('d') print(fs.exists('d'))");
        assertEquals("1\ta\nfalse", r);
    }

    @Test
    void fsNaoDeixaEscaparDaPasta() throws Exception {
        // isca: um arquivo FORA da pasta do computador, ao lado dela
        java.nio.file.Path isca = pc.root.getParent().resolve("isca-luacomp-" + System.nanoTime() + ".txt");
        java.nio.file.Files.writeString(isca, "SEGREDO");
        try {
            String nome = isca.getFileName().toString();
            String r = lua(
                "local tentativas = {'../" + nome + "', '/../" + nome + "', 'a/../../" + nome + "',\n"
              + "  '..\\\\" + nome + "', './../" + nome + "', '" + isca.toString().replace("\\", "/") + "'}\n"
              + "for _, p in ipairs(tentativas) do\n"
              + "  local ok, f = pcall(fs.open, p, 'r')\n"
              + "  if ok and f then print('ESCAPOU: '..p..' -> '..tostring(f.readAll())) f.close() end\n"
              + "  local ex = pcall(fs.exists, p) and fs.exists(p)\n"
              + "  if ex then print('EXISTE-FORA: '..p) end\n"
              + "end\n"
              + "print('fim')");
            assertEquals("fim", r.trim(), "o fs alcancou um arquivo fora da pasta do computador:\n" + r);
        } finally {
            java.nio.file.Files.deleteIfExists(isca);
        }
    }

    @Test
    void fsFindAchaPorPadrao() throws Exception {
        String r = lua("local f = fs.open('abc.lua','w') f.close()\n"
            + "local r = fs.find('*.lua') print(#r >= 1, r[1])");
        assertTrue(r.startsWith("true"), r);
    }

    // ------------------------------------------------------------------ os / eventos / timers

    @Test
    void timerDisparaQuandoORelogioDoJogoAvanca() throws Exception {
        // o programa grava "esperando" e depois fica preso no pullEvent('timer'); o teste avanca
        // o relogio do jogo (20 ticks = 1 s) e confere que o evento chega com o id certo.
        pc.fs.write("tm.lua",
            "local id = os.startTimer(1)\n"
          + "local f = fs.open('tm.estado','w') f.write('esperando') f.close()\n"
          + "local ev, got\n"
          + "repeat ev, got = os.pullEvent('timer') until got == id\n"
          + "local g = fs.open('tm.estado','w') g.write('disparou') g.close()\n");
        pc.type("tm");
        assertTrue(pc.waitFor(() -> pc.fs.exists("tm.estado"), 5000), "o programa nao chegou a armar o timer");
        assertEquals("esperando", pc.fs.read("tm.estado"));
        Thread.sleep(150);
        assertEquals("esperando", pc.fs.read("tm.estado"), "o timer disparou antes do tempo");
        pc.advanceTicks(10);   // 0,5 s: ainda nao
        Thread.sleep(150);
        assertEquals("esperando", pc.fs.read("tm.estado"), "o timer disparou com meio segundo");
        pc.advanceTicks(15);   // passou de 1 s
        assertTrue(pc.waitFor(() -> "disparou".equals(pc.fs.read("tm.estado")), 5000),
            "o timer nao disparou depois de 1 s de jogo:\n" + pc.screen());
    }

    @Test
    void queueEventEntregaEvento() throws Exception {
        String r = lua("os.queueEvent('meu_evento', 7, 'x')\n"
            + "local e, a, b = os.pullEvent('meu_evento')\n"
            + "print(e, a, b)");
        assertEquals("meu_evento\t7\tx", r);
    }

    @Test
    void osVersionExiste() throws Exception {
        assertTrue(lua("print(os.version())").startsWith("LuaComp"));
    }

    // ------------------------------------------------------------------ parallel

    @Test
    void parallelWaitForAllRodaTudo() throws Exception {
        String r = lua("local n = 0\n"
            + "parallel.waitForAll(function() n = n + 1 end, function() n = n + 10 end)\n"
            + "print(n)");
        assertEquals("11", r);
    }

    @Test
    void parallelWaitForAnyTerminaNoPrimeiro() throws Exception {
        String r = lua("local quem\n"
            + "local id = parallel.waitForAny(function() quem = 'a' end, function() while true do os.pullEvent('nunca') end end)\n"
            + "print(quem, id)");
        assertEquals("a\t1", r);
    }

    // ------------------------------------------------------------------ window / paintutils

    @Test
    void windowCriaEEscreve() throws Exception {
        String r = lua("local w = window.create(term.current(), 1, 1, 10, 3, true)\n"
            + "w.setCursorPos(1,1) w.write('abc')\n"
            + "local tw, th = w.getSize() print(tw, th)");
        assertEquals("10\t3", r);
    }

    @Test
    void paintutilsParseiaImagem() throws Exception {
        String r = lua("local img = paintutils.parseImage('e0\\n0e')\n"
            + "print(type(img), #img)");
        assertTrue(r.startsWith("table"), r);
    }

    // ------------------------------------------------------------------ seguranca do sandbox

    @Test
    void ioELuajavaNaoExistem() throws Exception {
        String r = lua("print(type(io), type(luajava), type(debug), type(require) , type(package))");
        assertFalse(r.contains("table"), "uma biblioteca perigosa vazou para o Lua: " + r);
    }

    @Test
    void loopInfinitoEAbortadoEOShellContinuaVivo() throws Exception {
        pc.fs.write("loop.lua", "while true do end");
        pc.type("loop");
        // depois do limite de CPU (7 s) o programa e abortado com erro e o prompt volta
        assertTrue(pc.waitFor(() -> pc.screen().contains("Too long without yielding"), 20000),
            "o loop infinito nao foi abortado pelo limitador de CPU:\n" + pc.screen());
        assertTrue(pc.waitFor(() -> {
                String[] l = pc.screen().split("\n");
                int erro = -1, prompt = -1;
                for (int i = 0; i < l.length; i++) {
                    if (l[i].contains("Too long without yielding")) erro = i;
                    if (l[i].trim().equals("/>")) prompt = i;
                }
                return erro >= 0 && prompt > erro;
            }, 5000),
            "o prompt nao voltou depois do aborto:\n" + pc.screen());
        // e o computador continua respondendo
        pc.type("echo vivo");
        assertTrue(pc.waitFor(() -> pc.screen().lines().anyMatch(l -> l.trim().equals("vivo")), 5000),
            "o shell nao respondeu depois de abortar o loop:\n" + pc.screen());
    }

    @Test
    void loadComEnvTambemEhLimitado() throws Exception {
        // o jogador pode chamar load() com um env proprio para tentar escapar do limitador.
        // Antes da correcao o LuaClosure ficava sem Globals e rodava sem hook de CPU.
        pc.fs.write("burla.lua",
            "local f = load('while true do end', '=burla', 't', {})\n"
          + "local ok, err = pcall(f)\n"
          + "local h = fs.open('burla.out','w') h.write(tostring(ok)..'|'..tostring(err)) h.close()\n");
        pc.type("burla");
        assertTrue(pc.waitFor(() -> pc.fs.exists("burla.out"), 20000),
            "load() com env proprio escapou do limitador de CPU:\n" + pc.screen());
        String r = pc.fs.read("burla.out");
        assertTrue(r.startsWith("false|") && r.contains("Too long without yielding"), "resultado inesperado: " + r);
    }

    @Test
    void loadComEnvIsolaVariaveisGlobais() throws Exception {
        String r = lua(
            "local env = setmetatable({}, {__index=_G})\n"
          + "local f = load('minha_global = 42 return minha_global', '=x', 't', env)\n"
          + "print(f(), env.minha_global, rawget(_G, 'minha_global'))");
        assertEquals("42\t42\tnil", r.trim(), "o env nao isolou a variavel global: " + r);
    }

    @Test
    void loadRejeitaBytecode() throws Exception {
        String r = lua(
            "local f, err = load('\\27Lua bytecode falso', '=b', 'b')\n"
          + "print(f == nil, err ~= nil)\n"
          + "local g, err2 = load('\\27Lua bytecode falso')\n"
          + "print(g == nil, err2 ~= nil)");
        assertEquals("true\ttrue\ntrue\ttrue", r.trim(), "load aceitou bytecode: " + r);
    }

    @Test
    void loadAceitaFuncaoLeitoraEErroDeSintaxeRetornaNil() throws Exception {
        String r = lua(
            "local partes = {'return ', '1 + ', '2'} local i = 0\n"
          + "local f = load(function() i = i + 1 return partes[i] end)\n"
          + "print(f and f())\n"
          + "local g, err = load('isto nao e lua !!!', '=ruim')\n"
          + "print(g == nil, type(err))");
        assertEquals("3\ntrue\tstring", r.trim(), "load com funcao leitora ou erro de sintaxe falhou: " + r);
    }
}
