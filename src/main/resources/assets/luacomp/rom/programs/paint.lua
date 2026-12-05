-- Editor de pixels. Setas movem, Espaço pinta, 0-9 e A-F escolhem a cor,
-- X limpa, S salva em um arquivo, Q sai.  Uso: paint [arquivo]
local path = ({ ... })[1]
local w, h = term.getSize()
local canvas = {}
local cx, cy, color = 1, 1, colors.white
local order = { colors.white, colors.orange, colors.magenta, colors.lightBlue, colors.yellow, colors.lime,
  colors.pink, colors.gray, colors.lightGray, colors.cyan, colors.purple, colors.blue, colors.brown,
  colors.green, colors.red, colors.black }
local height = h - 2

if path and fs.exists(shell.resolve(path)) then
  local img = paintutils.loadImage(shell.resolve(path))
  if img then
    for y, row in ipairs(img) do
      canvas[y] = {}
      for x, c in ipairs(row) do if c ~= 0 then canvas[y][x] = c end end
    end
  end
end

local function redraw()
  term.setBackgroundColor(colors.black)
  term.clear()
  for y = 1, height do
    for x = 1, w do
      local c = canvas[y] and canvas[y][x]
      if c then paintutils.drawPixel(x, y, c) end
    end
  end
  term.setBackgroundColor(colors.gray)
  term.setCursorPos(1, h - 1)
  term.write(string.rep(" ", w))
  for i, c in ipairs(order) do
    term.setCursorPos(i * 2 - 1, h - 1)
    term.setBackgroundColor(c)
    term.write(i == (function() for j, v in ipairs(order) do if v == color then return j end end end)() and "[]" or "  ")
  end
  term.setBackgroundColor(colors.black)
  term.setTextColor(colors.white)
  term.setCursorPos(1, h)
  term.write("Setas mover  Espaco pintar  1-9 A-F cor  X limpar  S salvar  Q sair")
  term.setCursorPos(cx, cy)
  term.setCursorBlink(true)
end

local function save()
  local name = path
  if not name then
    term.setCursorPos(1, h)
    term.write(string.rep(" ", w))
    term.setCursorPos(1, h)
    write("Nome do arquivo: ")
    name = read()
    if name == "" then return end
  end
  local lines = {}
  local last = 0
  for y = 1, height do if canvas[y] and next(canvas[y]) then last = y end end
  for y = 1, last do
    local row = {}
    for x = 1, w do
      local c = canvas[y] and canvas[y][x]
      row[x] = c and colors.toBlit(c) or " "
    end
    lines[y] = table.concat(row):gsub("%s+$", "")
  end
  local f = fs.open(shell.resolve(name), "w")
  if f then f.write(table.concat(lines, "\n")) f.close() end
  path = name
end

redraw()
while true do
  local ev, k = os.pullEvent()
  if ev == "key" then
    if k == keys.left then cx = math.max(1, cx - 1)
    elseif k == keys.right then cx = math.min(w, cx + 1)
    elseif k == keys.up then cy = math.max(1, cy - 1)
    elseif k == keys.down then cy = math.min(height, cy + 1)
    elseif k == keys.space then
      canvas[cy] = canvas[cy] or {}
      canvas[cy][cx] = color
    elseif k == keys.backspace or k == keys.delete then
      if canvas[cy] then canvas[cy][cx] = nil end
    elseif k == keys.x then canvas = {}
    elseif k == keys.s then save()
    elseif k == keys.q then break end
    redraw()
  elseif ev == "char" then
    local n = tonumber(k, 16)
    if n and n >= 0 and n < 16 then color = order[n + 1] redraw() end
  end
end
term.setBackgroundColor(colors.black)
term.setCursorBlink(false)
term.clear()
term.setCursorPos(1, 1)
