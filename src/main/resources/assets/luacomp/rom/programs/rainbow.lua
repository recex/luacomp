-- Faz todas as lâmpadas conectadas passarem pelas 16 cores. Ctrl+T para sair.
local lamps = { peripheral.find("lamp") }
if #lamps == 0 then
  printError("Nenhuma lâmpada conectada.")
  return
end
local order = { colors.red, colors.orange, colors.yellow, colors.lime, colors.green, colors.cyan,
  colors.lightBlue, colors.blue, colors.purple, colors.magenta, colors.pink }
print(#lamps .. " lâmpada(s). Ctrl+T para parar.")
local i = 0
while true do
  for n, lamp in ipairs(lamps) do
    lamp.setOn(true)
    lamp.setColor(order[(i + n) % #order + 1])
  end
  i = i + 1
  sleep(0.4)
end
