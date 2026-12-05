-- Cronometro. Enter marca uma volta, q sai. Usa o relogio do jogo (os.clock).
local inicio = os.clock()
local voltas = {}
local function fmt(s) return string.format("%02d:%05.2f", math.floor(s / 60), s % 60) end
print("Cronometro. Enter = volta, q = sair.")
local timer = os.startTimer(0.1)
local _, y0 = term.getCursorPos()
while true do
  local ev, a = os.pullEvent()
  if ev == "timer" and a == timer then
    local x, y = term.getCursorPos()
    term.setCursorPos(1, y)
    term.clearLine()
    write(fmt(os.clock() - inicio))
    timer = os.startTimer(0.1)
  elseif ev == "key" and a == keys.enter then
    voltas[#voltas + 1] = os.clock() - inicio
    local _, y = term.getCursorPos()
    term.setCursorPos(1, y)
    term.clearLine()
    print("volta " .. #voltas .. ": " .. fmt(voltas[#voltas]))
  elseif ev == "char" and a == "q" then
    print()
    print("total: " .. fmt(os.clock() - inicio))
    return
  end
end
