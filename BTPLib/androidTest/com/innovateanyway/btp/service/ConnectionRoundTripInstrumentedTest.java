package com.innovateanyway.btp.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.fail;

import android.content.Intent;
import android.os.IBinder;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.rule.ServiceTestRule;

import com.innovateanyway.btp.service.plugin.settings.BooleanOption;
import com.innovateanyway.btp.service.plugin.settings.SettingsGroup;
import com.innovateanyway.btp.speedwalk.DirectionData;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileInputStream;
import java.util.HashMap;
import java.util.Map;

/** Drives a real StellarService/Connection/ConnectionSetttingsParser/PluginParser through the
 * production IConnectionBinder AIDL surface to round-trip DirectionData, ScriptData, and the
 * generic Option/SettingsGroup hierarchy (root plugin and a regular plugin) through real XML
 * save+reload, on-device. */
@RunWith(AndroidJUnit4.class)
public class ConnectionRoundTripInstrumentedTest {

	private static final String DISPLAY = "tier2test";
	private static final long TIMEOUT_MS = 5000;

	@Rule
	public final ServiceTestRule serviceRule = new ServiceTestRule();

	private interface Condition {
		boolean isTrue() throws Exception;
	}

	private static void waitUntil(Condition c, String failMessage) throws Exception {
		long deadline = System.currentTimeMillis() + TIMEOUT_MS;
		while (System.currentTimeMillis() < deadline) {
			try {
				if (c.isTrue()) {
					return;
				}
			} catch (Exception e) {
				// Settings reload/reset runs async on the Connection's own handler thread and
				// briefly nulls out fields (e.g. mSettings) mid-transition; treat any exception
				// from the condition as "not ready yet" rather than a hard failure.
			}
			Thread.sleep(50);
		}
		fail(failMessage);
	}

