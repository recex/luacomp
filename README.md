# Lua Computers (Forge 1.20.1)

Mod de computadores programáveis em Lua, inspirado no ComputerCraft: Tweaked.

## Como rodar
1. Java 17.
2. Gradle wrapper: copie `gradlew`, `gradlew.bat` e a pasta `gradle/` do MDK do Forge 1.20.1,
   ou rode `gradle wrapper --gradle-version 8.8`.
3. `./gradlew runClient` para testar, `./gradlew build` para gerar o .jar (em `build/libs/`).

> O projeto foi escrito sem poder compilar. No primeiro build, pequenos erros de compilação podem aparecer.

## Blocos (aba Redstone do criativo)
| Bloco | Para que serve |
|---|---|
| Computador | GUI de terminal 51x19, Lua, shell e editor |
| Monitor | Telas que se juntam em retângulos até 8x6; clique direito gera `monitor_touch` |
| Modem sem fio | Mensagens por canal com alcance (config), base do `rednet` |
| Modem com fio + Cabo | Rede de cabos: expõe os periféricos ligados a cada modem como `tipo_N` |
| Alto-falante | `playNote`, `playSound` |
| Sensor de entidades | `getEntities`, `getPlayers` |
| Câmera | Modelo 3D com lente e suporte. **Clique direito = olhar pela câmera** (visão real do mundo, Shift sai). No Lua: `capture`, `setRotation`, `rotate`, `getRotation` |
| Leitor de disquete + Disquete | Clique com o disquete insere, mão vazia ejeta. O disquete vira a pasta `disk` |
| Turtle | Computador que anda, cava, coloca blocos, pega/solta itens |
| Lâmpada Colorida | 16 cores. Acende com redstone ou clique; corante na mão troca a cor. Periférico `lamp`: `setColor(colors.x)`, `setOn(bool)` |
| Caixa de Chat | `say(msg, [nome])`, `tell(jogador, msg, [nome])`; evento `chat` com o que os jogadores escrevem |
| Impressora | `newPage`, `write`, `setPageTitle`, `endPage`; papel e corantes por clique ou hopper. Clique com a página impressa mostra o texto no chat |

Qualquer bloco com inventário (baú, barril, funil...) encostado no computador, ou ligado por modem com fio, vira o periférico `inventory`
(`size list getItemDetail getItemLimit pushItems pullItems`).

Periférico encostado no computador aparece pelo lado (`left`, `top`...). Modem com fio encostado no computador
(placa presa nele) liga o computador à rede de cabos.

## Atalhos na GUI
Ctrl+T terminar programa - Ctrl+R ligar/reiniciar - Ctrl+Shift+S desligar - Ctrl+V colar - Esc fecha

## Shell
`ls cd mkdir rm cp mv cat edit echo clear lua id label time reboot shutdown peripherals`
`wget <url> [arq]` · `pastebin get|run|put` · `store [list|install nome]`

**Tab** completa comandos, programas e nomes de arquivo (várias opções: completa o prefixo comum e lista as outras).

Editor (`edit arq.lua`): realce de sintaxe Lua, Ctrl+S salva, Ctrl+Q sai, Ctrl+V cola texto grande.

## APIs Lua
`term` (+`term.redirect`) · `fs` · `os` (timers, eventos, `getEnergy`) · `redstone`/`rs` · `colors` · `keys`
`peripheral` (`getNames isPresent getType getMethods call wrap find`) · `http` (`get post request checkURL`) · `rednet`
`parallel` (`waitForAny waitForAll`) · `textutils` (`serialize unserialize serializeJSON unserializeJSON formatTime urlEncode tabulate pagedPrint slowWrite slowPrint`)
`require` · `turtle` (só em turtles) · `colors.combine/subtract/test/toBlit/fromBlit`
`os.date` (`%Y %y %m %d %H %I %M %S %p %A %a %B %b %j %w %F %T %R %c %x %X`, `"*t"`, prefixo `!`; sempre UTC; `%e`, `%Z` e `%u` não existem) · `os.setAlarm/cancelAlarm` (evento `alarm`) · `colors.rgb8` · `fs.complete` · `shell.complete`
`settings` · `term.setPaletteColor/getPaletteColor` · `window` (create, reposition, setVisible, redraw...) · `paintutils` (drawPixel/Line/Box/FilledBox/Image, loadImage) · `fs.find`

Eventos: `key key_up char paste terminate redstone timer http_success http_failure
peripheral peripheral_detach modem_message monitor_touch disk disk_eject`

## Exemplos
```lua
-- monitor
local mon = peripheral.find("monitor")
mon.setTextScale(1)
mon.clear()
mon.setCursorPos(1, 1)
mon.write("Olá, monitor!")

-- redirecionar o terminal para o monitor
local old = term.redirect(mon)
print("isso aparece no monitor")
term.redirect(old)

-- rede sem fio
rednet.open("top")            -- lado do modem
rednet.broadcast("oi", "chat")
local id, msg = rednet.receive("chat", 5)

-- alto-falante
local sp = peripheral.find("speaker")
sp.playNote("harp", 1, 12)

-- baixar e rodar do pastebin (no shell):  pastebin run <código>
```

