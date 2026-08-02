package com.innovateanyway.btp.alias;

import static org.junit.Assert.assertEquals;

import java.io.StringReader;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.Map;

import javax.xml.parsers.SAXParserFactory;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.xml.sax.InputSource;
import org.xml.sax.XMLReader;
import org.xmlpull.v1.XmlSerializer;

import android.sax.RootElement;
import android.util.Xml;

import com.innovateanyway.btp.service.plugin.settings.PluginParser;
import com.innovateanyway.btp.timer.TimerData;
import com.innovateanyway.btp.trigger.TriggerData;
import com.innovateanyway.btp.service.WindowToken;

@RunWith(RobolectricTestRunner.class)
public class AliasRoundTripTest {

	private AliasData roundTrip(AliasData in) throws Exception {
		StringWriter sw = new StringWriter();
		XmlSerializer out = Xml.newSerializer();
		out.setOutput(sw);
		out.startDocument("UTF-8", true);
		out.startTag("", "root");
		out.startTag("", "aliases");
		AliasParser.saveAliasToXML(out, in);
		out.endTag("", "aliases");
		out.endTag("", "root");
		out.endDocument();

		final Map<String, AliasData> loaded = new HashMap<String, AliasData>();
		RootElement root = new RootElement("root");
		AliasData current = new AliasData();
		AliasParser.registerListeners(root, new PluginParser.NewItemCallback() {
			public void addAlias(String key, AliasData a) { loaded.put(key, a); }
			public void addTrigger(String key, TriggerData t) {}
			public void addTimer(String key, TimerData t) {}
			public void addScript(String name, String body, boolean execute) {}
			public void addWindow(String name, WindowToken w) {}
		}, current);

		// android.util.Xml.parse(String, ContentHandler) needs a native Expat parser
		// Robolectric doesn't shadow; drive the same ContentHandler with the JDK's SAX parser instead.
		SAXParserFactory spf = SAXParserFactory.newInstance();
		spf.setNamespaceAware(true);
		XMLReader reader = spf.newSAXParser().getXMLReader();
		reader.setContentHandler(root.getContentHandler());
		reader.parse(new InputSource(new StringReader(sw.toString())));

		return loaded.values().iterator().next();
	}

	@Test
	public void enabledAliasRoundTrips() throws Exception {
		AliasData in = new AliasData("^foo$", "bar", true);
		AliasData out = roundTrip(in);
		assertEquals(in, out);
	}

	@Test
	public void disabledAliasRoundTrips() throws Exception {
		AliasData in = new AliasData("^foo$", "bar", false);
		AliasData out = roundTrip(in);
		assertEquals(in, out);
	}
}
