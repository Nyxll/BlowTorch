package com.innovateanyway.btp.launcher;

import static org.junit.Assert.assertEquals;

import java.io.StringReader;

import javax.xml.parsers.SAXParserFactory;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.xml.sax.InputSource;
import org.xml.sax.XMLReader;

import android.sax.RootElement;

@RunWith(RobolectricTestRunner.class)
public class LauncherSettingsRoundTripTest {

	private LauncherSettings roundTrip(LauncherSettings in) throws Exception {
		String xml = LauncherSettings.writeXml(in);

		LauncherSettings out = new LauncherSettings();
		RootElement root = new RootElement("root");
		LauncherSAXParser.registerListeners(root, out, new MudConnection());

		SAXParserFactory spf = SAXParserFactory.newInstance();
		spf.setNamespaceAware(true);
		XMLReader reader = spf.newSAXParser().getXMLReader();
		reader.setContentHandler(root.getContentHandler());
		reader.parse(new InputSource(new StringReader(xml)));

		return out;
	}

	@Test
	public void launcherSettingsRoundTripsWithNoConnections() throws Exception {
		LauncherSettings in = new LauncherSettings();
		in.setCurrentVersion("v1.2.3");

		LauncherSettings out = roundTrip(in);

		assertEquals(in.getCurrentVersion(), out.getCurrentVersion());
		assertEquals(0, out.getList().size());
	}

	@Test
	public void launcherSettingsRoundTripsWithConnections() throws Exception {
		LauncherSettings in = new LauncherSettings();
		in.setCurrentVersion("v1.2.3");

		MudConnection aard = new MudConnection();
		aard.setDisplayName("Aardwolf");
		aard.setHostName("aardmud.org");
		aard.setPortString("23");
		aard.setLastPlayed("07-31-2026 10:00am");

		MudConnection other = new MudConnection();
		other.setDisplayName("OtherMud");
		other.setHostName("other.example.com");
		other.setPortString("4000");
		other.setLastPlayed("07-30-2026 9:00pm");

		in.getList().put(aard.getDisplayName(), aard);
		in.getList().put(other.getDisplayName(), other);

		LauncherSettings out = roundTrip(in);

		assertEquals(in.getCurrentVersion(), out.getCurrentVersion());
		assertEquals(in.getList().size(), out.getList().size());
		assertEquals(aard, out.getList().get("Aardwolf"));
		assertEquals(other, out.getList().get("OtherMud"));
	}
}
