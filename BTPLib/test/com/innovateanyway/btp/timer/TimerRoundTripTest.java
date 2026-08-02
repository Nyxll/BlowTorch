package com.innovateanyway.btp.timer;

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

import com.innovateanyway.btp.alias.AliasData;
import com.innovateanyway.btp.service.WindowToken;
import com.innovateanyway.btp.service.plugin.settings.PluginParser;
import com.innovateanyway.btp.trigger.TriggerData;

@RunWith(RobolectricTestRunner.class)
public class TimerRoundTripTest {

	private TimerData roundTrip(TimerData in) throws Exception {
		StringWriter sw = new StringWriter();
		XmlSerializer out = Xml.newSerializer();
		out.setOutput(sw);
		out.startDocument("UTF-8", true);
		out.startTag("", "root");
		TimerParser.saveTimerToXML(out, in);
		out.endTag("", "root");
		out.endDocument();

		final TimerData[] loaded = new TimerData[1];
		RootElement root = new RootElement("root");
		TriggerData current_trigger = new TriggerData();
		TimerData current_timer = new TimerData();
		TimerParser.registerListeners(root, new PluginParser.NewItemCallback() {
			public void addAlias(String key, AliasData a) {}
			public void addTrigger(String key, TriggerData t) {}
			public void addTimer(String key, TimerData t) { loaded[0] = t; }
			public void addScript(String name, String body, boolean execute) {}
			public void addWindow(String name, WindowToken w) {}
		}, current_timer, current_trigger, current_timer);

		SAXParserFactory spf = SAXParserFactory.newInstance();
		spf.setNamespaceAware(true);
		XMLReader reader = spf.newSAXParser().getXMLReader();
		reader.setContentHandler(root.getContentHandler());
		reader.parse(new InputSource(new StringReader(sw.toString())));

		return loaded[0];
	}

	@Test
	public void ordinalRoundTrips() throws Exception {
		TimerData in = new TimerData();
		in.setName("timer1");
		in.setOrdinal(7);
		TimerData out = roundTrip(in);
		assertEquals(in, out);
	}
}
