package dev.luacomp.lua;

import dev.luacomp.block.ComputerBlockEntity;
import dev.luacomp.fs.ComputerFS;
import dev.luacomp.terminal.Terminal;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

/**
 * Computador de teste: sobe o LuaMachine REAL (mesmo bios.lua, mesmo shell.lua, mesmas APIs
 * Java) sem precisar do Minecraft rodando.
 *
 * O unico atalho: o ComputerBlockEntity e criado sem passar pelo construtor (que exige o
 * jogo inicializado). A maquina so usa um punhado de metodos dele (id, rotulo, tempo, redstone),
 * entao a gente preenche os campos de que ela precisa.
 */
public final class TestComputer implements AutoCloseable {

    public final Terminal term;
    public final ComputerFS fs;
    public final LuaMachine machine;
    public final Path root;

    public TestComputer() throws Exception {
        this(Terminal.WIDTH, Terminal.HEIGHT);
    }

    public TestComputer(int w, int h) throws Exception {
        this.root = Files.createTempDirectory("luacomp-test");
        this.term = new Terminal(w, h);
        this.fs = new ComputerFS(root);
        // o jogo monta a "rom" no ComputerBlockEntity (que o teste nao usa); aqui usamos o mesmo
        // RomInstaller, apontado para uma pasta propria, para os programas do sistema existirem.
        this.fs.mountReadOnly("rom", dev.luacomp.fs.RomInstaller.install(root.resolveSibling(root.getFileName() + "-mundo")));
        this.machine = new LuaMachine(blockEntitySemConstrutor(), term, fs);
    }

    @SuppressWarnings("unchecked")
    private static ComputerBlockEntity blockEntitySemConstrutor() throws Exception {
        Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        sun.misc.Unsafe unsafe = (sun.misc.Unsafe) f.get(null);
        return (ComputerBlockEntity) unsafe.allocateInstance(ComputerBlockEntity.class);
    }

    public TestComputer boot() {
        machine.start();
        return this;
    }

    /** Texto atual da tela, uma linha por fileira, sem espacos finais. */
    public String screen() {
        int w = term.width(), h = term.height();
        char[] t = new char[w * h];
        byte[] c = new byte[w * h];
        term.snapshot(t, c);
        StringBuilder sb = new StringBuilder();
        for (int y = 0; y < h; y++) {
            sb.append(new String(t, y * w, w).stripTrailing()).append('\n');
        }
        return sb.toString();
    }

    public boolean screenContains(String s) {
        return screen().contains(s);
    }

    /** Espera ate a condicao ficar verdadeira (ou estoura o tempo). */
    public boolean waitFor(BooleanSupplier cond, long ms) throws InterruptedException {
        long fim = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(ms);
        while (System.nanoTime() < fim) {
            if (cond.getAsBoolean()) return true;
            Thread.sleep(15);
        }
        return cond.getAsBoolean();
    }

    public boolean waitForText(String s, long ms) throws InterruptedException {
        return waitFor(() -> screenContains(s), ms);
    }

    /** Digita um texto e aperta Enter, do jeito que o teclado do jogo faria. */
    public void type(String text) {
        for (char ch : text.toCharArray()) machine.queueEvent("char", String.valueOf(ch));
        machine.queueEvent("key", 257, false); // Enter
    }

    /**
     * Avanca o relogio do jogo (em ticks) e dispara os timers vencidos. Move gameTime E dayTime
     * juntos, como o ComputerBlockEntity faz a cada tick (gameTime = level.getGameTime(),
     * dayTime = level.getDayTime()): os.clock/timers usam o primeiro, os.time/os.day/alarmes o segundo.
     */
    public void advanceTicks(long ticks) throws Exception {
        Field g = ComputerBlockEntity.class.getDeclaredField("gameTime");
        Field d = ComputerBlockEntity.class.getDeclaredField("dayTime");
        g.setAccessible(true);
        d.setAccessible(true);
        g.setLong(machine.be(), machine.be().getGameTime() + ticks);
        d.setLong(machine.be(), machine.be().getDayTime() + ticks);
        machine.tick(machine.be().getGameTime());
    }

    /**
     * Roda um trecho de Lua dentro do computador (como se fosse um programa no shell) e devolve
     * o que ele imprimiu. O programa e gravado em /t.lua e executado com "t"; a saida vai para um
     * arquivo, porque a tela do terminal e pequena e rola.
     */
    public String lua(String codigo) throws Exception {
        String saida = "/t.out";
        String envelope =
            "local __buf = {}\n"
          + "local function print(...) local t = {} for i=1,select('#',...) do t[#t+1]=tostring((select(i,...))) end __buf[#__buf+1]=table.concat(t,'\\t') end\n"
          + "local ok, err = pcall(function()\n" + codigo + "\nend)\n"
          + "if not ok then __buf[#__buf+1]='ERRO: '..tostring(err) end\n"
          + "local f = fs.open('" + saida + "','w') f.write(table.concat(__buf,'\\n')) f.close()\n"
          + "os.queueEvent('__t_fim')\n";
        fs.write("t.lua", envelope);
        if (fs.exists("t.out")) fs.delete("t.out");
        type("t");
        boolean fim = waitFor(() -> fs.exists("t.out"), 10000);
        if (!fim) throw new AssertionError("o programa Lua nao terminou:\n" + screen());
        Thread.sleep(40);
        return fs.read("t.out");
    }

    @Override
    public void close() {
        machine.kill();
    }
}
