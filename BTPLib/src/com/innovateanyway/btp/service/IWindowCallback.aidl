/*
 * Copyright (C) Dan Block 2013
 */
package com.innovateanyway.btp.service;

/**
 * Service -> UI. Must stay oneway: Android's cached-app freezer suspends the UI
 * process shortly after backgrounding, and a synchronous transaction into a frozen
 * process gets killed rather than queued, forcing a redraw/splash when the player
 * returns. A oneway interface cannot declare a return value or an out/inout
 * parameter, which is what keeps every call here async.
 */
oneway interface IWindowCallback {
	void rawDataIncoming(in byte[] raw);
	void resetWithRawDataIncoming(in byte[] raw);
	void redraw();
	void shutdown();
	void xcallS(String function,String str);
	void xcallB(String function,in byte[] raw);
	void clearText();
	void updateSetting(String key,String value);
	void setEncoding(String value);
}
