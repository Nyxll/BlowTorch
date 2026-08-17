/*
 * Copyright (C) Dan Block 2013
 */
package com.innovateanyway.btp.service;

import com.innovateanyway.btp.service.IConnectionBinderCallback;
import com.innovateanyway.btp.service.ILauncherCallback;
import com.innovateanyway.btp.service.IWindowCallback;
import com.innovateanyway.btp.button.SlickButtonData;
import com.innovateanyway.btp.settings.ColorSetSettings;
import com.innovateanyway.btp.trigger.TriggerData;
import com.innovateanyway.btp.responder.notification.NotificationResponder;
import com.innovateanyway.btp.responder.ack.AckResponder;
import com.innovateanyway.btp.responder.toast.ToastResponder;
import com.innovateanyway.btp.timer.TimerData;
import com.innovateanyway.btp.timer.TimerProgress;
import com.innovateanyway.btp.alias.AliasData;
import com.innovateanyway.btp.service.plugin.settings.ListOption;
import com.innovateanyway.btp.service.plugin.settings.SettingsGroup;
import com.innovateanyway.btp.service.plugin.settings.BooleanOption;
import com.innovateanyway.btp.service.plugin.settings.EncodingOption;
import com.innovateanyway.btp.service.plugin.settings.IntegerOption;
import com.innovateanyway.btp.service.plugin.settings.ColorOption;
import com.innovateanyway.btp.service.plugin.settings.FileOption;
import com.innovateanyway.btp.service.WindowToken;


interface IConnectionBinder {
	// ---- session / connection lifecycle ----
	List getConnections();
	void switchTo(String display);
	void registerCallback(IConnectionBinderCallback c,String host,int port,String display);
	void unregisterCallback(IConnectionBinderCallback c);
	void registerLauncherCallback(ILauncherCallback launcher);
	void unregisterLauncherCallback(ILauncherCallback launcher);
	void startNewConnection(String host,int port,String display);
	void initXfer();
	void endXfer();
	boolean isConnected();
	boolean isConnectedTo(String display);
	void sendData(in byte[] seq);
	void saveSettings();
	void setConnectionData(String host,int port,String display);
	List getSystemCommands();
	// ---- aliases ----
	AliasData getAlias(String key);
	AliasData getPluginAlias(String plugin,String key);
	Map getAliases();
	Map getPluginAliases(String currentPlugin);
	void setAliases(in Map map);
	void setPluginAliases(String plugin,in Map map);
	void deleteAlias(String key);
	void deletePluginAlias(String plugin,String key);
	void setAliasEnabled(boolean enabled,String key);
	void setPluginAliasEnabled(String plugin,boolean enabled,String key);
	void loadSettingsFromPath(String path);
	void exportSettingsToPath(String path);
	void resetSettings();
	// ---- triggers ----
	Map getTriggerData();
	Map getDirectionData();
	Map getPluginTriggerData(String id);
	void setDirectionData(in Map data);
	void newTrigger(in TriggerData data);
	void newPluginTrigger(String selectedPlugin,in TriggerData data);
	void updateTrigger(in TriggerData from,in TriggerData to);
	void updatePluginTrigger(String selectedPlugin,in TriggerData from,in TriggerData to);
	void deleteTrigger(String which);
	void deletePluginTrigger(String selectedPlugin,String which);
	TriggerData getTrigger(String pattern);
	TriggerData getPluginTrigger(String selectedPlugin,String pattern);

	boolean isKeepLast();
	
	
	void setDisplayDimensions(int rows,int cols);
	void reconnect(String str);
	// ---- timers ----
	Map getTimers();
	Map getPluginTimers(String plugin);
	TimerData getTimer(String ordinal);
	TimerData getPluginTimer(String plugin,String name);
	void deleteTimer(String name);
	void deletePluginTimer(String plugin,String name);
	void startTimer(String ordinal);
	void pauseTimer(String ordinal);
	void stopTimer(String ordinal);
	void startPluginTimer(String plugin,String ordinal);
	void pausePluginTimer(String plugin,String ordinal);
	void stopPluginTimer(String plugin,String ordinal);
	void updateTimer(in TimerData old,in TimerData newtimer);
	void updatePluginTimer(String plugin,in TimerData old,in TimerData newtimer);
	void addPluginTimer(String plugin,in TimerData newtimer);
	void addTimer(in TimerData newtimer);
	void removeTimer(in TimerData deltimer);
	int getNextTimerOrdinal();
	Map getTimerProgressWad();
	String getEncoding();
	String getConnectedTo();
	
