package com.innovateanyway.btp.service.plugin.settings;

import org.junit.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * A real user's saved settings file has root element {@code <blowtorch>} from
 * before this migration; {@link VersionProbeParser} must keep accepting the
 * renamed {@code <btphoenix>} root without breaking that file. Bytes are
 * injected via {@link BasePluginParser#reuseDocumentBytes} so this runs on
 * pure JVM, without a Context (see {@link SettingsOptionXmlTest}).
 */
public class VersionProbeParserRootTagTest {

	@Test
	public void btphoenixRootIsCurrentVersion() throws Exception {
		String xml = "<?xml version='1.0' encoding='UTF-8' standalone='yes' ?>"
				+ "<btphoenix xmlversion=\"2\"></btphoenix>";
		VersionProbeParser parser = new VersionProbeParser("dummy", null);
		parser.reuseDocumentBytes(xml.getBytes(StandardCharsets.UTF_8));

		assertFalse(parser.isLegacy());
		assertEquals(2, parser.getVersionNumber());
	}

	@Test
	public void legacyRootIsStillDetected() throws Exception {
		String xml = "<root></root>";
		VersionProbeParser parser = new VersionProbeParser("dummy", null);
		parser.reuseDocumentBytes(xml.getBytes(StandardCharsets.UTF_8));

		assertTrue(parser.isLegacy());
	}
}
