package com.innovateanyway.btp.trigger;

import static org.junit.Assert.assertEquals;

import java.io.StringReader;
import java.io.StringWriter;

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
import com.innovateanyway.btp.service.WindowToken;
import com.innovateanyway.btp.alias.AliasData;

@RunWith(RobolectricTestRunner.class)
public class TriggerRoundTripTest {

	private TriggerData roundTrip(TriggerData in) throws Exception {
		StringWriter sw = new StringWriter();
		XmlSerializer out = Xml.newSerializer();
		out.setOutput(sw);
		out.startDocument("UTF-8", true);
		out.startTag("", "root");
		TriggerParser.saveTriggerToXML(out, in);
		out.endTag("", "root");
		out.endDocument();

		final TriggerData[] loaded = new TriggerData[1];
		RootElement root = new RootElement("root");
		TriggerData current = new TriggerData();
		TriggerParser.registerListeners(root, new PluginParser.NewItemCallback() {
			public void addAlias(String key, AliasData a) {}
			public void addTrigger(String key, TriggerData t) { loaded[0] = t; }
			public void addTimer(String key, TimerData t) {}
			public void addScript(String name, String body, boolean execute) {}
			public void addWindow(String name, WindowToken w) {}
		}, current, current, new TimerData());

		SAXParserFactory spf = SAXParserFactory.newInstance();
		spf.setNamespaceAware(true);
		XMLReader reader = spf.newSAXParser().getXMLReader();
		reader.setContentHandler(root.getContentHandler());
		reader.parse(new InputSource(new StringReader(sw.toString())));

		return loaded[0];
	}

	@Test
	public void keepEvaluatingTrueRoundTrips() throws Exception {
		TriggerData in = new TriggerData();
		in.setName("trig");
		in.setPattern("foo");
		in.setKeepEvaluating(true);
		TriggerData out = roundTrip(in);
		assertEquals(in, out);
	}

	@Test
	public void keepEvaluatingFalseRoundTrips() throws Exception {
		TriggerData in = new TriggerData();
		in.setName("trig");
		in.setPattern("foo");
		in.setKeepEvaluating(false);
		TriggerData out = roundTrip(in);
		assertEquals(in, out);
	}
}
