-- CC: Parking activity log.
-- Connect the computer to your parking machines (directly or with wired modems),
-- optionally attach a monitor, then run: parking_monitor

local monitor = peripheral.find("monitor")
local out = monitor or term.current()
if monitor then monitor.setTextScale(0.5) end

local function log(text)
  local previous = term.redirect(out)
  print(textutils.formatTime(os.time(), true) .. " " .. text)
  term.redirect(previous)
end

local function totalEarned()
  local total = 0
  for _, station in ipairs({ peripheral.find("parking_payment") }) do
    total = total + station.getTotalEarned()
  end
  return total
end

log("Parking monitor started. Earned so far: " .. totalEarned())

while true do
  local event = { os.pullEvent() }
  local name = event[1]

  if name == "parking_ticket_issued" then
    local _, _, lot, ticket, player = table.unpack(event)
    log("IN   #" .. ticket .. " " .. player .. " " .. lot)
  elseif name == "parking_payment" then
    local _, _, lot, ticket, amount, player = table.unpack(event)
    log("PAID #" .. ticket .. " " .. player .. " " .. amount .. " em. Total " .. totalEarned())
  elseif name == "parking_exit" then
    local _, _, lot, ticket, player = table.unpack(event)
    log("OUT  #" .. ticket .. " " .. player .. " " .. lot)
  elseif name == "parking_rejected" then
    local _, _, lot, reason, player = table.unpack(event)
    log("STOP " .. player .. " (" .. reason .. ")")
  end
end
