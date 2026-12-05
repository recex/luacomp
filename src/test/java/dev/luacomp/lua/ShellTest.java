package dev.luacomp.lua;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** O shell responde a comandos de verdade, digitados como o teclado do jogo faria. */
class ShellTest {

    private static TestComputer pcPronto() throws Exception {
        TestComputer pc = new TestComputer().boot();
        assertTrue(pc.waitForText("/>", 8000), "o prompt nunca apareceu:\n" + pc.screen());
        return pc;
    }

    @Test
    void echoImprimeOTexto() throws Exception {
        try (TestComputer pc = pcPronto()) {
            pc.type("echo ola-luiz");
            assertTrue(pc.waitFor(() -> pc.screen().lines().anyMatch(l -> l.trim().equals("ola-luiz")), 5000),
                "echo nao imprimiu o texto:\n" + pc.screen());
        }
    }

    @Test
    void mkdirELsCriamEListamPasta() throws Exception {
        try (TestComputer pc = pcPronto()) {
            pc.type("mkdir pastateste");
            pc.type("ls");
            assertTrue(pc.waitFor(() -> pc.screen().contains("pastateste"), 5000),
                "ls nao mostrou a pasta criada:\n" + pc.screen());
            assertTrue(pc.fs.exists("pastateste"), "a pasta nao existe no FS");
        }
    }

    @Test
    void comandoInexistenteDaErroSemQuebrarOShell() throws Exception {
        try (TestComputer pc = pcPronto()) {
            pc.type("comando_que_nao_existe_xyz");
            assertTrue(pc.waitFor(() -> pc.screen().contains("Comando não encontrado: comando_que_nao_existe_xyz"), 5000),
                "nenhuma mensagem de erro para comando inexistente:\n" + pc.screen());
            // o shell continua vivo: o prompt volta
            assertTrue(pc.waitFor(() -> pc.screen().lines().anyMatch(l -> l.trim().equals("/>")), 3000),
                "o prompt nao voltou depois do erro:\n" + pc.screen());
            assertFalse(pc.machine.hasCrashed(), "o shell quebrou com um comando invalido");
        }
    }
}
