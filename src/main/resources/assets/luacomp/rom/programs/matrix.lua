-- Chuva de código. Ctrl+T para sair.
local w, h = term.getSize()
math.randomseed(os.epoch("utc"))
local drops = {}
local trail = 8
local glyphs = "abcdefghijklmnopqrstuvwxyz0123456789@#$%&*+=<>"

term.setBackgroundColor(colors.black)
term.clear()
local function glyph() local i = math.random(1, #glyphs) return glyphs:sub(i, i) end

while true do
  for x = 1, w do
    local y = drops[x]
    if y then
      if y <= h then
        term.setCursorPos(x, y)
        term.setTextColor(colors.white)
        term.write(glyph())
      end
      if y - 1 >= 1 and y - 1 <= h then
        term.setCursorPos(x, y - 1)
        term.setTextColor(colors.lime)
        term.write(glyph())
      end
      if y - 3 >= 1 and y - 3 <= h then
        term.setCursorPos(x, y - 3)
        term.setTextColor(colors.green)
        term.write(glyph())
      end
      if y - trail >= 1 and y - trail <= h then
        term.setCursorPos(x, y - trail)
        term.write(" ")
      end
      drops[x] = y + 1
      if y - trail > h then drops[x] = nil end
    elseif math.random() < 0.04 then
      drops[x] = 1
    end
  end
  sleep(0.06)
end
