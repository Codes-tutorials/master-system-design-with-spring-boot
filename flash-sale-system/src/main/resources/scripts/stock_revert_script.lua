if (redis.call('exists', KEYS[1]) == 1) then
    redis.call('incr', KEYS[1]);
    return 1;
end
return -1;
