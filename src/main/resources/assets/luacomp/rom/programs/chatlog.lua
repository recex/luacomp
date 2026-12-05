-- Mostra o chat do jogo (precisa de uma caixa de chat conectada). Ctrl+T para sair.
if not peripheral.find("chat_box") then
  printError("Conecte uma caixa de chat ao computador.")
  return
end
print("Escutando o chat... (Ctrl+T para sair)")
while true do
  local _, player, message = os.pullEvent("chat")
  term.setTextColor(colors.yellow)
  write(player .. ": ")
  term.setTextColor(colors.white)
  print(message)
end
