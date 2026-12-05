-- grep <texto> <arquivo>  mostra as linhas que contem o texto (sem regex: busca literal)
local args = { ... }
if #args < 2 then printError("uso: grep <texto> <arquivo>") return end
local alvo = shell.resolve(args[2])
if not fs.exists(alvo) or fs.isDir(alvo) then printError("arquivo nao existe: " .. args[2]) return end
local f = fs.open(alvo, "r")
local conteudo = f.readAll()
f.close()
local n, achou = 0, 0
for linha in (conteudo .. "\n"):gmatch("(.-)\n") do
  n = n + 1
  if linha:find(args[1], 1, true) then
    print(n .. ": " .. linha)
    achou = achou + 1
  end
end
if achou == 0 then print("nenhuma linha contem '" .. args[1] .. "'") end
