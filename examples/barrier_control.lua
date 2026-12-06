-- Keyboard control for a parking barrier.
-- First right-click the barrier post with a Parking Wrench to turn computer control on.

local barrier = peripheral.find("parking_barrier")
if not barrier then error("No parking barrier connected", 0) end
if not barrier.isControlEnabled() then
  error("Turn on computer control with a Parking Wrench first", 0)
end

print("o = open once, h = hold open, r = release, c = close, q = quit")
while true do
  local _, key = os.pullEvent("char")
  if key == "o" then
    barrier.open()
  elseif key == "h" then
    barrier.setHeldOpen(true)
  elseif key == "r" then
    barrier.setHeldOpen(false)
  elseif key == "c" then
    if not barrier.close() then print("Cannot close: blocked or powered") end
  elseif key == "q" then
    break
  end
end
