// The shared game tests include simulations (snakes hunting for many seconds of game time across
// whole levels). In the browser they take longer than Mocha's 2 s default per test, so allow 30 s.
config.client = config.client || {};
config.client.mocha = config.client.mocha || {};
config.client.mocha.timeout = 30000;