	boolean isFullScreen();
	
	void setTriggerEnabled(boolean enabled,String key);
	String getConnectionDurationText(String display);
	void setPluginTriggerEnabled(String selectedPlugin,boolean enabled,String key);
	// ---- buttons ----
	void setButtonSetLocked(boolean locked,String key);
	boolean isButtonSetLocked(String key);
	boolean isButtonSetLockedMoveButtons(String key);
	boolean isButtonSetLockedNewButtons(String key);
	boolean isButtonSetLockedEditButtons(String key);
	// ---- windows ----
	WindowToken[] getWindowTokens();
	void registerWindowCallback(String displayName,String name,IWindowCallback callback);
	void unregisterWindowCallback(String name,IWindowCallback callback);
	// ---- plugins / settings ----
	String getScript(String plugin,String name);
	void reloadSettings();
	void pluginXcallS(String plugin,String function,String str);
	Map getPluginList();
	List getPluginsWithTriggers();
	SettingsGroup getSettings();
	SettingsGroup getPluginSettings(String plugin);
	void updateBooleanSetting(String key,boolean value);
	void updatePluginBooleanSetting(String plugin,String key,boolean value);
	void updateIntegerSetting(String key,int value);
	void updatePluginIntegerSetting(String plugin,String key,int value);
	void updateFloatSetting(String key,float value);
	void updatePluginFloatSetting(String plugin,String key,float value);
	void updateStringSetting(String key,String value);
	void updatePluginStringSetting(String plugin,String key,String value);
	void updateWindowBufferMaxValue(String plugin,String window,int amount);
	void closeConnection(String display);
	void windowShowing(boolean show);
	void dispatchLuaError(String message);
	void addLink(String path);
	void deletePlugin(String plugin);
	boolean setPluginEnabled(String plugin,boolean enabled);
	boolean isPluginEnabled(String plugin);
	List getPluginsWithAliases();
	List getPluginsWithTimers();
	boolean isLinkLoaded(String link);
	String getPluginPath(String plugin);
	void dispatchLuaText(String str);
	void callPluginFunction(String plugin,String function);
	boolean isPluginInstalled(String desired);
	void setShowRegexWarning(boolean state);
	String getPluginOption(String plugin, String key);
	// ---- GMCP ----
	/** Short GMCP modules status for Options / Manage modules. */
	String getGmcpModuleStatus();
	/** Module names seen from the server this session. */
	List getGmcpSeenModules();
	/** Re-send Core.Hello + Core.Supports.Set with current supports. */
	void renegotiateGmcp();
	// ---- MCP ----
	/** Short MCP status for Options / Manage packages. */
	String getMcpStatusHint();
	/** MCP package names seen this session. */
	List getMcpSeenPackages();
	/** Re-send mcp-negotiate-can for enabled packages. */
	void renegotiateMcp();
	/** Reply to MCP simpleedit with edited text. */
	void sendMcpSimpleEditSet(String reference, String type, String content);
	// ---- Mapper (service-process engine; UI pulls snapshot) ----
	/** JSON MudMap snapshot (+ recording/follow/opacity meta in wrapper). */
	String getMapperSnapshotJson();
	/** Ask the UI process to open/close/toggle/refresh mapper (1/2/3/4). */
	void requestMapperUi(int action);
	/** Like requestMapperUi but with a string payload (e.g. zoom action). */
	void requestMapperUiArg(int action, String arg);
	/** Consume the last UI arg set by requestMapperUiArg (UI process). */
	String takeMapperUiArg();
	// ---- mudstd.frame (protocol in the service; the window is in the UI) ----
	/** Consume queued frame events as JSON (see FrameEvent). Never null. */
	String takeFrameEvents();
	/** Every open image frame as open+image events, for a UI that was rebuilt. */
	String getOpenFramesJson();
	/** The player closed a frame's window: sends frame.closed reason "user". */
	boolean closeFrameByUser(String id);
	/** The frame's window measured itself: sends frame.resized. */
	void reportFrameSize(String id, int widthPx, int heightPx);
}