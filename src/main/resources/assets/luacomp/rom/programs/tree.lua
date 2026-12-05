-- tree [pasta]  mostra a arvore de arquivos
local args = { ... }
local base = args[1] and shell.resolve(args[1]) or shell.dir()
if not fs.isDir(base) then printError("pasta nao existe: " .. base) return end
local arquivos, pastas = 0, 0
local function desenha(pasta, prefixo, nivel)
  if nivel > 12 then return end
  local ok, lista = pcall(fs.list, pasta)
  if not ok then return end
  table.sort(lista)
  for i, nome in ipairs(lista) do
    local ultimo = i == #lista
    local cheio = fs.combine(pasta, nome)
    local dir = fs.isDir(cheio)
    print(prefixo .. (ultimo and "`-- " or "|-- ") .. nome .. (dir and "/" or ""))
    if dir then pastas = pastas + 1 desenha(cheio, prefixo .. (ultimo and "    " or "|   "), nivel + 1)
    else arquivos = arquivos + 1 end
  end
end
print("/" .. base)
desenha(base, "", 0)
print(pastas .. " pastas, " .. arquivos .. " arquivos")
