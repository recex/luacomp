-- Calculadora: calc 2+3*4   (ou sem argumento para o modo interativo; linha vazia sai)
local args = { ... }

local function avaliar(expr)
  -- so aceita numeros, operadores, parenteses e funcoes de math: nada de codigo arbitrario
  if expr:find("[^%d%s%+%-%*/%%%^%(%)%.,%a_]") then return nil, "caractere invalido" end
  for nome in expr:gmatch("[%a_][%w_]*") do
    if nome ~= "pi" and nome ~= "huge" and not math[nome] then return nil, "desconhecido: " .. nome end
  end
  local env = setmetatable({}, { __index = math })
  local f, err = load("return " .. expr, "=calc", "t", env)
  if not f then return nil, "expressao invalida" end
  local ok, r = pcall(f)
  if not ok then return nil, "erro ao calcular" end
  if type(r) ~= "number" then return nil, "resultado nao numerico" end
  return r
end

local function mostrar(expr)
  local r, err = avaliar(expr)
  if r == nil then printError(err) return false end
  if r == math.floor(r) and math.abs(r) < 1e15 then print(string.format("%d", r)) else print(r) end
  return true
end

if #args > 0 then
  return mostrar(table.concat(args, " "))
end

print("Calculadora. Linha vazia para sair.")
while true do
  write("> ")
  local l = read()
  if l == "" then return end
  mostrar(l)
end
