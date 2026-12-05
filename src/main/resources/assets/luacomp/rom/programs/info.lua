-- Informações do computador.
print("Computador #" .. os.getComputerID() .. "  " .. (os.getComputerLabel() or "(sem nome)"))
print("Hora: " .. textutils.formatTime(os.time(), false) .. "   Dia " .. os.day())
print("Espaço livre: " .. math.floor(fs.getFreeSpace("/") / 1000) .. " KB")
if os.isEnergyEnabled() then
  print("Energia: " .. os.getEnergy() .. " / " .. os.getEnergyCapacity() .. " FE")
end
if turtle then
  print("Combustível: " .. tostring(turtle.getFuelLevel()) .. " / " .. tostring(turtle.getFuelLimit()))
end
local names = peripheral.getNames()
if #names == 0 then
  print("Periféricos: nenhum")
else
  print("Periféricos:")
  for _, n in ipairs(names) do print("  " .. n .. "  (" .. peripheral.getType(n) .. ")") end
end
