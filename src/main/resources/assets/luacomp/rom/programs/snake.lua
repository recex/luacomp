-- Snake. Setas movem, Q sai.
local w, h = term.getSize()
math.randomseed(os.epoch("utc"))
local snake = { { x = math.floor(w / 2), y = math.floor(h / 2) } }
local dir, nextDir = { x = 1, y = 0 }, { x = 1, y = 0 }
local grow, score, food = 2, 0, nil

local function occupied(x, y)
  for _, s in ipairs(snake) do if s.x == x and s.y == y then return true end end
  return false
end

local function placeFood()
  repeat food = { x = math.random(1, w), y = math.random(2, h) } until not occupied(food.x, food.y)
end

local function cell(x, y, color)
  term.setBackgroundColor(color)
  term.setCursorPos(x, y)
  term.write(" ")
end

local function hud()
  term.setBackgroundColor(colors.gray)
  term.setTextColor(colors.white)
  term.setCursorPos(1, 1)
  term.write((" Snake  pontos: " .. score .. string.rep(" ", w)):sub(1, w))
end

term.setBackgroundColor(colors.black)
term.clear()
hud()
placeFood()
cell(food.x, food.y, colors.red)
cell(snake[1].x, snake[1].y, colors.lime)

local timer = os.startTimer(0.14)
while true do
  local ev, a = os.pullEvent()
  if ev == "key" then
    if a == keys.up and dir.y == 0 then nextDir = { x = 0, y = -1 }
    elseif a == keys.down and dir.y == 0 then nextDir = { x = 0, y = 1 }
    elseif a == keys.left and dir.x == 0 then nextDir = { x = -1, y = 0 }
    elseif a == keys.right and dir.x == 0 then nextDir = { x = 1, y = 0 }
    elseif a == keys.q then break end
  elseif ev == "timer" and a == timer then
    dir = nextDir
    local head = { x = snake[1].x + dir.x, y = snake[1].y + dir.y }
    local dead = head.x < 1 or head.x > w or head.y < 2 or head.y > h or occupied(head.x, head.y)
    if dead then
      term.setBackgroundColor(colors.black)
      term.setTextColor(colors.red)
      term.setCursorPos(math.floor(w / 2) - 4, math.floor(h / 2))
      term.write("GAME OVER")
      term.setTextColor(colors.white)
      sleep(1)
      break
    end
    table.insert(snake, 1, head)
    cell(head.x, head.y, colors.lime)
    if head.x == food.x and head.y == food.y then
      score = score + 1
      grow = grow + 2
      placeFood()
      cell(food.x, food.y, colors.red)
      hud()
    end
    if grow > 0 then
      grow = grow - 1
    else
      local tail = table.remove(snake)
      cell(tail.x, tail.y, colors.black)
    end
    timer = os.startTimer(math.max(0.05, 0.14 - score * 0.003))
  end
end

term.setBackgroundColor(colors.black)
term.setTextColor(colors.white)
term.clear()
term.setCursorPos(1, 1)
print("Pontuação final: " .. score)
