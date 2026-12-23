-- KEYS[1] = rate limit key
-- ARGV[1] = max attempts
-- ARGV[2] = window in seconds

local current = redis.call('GET', KEYS[1])
if current == false then
    redis.call('SET', KEYS[1], 1, 'EX', ARGV[2]);
    return 1;
end

current = tonumber(current)
if current >= tonumber(ARGV[1]) then
    return 0
end

redis.call('INCR', KEYS[1])
return current+1;