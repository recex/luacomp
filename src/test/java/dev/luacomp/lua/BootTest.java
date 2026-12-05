package dev.luacomp.lua;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** O computador sobe de verdade: bios.lua + shell.lua + todas as APIs Java juntos. */
class BootTest {

    @Test
    void computadorSobeEMostraOPrompt() throws Exception {
        try (TestComputer pc = new TestComputer().boot()) {
            boolean subiu = pc.waitFor(() -> !pc.screen().isBlank(), 8000);
            assertTrue(subiu, "a tela continuou vazia depois do boot");
            assertFalse(pc.machine.hasCrashed(), "a maquina quebrou no boot:\n" + pc.screen());
            assertFalse(pc.screenContains("Erro:"), "o boot imprimiu um erro:\n" + pc.screen());
        }
    }
}
