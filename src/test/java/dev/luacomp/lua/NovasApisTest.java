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
}
