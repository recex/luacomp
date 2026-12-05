-- Adivinhe o número de 1 a 100.
math.randomseed(os.epoch("utc"))
local secret = math.random(1, 100)
local tries = 0
print("Pensei em um número de 1 a 100.")
while true do
  write("Seu palpite: ")
  local n = tonumber(read())
  if not n then
    printError("Digite um número.")
  else
    tries = tries + 1
    if n < secret then print("Maior!")
    elseif n > secret then print("Menor!")
    else
      term.setTextColor(colors.lime)
      print("Acertou em " .. tries .. " tentativas!")
      term.setTextColor(colors.white)
      return
    end
  end
end
