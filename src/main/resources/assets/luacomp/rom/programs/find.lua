-- find <padrao> [pasta]  lista arquivos cujo nome combina com o padrao (* e ?)
local args = { ... }
if #args < 1 then printError("uso: find <padrao> [pasta]") return end
local padrao = args[1]
local base = args[2] and shell.resolve(args[2]) or shell.dir()
if not fs.isDir(base) then printError("pasta nao existe: " .. base) return end

-- converte o padrao (* e ?) em padrao Lua uma vez so, fora da varredura
local escapado = padrao:gsub("[%^%$%(%)%%%.%[%]%+%-]", "%%%0")
local luaPadrao = "^" .. escapado:gsub("%*", ".*"):gsub("%?", ".") .. "$"
local function casa(nome) return nome:match(luaPadrao) ~= nil end

local achou = 0
local function varre(pasta, profundidade)
  if profundidade > 12 then return end
  local ok, lista = pcall(fs.list, pasta)
  if not ok then return end
  table.sort(lista)
  for _, nome in ipairs(lista) do
    local cheio = fs.combine(pasta, nome)
    if casa(nome) then print("/" .. cheio) achou = achou + 1 end
    if fs.isDir(cheio) then varre(cheio, profundidade + 1) end
  end
end
varre(base, 0)
if achou == 0 then print("nada encontrado") end
