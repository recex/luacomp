-- Relógio do mundo. Se houver um monitor conectado, usa ele. Ctrl+T para sair.
local mon = peripheral.find("monitor")
local old
if mon then
  mon.setTextScale(1)
  old = term.redirect(mon)
end

local function draw()
  local w, h = term.getSize()
  term.setBackgroundColor(colors.black)
  term.clear()
  local time = textutils.formatTime(os.time(), false)
  local day = "Dia " .. os.day()
  term.setTextColor(colors.lime)
  term.setCursorPos(math.max(1, math.floor((w - #time) / 2) + 1), math.floor(h / 2))
  term.write(time)
  term.setTextColor(colors.lightGray)
  term.setCursorPos(math.max(1, math.floor((w - #day) / 2) + 1), math.floor(h / 2) + 1)
  term.write(day)
end

local ok, err = pcall(function()
  while true do
    draw()
    sleep(0.5)
  end
end)
if old then term.redirect(old) end
if not ok and err ~= "Terminated" then printError(err) end
