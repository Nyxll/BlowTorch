package com.innovateanyway.btp.service;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Intent;
import android.os.IBinder;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.rule.ServiceTestRule;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileInputStream;

/** Drives a real StellarService/Connection through the production IConnectionBinder AIDL
 * surface to round-trip the button_window plugin's buttonsets (buttonserver.lua) through
 * real XML save+reload, on-device, against BTP_Free's actual default_settings.xml and Lua
 * assets. */
@RunWith(AndroidJUnit4.class)
public class ButtonRoundTripInstrumentedTest {

	private static final String DISPLAY = "buttontest";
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
				// briefly nulls out fields mid-transition; treat any exception from the
				// condition as "not ready yet" rather than a hard failure.
			}
			Thread.sleep(50);
		}
		fail(failMessage);
	}

	@Test
	public void buttonSetsRoundTripThroughRealConnection() throws Exception {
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

		waitUntil(new Condition() {
			public boolean isTrue() throws Exception {
				return service.getPluginSettings("button_window") != null;
			}
		}, "button_window plugin was never (initially) loaded");

		// Force a clean default state, since a prior test run may have persisted mutations
		// from this test to disk under this same display name. resetSettings() always
		// reloads from the bundled default_settings.xml raw resource (not the last-saved
		// file), so this is idempotent across runs regardless of what a prior run wrote.
		service.resetSettings();
		waitUntil(new Condition() {
			public boolean isTrue() throws Exception {
				return service.getPluginSettings("button_window") != null;
			}
		}, "button_window plugin was never reloaded after resetSettings()");
		service.saveSettings();

		// Confirm the real fixture's legacy attribute-based <buttonset>/<button> XML actually
		// parsed into the live Lua buttonsets table: the default set's "north" button.
		File baselineExport = new File(ApplicationProvider.getApplicationContext().getCacheDir(), "button_baseline_export.xml");
		service.exportSettingsToPath(baselineExport.getAbsolutePath());
		String baselineXml = readFile(baselineExport);
		assertTrue("default button set fixture data must be present after reset", baselineXml.contains("north"));

		// Round-trip: replace the "default" button set's contents via the real Lua entry point
		// (buttonserver.lua's saveButtons), persist, then force a reload. loadPlugins()
		// destroys and recreates the entire Plugin/LuaState from scratch on reload, so the
		// post-reload buttonsets state can only come from what was actually written to disk -
		// no sentinel-value trick is needed to rule out a stale live value surviving the reload.
		service.pluginXcallS("button_window", "saveButtons", "return {{x=1,y=2,label='RT',command='roundtrip-cmd'}}");
		service.saveSettings();
		service.reloadSettings();

		waitUntil(new Condition() {
			public boolean isTrue() throws Exception {
				return service.getPluginSettings("button_window") != null;
			}
		}, "button_window plugin was never reloaded after reloadSettings()");

		File roundTripExport = new File(ApplicationProvider.getApplicationContext().getCacheDir(), "button_roundtrip_export.xml");
		service.exportSettingsToPath(roundTripExport.getAbsolutePath());
		String roundTripXml = readFile(roundTripExport);
		assertTrue("button set mutation did not survive save+reload round trip", roundTripXml.contains("roundtrip-cmd"));
		assertFalse("stale pre-mutation button set must not survive reload", roundTripXml.contains("north"));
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
