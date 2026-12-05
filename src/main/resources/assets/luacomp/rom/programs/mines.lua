-- Campo minado. Setas movem, Enter/espaco revela, f marca bandeira, q sai.
local W, H, MINAS = 16, 12, 28
local campo, visivel, bandeira
local cx, cy = 1, 1
local fim, venceu = false, false

local function dentro(x, y) return x >= 1 and x <= W and y >= 1 and y <= H end

local function vizinhos(x, y)
  local n = 0
  for dy = -1, 1 do for dx = -1, 1 do
    if (dx ~= 0 or dy ~= 0) and dentro(x + dx, y + dy) and campo[y + dy][x + dx] == "*" then n = n + 1 end
  end end
  return n
end

local function novo(evitarX, evitarY)
  campo, visivel, bandeira = {}, {}, {}
  for y = 1, H do campo[y], visivel[y], bandeira[y] = {}, {}, {} for x = 1, W do campo[y][x] = 0 end end
  math.randomseed(os.epoch("utc"))
  local colocadas = 0
  while colocadas < MINAS do
    local x, y = math.random(1, W), math.random(1, H)
    -- a primeira jogada e sempre segura: nada de mina na casa e ao redor dela
    local perto = evitarX and math.abs(x - evitarX) <= 1 and math.abs(y - evitarY) <= 1
    if campo[y][x] ~= "*" and not perto then campo[y][x] = "*" colocadas = colocadas + 1 end
  end
  for y = 1, H do for x = 1, W do
    if campo[y][x] ~= "*" then campo[y][x] = vizinhos(x, y) end
  end end
end

local function revelar(x, y)
  if not dentro(x, y) or visivel[y][x] or bandeira[y][x] then return end
  visivel[y][x] = true
  if campo[y][x] == "*" then fim = true return end
  if campo[y][x] == 0 then
    for dy = -1, 1 do for dx = -1, 1 do revelar(x + dx, y + dy) end end
  end
end

local function conferirVitoria()
  for y = 1, H do for x = 1, W do
    if campo[y][x] ~= "*" and not visivel[y][x] then return end
  end end
  fim, venceu = true, true
end

local cores = { colors.lightBlue, colors.lime, colors.red, colors.blue, colors.brown, colors.cyan, colors.black, colors.gray }

local function desenha()
  term.setBackgroundColor(colors.black)
  term.clear()
  term.setCursorPos(1, 1)
  term.setTextColor(colors.yellow)
  local marcadas = 0
  for y = 1, H do for x = 1, W do if bandeira[y][x] then marcadas = marcadas + 1 end end end
  write("Minas: " .. (MINAS - marcadas) .. "   setas=mover enter=revelar f=bandeira q=sair")
  for y = 1, H do
    term.setCursorPos(2, y + 2)
    for x = 1, W do
      local sel = (x == cx and y == cy)
      term.setBackgroundColor(sel and colors.gray or colors.black)
      if bandeira[y][x] then term.setTextColor(colors.red) write("F ")
      elseif not visivel[y][x] then term.setTextColor(colors.lightGray) write(". ")
      elseif campo[y][x] == "*" then term.setTextColor(colors.red) write("* ")
      elseif campo[y][x] == 0 then term.setTextColor(colors.gray) write("  ")
      else term.setTextColor(cores[campo[y][x]] or colors.white) write(campo[y][x] .. " ") end
    end
  end
  term.setBackgroundColor(colors.black)
  term.setCursorPos(2, H + 4)
  if fim then
    term.setTextColor(venceu and colors.lime or colors.red)
    write(venceu and "Voce venceu!" or "BOOM! Fim de jogo.")
  end
end

novo()
local primeira = true
while true do
  desenha()
  if fim then os.sleep(0.2) local ev = os.pullEvent("key") break end
  local ev, k, c = os.pullEvent()
  if ev == "key" then
    if k == keys.left then cx = math.max(1, cx - 1)
    elseif k == keys.right then cx = math.min(W, cx + 1)
    elseif k == keys.up then cy = math.max(1, cy - 1)
    elseif k == keys.down then cy = math.min(H, cy + 1)
    elseif k == keys.enter or k == keys.space then
      if primeira then novo(cx, cy) primeira = false end
      revelar(cx, cy)
      if not fim then conferirVitoria() end
    end
  elseif ev == "char" then
    if k == "f" and not visivel[cy][cx] then bandeira[cy][cx] = not bandeira[cy][cx]
    elseif k == "q" then break end
  end
end
term.setBackgroundColor(colors.black)
term.setTextColor(colors.white)
term.clear()
term.setCursorPos(1, 1)