	@Test
	public void directionDataScriptAndOptionsRoundTripThroughRealConnection() throws Exception {
		Intent intent = new Intent(ApplicationProvider.getApplicationContext(), StellarService.class);
		IBinder rawBinder = serviceRule.bindService(intent);
		final IConnectionBinder service = IConnectionBinder.Stub.asInterface(rawBinder);

		FakeConnectionBinderCallback callback = new FakeConnectionBinderCallback("example.com", 4000, DISPLAY);
		service.registerCallback(callback, "example.com", 4000, DISPLAY);

		waitUntil(new Condition() {
			public boolean isTrue() throws Exception {
				return service.isConnectedTo(DISPLAY);
			}
		}, "Connection was never created");

		// isConnectedTo() only proves the Connection object exists in the service's map, not that
		// its own initial settings load (also async) has populated mSettings yet - wait for that
		// too before touching direction data.
		waitUntil(new Condition() {
			public boolean isTrue() throws Exception {
				return service.getDirectionData() != null;
			}
		}, "Initial settings were never loaded");

		// Force a clean default state, since a prior test run may have persisted mutations
		// from this test to disk under this same display name. resetSettings() is dispatched
		// asynchronously on the Connection's own handler, and "testwest" is also the fixture's
		// pristine baseline value - so without a sentinel, this wait could pass merely because
		// the live state already happened to match, before resetSettings() actually ran, letting
		// the test proceed while resetSettings() (and its own trailing save) is still pending and
		// can later clobber a subsequent explicit save.
		DirectionData preResetSentinel = new DirectionData();
		preResetSentinel.setDirection("w");
		preResetSentinel.setCommand("sentinel-pre-reset");
		preResetSentinel.setReverse("sentinel-pre-reset-reverse");
		HashMap<String, DirectionData> preResetSentinelMap = new HashMap<String, DirectionData>();
		preResetSentinelMap.put("w", preResetSentinel);
		service.setDirectionData(preResetSentinelMap);
		service.resetSettings();
		waitUntil(new Condition() {
			public boolean isTrue() throws Exception {
				DirectionData w = (DirectionData) service.getDirectionData().get("w");
				return w != null && "testwest".equals(w.getCommand()) && "e".equals(w.getReverse());
			}
		}, "resetSettings() never restored the default fixture state");

		// resetSettings() itself finishes with its own async trailing save of the just-reset
		// defaults (same handler dispatch, but a few instructions after the live state above
		// becomes visible). Commit the default state to disk ourselves via a synchronous call so
		// the round-trip save below is not racing against that trailing save.
		service.saveSettings();

		// DirectionData: confirm real parse of the fixture, then round-trip a mutation through save+reload.
		Map initialDirections = service.getDirectionData();
		DirectionData west = (DirectionData) initialDirections.get("w");
		assertNotNull(west);
		assertEquals("testwest", west.getCommand());
		assertEquals("e", west.getReverse());

		DirectionData newWest = new DirectionData();
		newWest.setDirection("w");
		newWest.setCommand("roundtrip-west");
		newWest.setReverse("roundtrip-reverse");
		HashMap<String, DirectionData> updated = new HashMap<String, DirectionData>();
		updated.put("w", newWest);
		service.setDirectionData(updated);
		service.saveSettings();

		// Overwrite the live in-memory value with a sentinel before reloading, so the check below
		// can only pass if reloadSettings() genuinely re-read "roundtrip-west" from disk, not
		// because setDirectionData()'s synchronous live mutation is still sitting there unchanged.
		DirectionData sentinel = new DirectionData();
		sentinel.setDirection("w");
		sentinel.setCommand("sentinel-pre-reload");
		sentinel.setReverse("sentinel-pre-reload-reverse");
		HashMap<String, DirectionData> sentinelMap = new HashMap<String, DirectionData>();
		sentinelMap.put("w", sentinel);
		service.setDirectionData(sentinelMap);
		service.reloadSettings();

		waitUntil(new Condition() {
			public boolean isTrue() throws Exception {
				DirectionData w = (DirectionData) service.getDirectionData().get("w");
				return w != null && "roundtrip-west".equals(w.getCommand()) && "roundtrip-reverse".equals(w.getReverse());
			}
		}, "DirectionData did not survive save+reload round trip");

		// ScriptData: confirm real parse, then confirm write+reread reproduces it unchanged.
		// The script text itself is unchanged across this reload, so checking it alone can't prove
		// reloadSettings() actually completed - it'd pass just as well on stale pre-reload state.
		// Overwrite DirectionData "w" with a sentinel AFTER the save (so disk still holds
		// "roundtrip-west"), so the wait below can only pass once reloadSettings() has genuinely
		// re-read it back from disk.
		assertEquals("return 42", service.getScript("placeholder", "testscript"));
		service.saveSettings();
		DirectionData scriptSentinel = new DirectionData();
		scriptSentinel.setDirection("w");
		scriptSentinel.setCommand("sentinel-pre-script-reload");
		scriptSentinel.setReverse("sentinel-pre-script-reload-reverse");
		HashMap<String, DirectionData> scriptSentinelMap = new HashMap<String, DirectionData>();
		scriptSentinelMap.put("w", scriptSentinel);
		service.setDirectionData(scriptSentinelMap);
		service.reloadSettings();
		waitUntil(new Condition() {
			public boolean isTrue() throws Exception {
				DirectionData w = (DirectionData) service.getDirectionData().get("w");
				boolean reloaded = w != null && "roundtrip-west".equals(w.getCommand()) && "roundtrip-reverse".equals(w.getReverse());
				return reloaded && "return 42".equals(service.getScript("placeholder", "testscript"));
			}
		}, "ScriptData did not survive save+reload round trip");

		// Root Option/SettingsGroup (ConnectionSettingsPlugin): mutate, save, reload.
		BooleanOption keepLast = (BooleanOption) service.getSettings().findOptionByKey("keep_last");
		assertEquals(Boolean.FALSE, keepLast.getValue());
		service.updateBooleanSetting("keep_last", true);
		service.saveSettings();
		// Force the live value back to false before reloading, so observing true afterward can
		// only mean reloadSettings() genuinely re-read it from disk.
		service.updateBooleanSetting("keep_last", false);
		service.reloadSettings();
		waitUntil(new Condition() {
			public boolean isTrue() throws Exception {
				BooleanOption opt = (BooleanOption) service.getSettings().findOptionByKey("keep_last");
				return Boolean.TRUE.equals(opt.getValue());
			}
		}, "Root option keep_last did not survive save+reload round trip");

		// Sparse-XML regression check: gmcp_supports and bell_display at their documented
		// defaults must be omitted from the exported XML. dumpOptions() had two bugs here: the
		// gmcp_supports default comparison had a stray trailing '"]"' that always mismatched, and
		// a missing break after bell_display fell through into auto_reconnect's check - both
		// caused the default value to be written anyway.
		service.updateStringSetting("gmcp_supports", "\"char 1\"");
		service.updateBooleanSetting("bell_display", false);
		File exportFile = new File(ApplicationProvider.getApplicationContext().getCacheDir(), "sparse_export_test.xml");
		service.exportSettingsToPath(exportFile.getAbsolutePath());
		String exportedXml = readFile(exportFile);
		assertFalse("default gmcp_supports must not be written to exported XML", exportedXml.contains("key=\"gmcp_supports\""));
		assertFalse("default bell_display must not be written to exported XML", exportedXml.contains("key=\"bell_display\""));

		// The keep_last wait above only proves the root settings were reassigned; mPluginMap is
		// cleared and repopulated later in the same reload dispatch, so wait for it separately
		// before touching plugin settings.
		waitUntil(new Condition() {
			public boolean isTrue() throws Exception {
				return service.getPluginSettings("placeholder") != null;
			}
		}, "Plugin settings were never (re)loaded");

		// Plugin-level Option/SettingsGroup (generic Plugin via PluginParser): mutate, save, reload.
		SettingsGroup pluginSettings = service.getPluginSettings("placeholder");
		BooleanOption testFlag = (BooleanOption) pluginSettings.findOptionByKey("test_flag");
		assertEquals(Boolean.FALSE, testFlag.getValue());
		service.updatePluginBooleanSetting("placeholder", "test_flag", true);
		service.saveSettings();
		// Force the live value back to false before reloading, so observing true afterward can
		// only mean reloadSettings() genuinely re-read it from disk.
		service.updatePluginBooleanSetting("placeholder", "test_flag", false);
		service.reloadSettings();
		waitUntil(new Condition() {
			public boolean isTrue() throws Exception {
				BooleanOption opt = (BooleanOption) service.getPluginSettings("placeholder").findOptionByKey("test_flag");
				return opt != null && Boolean.TRUE.equals(opt.getValue());
			}
		}, "Plugin option test_flag did not survive save+reload round trip");
	}

	private static String readFile(File file) throws Exception {
		FileInputStream in = new FileInputStream(file);
		try {
			byte[] buf = new byte[(int) file.length()];
			int total = 0;
			while (total < buf.length) {
				int read = in.read(buf, total, buf.length - total);
				if (read < 0) {
					break;
				}
				total += read;
			}
			return new String(buf, 0, total, "UTF-8");
		} finally {
			in.close();
		}
	}
}