## Turtles
Shift+clique com um item na mão coloca no inventário (16 slots); Shift+clique com a mão vazia devolve o primeiro item.
Hoppers e canos também enxergam o inventário. A frente do turtle aponta para onde o jogador olhava ao colocar.
Combustível: `turtle.refuel()` queima o item do slot selecionado (carvão = 80 movimentos). Desative em `turtle.fuelEnabled`.
Ao quebrar, o computador mantém ID, nome, inventário e combustível no item.

`forward back up down turnLeft turnRight · dig digUp digDown · place placeUp placeDown · attack* · detect* inspect*
drop* suck* · select getSelectedSlot getItemCount getItemSpace getItemDetail · getFuelLevel getFuelLimit refuel`

## Disquetes
Disquete = redstone + papel. Cada disquete tem um ID e uma pasta no mundo (125 KB), que aparece em `disk` (`disk2`...).
Evento `disk` ao inserir, `disk_eject` ao remover. O leitor é o periférico `drive` (`getMountPath`, `getDiskLabel`, `setDiskLabel`, `ejectDisk`...).

## Programas do sistema (pasta `rom/programs`, somente leitura)
`snake` · `guess` · `matrix` · `paint` · `clock` (usa monitor se houver) · `rainbow` (lâmpadas) · `info` · `chatlog`
Utilitários: `calc 2+3*4` (só números e funções de `math`) · `find *.lua [pasta]` · `tree [pasta]` · `grep texto arq` (busca literal) · `cal [mês] [ano]` · `stopwatch`
Jogos: `mines` (campo minado; a primeira jogada é sempre segura) · `pong`
É só digitar o nome no shell. A pasta `rom` aparece em todo computador.

## Câmera
O jogador vê o mundo renderizado de verdade a partir da câmera (só dentro da distância de renderização do jogador,
porque o cliente só tem os chunks de perto). Para cameras fixas num ponto de vigilância, deixe-as perto de onde o jogador estará.

## Exemplos prontos
Na pasta `examples/` do projeto: `tunnel.lua` (turtle), `chat.lua` (rednet), `camera_view.lua`, `disco.lua`.
Copie para o computador com `pastebin`, `wget` ou colando no `edit` (Ctrl+V).

## Configuração (`config/luacomp-common.toml`)
- `http`: liga/desliga, lista de domínios permitidos (padrão: pastebin e github), tempo limite, tamanho máximo,
  chave do Pastebin (só no servidor), URL do índice da loja. Endereços locais/privados são sempre bloqueados.
- `computer.cpuTimeoutMs`: tempo máximo sem ceder a vez.
- `energy`: consumo de FE por tick e por CPU usada (desligado por padrão).
- `peripherals`: alcance do modem, modem entre dimensões, raio do sensor.
- `turtle`: combustível (ligado, inicial, limite), atraso das ações, permitir cavar.

Formato do índice da loja: arquivo Lua `return { {name="x", url="https://...", desc="..."}, ... }`.

## Limitações conhecidas
- Memória: não há cota por computador. Existe limite de tempo de CPU, limite de `string.rep` e uma trava que aborta o script quando a memória da JVM passa de 92%
- `http`: a checagem de IP privado resolve o DNS antes de conectar (sem fixar o IP)
- Turtle: não tem animação de movimento, não tem ferramentas equipáveis nem `craft`; `place` não calcula
  orientação para todos os blocos; cavar/colocar não consulta proteções de terreno de outros mods
- Monitores grandes em escala pequena mandam muitos dados; atualização limitada a ~7 por segundo
- `camera.capture` (Lua) usa as cores de mapa dos blocos: visual simples, sem entidades
- A cabeça da câmera não gira visualmente quando você muda a rotação pelo Lua (a visão e o `capture` giram)
- Visão pela câmera não funciona além da distância de renderização
- Não existem: áudio de disquete
- Texturas provisórias
- Compila com Gradle 8.8 e JDK 17 e tem 71 testes automatizados (`./gradlew test`), mas **nunca foi executado dentro do Minecraft**: a parte Java que depende do jogo (blocos, GUI, renderização, rede) só foi compilada, não testada em jogo
- Os testes sobem o `LuaMachine` real (mesmos `bios.lua`, `shell.lua` e APIs Java) sem o Minecraft; o `ComputerBlockEntity` é criado sem passar pelo construtor
- `fs.getDrive`, `fs.getCapacity`, `fs.attributes`, `term.wrap` e `term.nativePaletteColor` não existem

## Testes
`./gradlew test` roda a suíte (JUnit 5) em `src/test`. `TestComputer` sobe um computador de verdade e permite digitar comandos, ler a tela, avançar o relógio do jogo e rodar trechos de Lua. Cobre boot, shell, `fs` (inclusive tentativa de escapar da pasta), `textutils`, alarmes, todos os programas do `rom` e a consistência das traduções.

Limite de CPU: um programa que passa de `cpuTimeoutMs` sem ceder a vez é abortado com `Too long without yielding`, inclusive quando chamado por `load(src, nome, "t", env)`.

## Gerar texturas e modelos de novo
`python3 tools/gen_assets.py` recria todas as texturas e modelos 3D. Edite o script para mudar cores e formas.
