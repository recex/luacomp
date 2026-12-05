-- cal [mes] [ano]  calendario do mes (padrao: mes e ano reais, em UTC)
local args = { ... }
local t = os.date("*t")
local mes = tonumber(args[1]) or t.month
local ano = tonumber(args[2]) or t.year
if mes < 1 or mes > 12 or ano < 1 or ano > 9999 then printError("uso: cal [mes 1-12] [ano]") return end

local function bissexto(a) return (a % 4 == 0 and a % 100 ~= 0) or a % 400 == 0 end
local dias = { 31, bissexto(ano) and 29 or 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31 }
-- dia da semana do dia 1 (0 = domingo), algoritmo de Zeller
local function diaSemana(a, m, d)
  if m < 3 then m = m + 12 a = a - 1 end
  local k, j = a % 100, math.floor(a / 100)
  local h = (d + math.floor(13 * (m + 1) / 5) + k + math.floor(k / 4) + math.floor(j / 4) + 5 * j) % 7
  return (h + 6) % 7
end
local nomes = { "Janeiro", "Fevereiro", "Marco", "Abril", "Maio", "Junho", "Julho", "Agosto",
                "Setembro", "Outubro", "Novembro", "Dezembro" }
local titulo = nomes[mes] .. " " .. ano
print(string.rep(" ", math.max(0, math.floor((20 - #titulo) / 2))) .. titulo)
print("Do Se Te Qa Qi Se Sa")
local linha = string.rep("   ", diaSemana(ano, mes, 1))
for d = 1, dias[mes] do
  linha = linha .. string.format("%2d ", d)
  if (diaSemana(ano, mes, d)) == 6 or d == dias[mes] then print((linha:gsub("%s+$", ""))) linha = "" end
end
