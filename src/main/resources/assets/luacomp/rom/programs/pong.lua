-- Pong solo: rebata a bolinha com a raquete (setas esquerda/direita ou a/d). q sai.
local w, h = term.getSize()
local raquete, largura = math.floor(w / 2), 7
local bx, by, vx, vy = math.floor(w / 2), 3, 1, 1
local pontos, vidas = 0, 3
local passo = 0.07

local function desenha()
  term.setBackgroundColor(colors.black)
  term.clear()
  term.setCursorPos(1, 1)
  term.setTextColor(colors.yellow)
  write("Pontos: " .. pontos .. "  Vidas: " .. vidas .. "   (a/d ou setas, q sai)")
  term.setCursorPos(math.floor(bx), math.floor(by))
  term.setTextColor(colors.lime)
  write("o")
  term.setCursorPos(raquete, h)
  term.setBackgroundColor(colors.lime)
  write(string.rep(" ", largura))
  term.setBackgroundColor(colors.black)
end

desenha()   -- primeiro quadro ja na tela, sem esperar o primeiro tick
local timer = os.startTimer(passo)
while true do
  local ev, a = os.pullEvent()
  if ev == "timer" and a == timer then
    bx, by = bx + vx, by + vy
    if bx <= 1 then bx, vx = 1, 1 elseif bx >= w then bx, vx = w, -1 end
    if by <= 2 then by, vy = 2, 1 end
    if by >= h - 1 then
      if bx >= raquete and bx <= raquete + largura - 1 then
        vy = -1
        pontos = pontos + 1
        -- bater nas pontas desvia a bola
        if bx < raquete + 2 then vx = -1 elseif bx > raquete + largura - 3 then vx = 1 end
        if pontos % 5 == 0 then passo = math.max(0.03, passo - 0.008) end
      elseif by >= h then
        vidas = vidas - 1
        bx, by, vx, vy = math.floor(w / 2), 3, (math.random(2) == 1) and 1 or -1, 1
        if vidas <= 0 then
          desenha()
          term.setCursorPos(math.floor(w / 2) - 6, math.floor(h / 2))
          term.setTextColor(colors.red)
          write("FIM DE JOGO")
          sleep(1.5)
          break
        end
      end
    end
    desenha()
    timer = os.startTimer(passo)
  elseif ev == "key" then
    if a == keys.left then raquete = math.max(1, raquete - 3)
    elseif a == keys.right then raquete = math.min(w - largura + 1, raquete + 3) end
  elseif ev == "char" then
    if a == "a" then raquete = math.max(1, raquete - 3)
    elseif a == "d" then raquete = math.min(w - largura + 1, raquete + 3)
    elseif a == "q" then break end
  end
end
term.setBackgroundColor(colors.black)
term.setTextColor(colors.white)
term.clear()
term.setCursorPos(1, 1)
print("Pontos finais: " .. pontos)
