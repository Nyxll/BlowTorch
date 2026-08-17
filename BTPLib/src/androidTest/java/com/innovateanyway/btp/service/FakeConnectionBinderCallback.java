package com.innovateanyway.btp.service;

/** Minimal no-op IConnectionBinderCallback used to drive the real registerCallback()
 * connection-creation path from an instrumented test, without a real foreground UI. */
class FakeConnectionBinderCallback extends IConnectionBinderCallback.Stub {

	@Override public void dataIncoming(byte[] seq) { }
	@Override public void processedDataIncoming(CharSequence seq) { }
	@Override public void htmlDataIncoming(String html) { }
	@Override public void rawDataIncoming(byte[] raw) { }
	@Override public void rawBufferIncoming(byte[] incoming) { }
	@Override public void loadSettings() { }
	@Override public void displayXMLError(String error) { }
	@Override public void displaySaveError(String error) { }
	@Override public void displayPluginSaveError(String plugin, String error) { }
	@Override public void executeColorDebug(int arg) { }
	@Override public void invokeDirtyExit() { }
	@Override public void showMessage(String message, boolean longtime) { }
	@Override public void showDialog(String message) { }
	@Override public void launchUrl(String url) { }
	@Override public void showMcpSimpleEdit(String reference, String title, String type, String content) { }
	@Override public void doVisualBell() { }
	@Override public void setScreenMode(boolean fullscreen) { }
	@Override public void showKeyBoard(String txt, boolean popup, boolean add, boolean flush, boolean clear, boolean close) { }
	@Override public void inputBarSelectAll() { }
	@Override public void inputBarCopy() { }
	@Override public void inputBarPaste() { }
	@Override public void inputBarCut() { }
	@Override public void inputBarCursorToStart() { }
	@Override public void inputBarCursorToEnd() { }
	@Override public void inputBarCursorStep(int delta) { }
	@Override public void inputBarCursorVertical(int delta) { }
	@Override public void inputBarEditTools(int mode) { }
	@Override public void openScrollbackSearch(String query) { }
	@Override public void scrollbackSearchNav(int nav) { }
	@Override public void doDisconnectNotice(String display) { }
	@Override public void doLineBreak(int i) { }
	@Override public void reloadButtons(String setName) { }
	@Override public void clearAllButtons() { }
	@Override public void updateMaxVitals(int hp, int mana, int moves) { }
	@Override public void updateVitals(int hp, int mana, int moves) { }
	@Override public void updateEnemy(int hp) { }
	@Override public void updateVitals2(int hp, int mp, int maxhp, int maxmana, int enemy) { }
	@Override public void luaOmg(int stateIndex) { }
	@Override public void updateTriggerDebugString(String str) { }
	@Override public void switchTo(String connection) { }
	@Override public void reloadBuffer() { }
	@Override public void loadWindowSettings() { }
	@Override public void markWindowsDirty() { }
	@Override public void markSettingsDirty() { }
	@Override public void setKeepLast(boolean keep) { }
	@Override public void setGrowInputBar(boolean grow) { }
	@Override public void setOrientation(int orientation) { }
	@Override public void setKeepScreenOn(boolean value) { }
	@Override public void setUseFullscreenEditor(boolean value) { }
	@Override public void setUseSuggestions(boolean value) { }
	@Override public void setCompatibilityMode(boolean value) { }
	@Override public void setRegexWarning(boolean value) { }
	@Override public void mapperUi(int action) { }
	@Override public void extraTextUi(int action) { }
	@Override public void frameUi(int action) { }
}
