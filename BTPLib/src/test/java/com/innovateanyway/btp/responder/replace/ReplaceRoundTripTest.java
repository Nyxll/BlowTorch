package com.innovateanyway.btp.responder.replace;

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

import com.innovateanyway.btp.responder.TriggerResponder.FIRE_WHEN;
import com.innovateanyway.btp.trigger.TriggerData;

@RunWith(RobolectricTestRunner.class)
public class ReplaceRoundTripTest {

	private ReplaceResponder roundTrip(ReplaceResponder in) throws Exception {
		StringWriter sw = new StringWriter();
		XmlSerializer out = Xml.newSerializer();
		out.setOutput(sw);
		out.startDocument("UTF-8", true);
		out.startTag("", "root");
		ReplaceParser.saveReplaceResponderToXML(out, in);
		out.endTag("", "root");
		out.endDocument();

		TriggerData current_trigger = new TriggerData();
		RootElement root = new RootElement("root");
		ReplaceParser.registerListeners(root, current_trigger);

		SAXParserFactory spf = SAXParserFactory.newInstance();
		spf.setNamespaceAware(true);
		XMLReader reader = spf.newSAXParser().getXMLReader();
		reader.setContentHandler(root.getContentHandler());
		reader.parse(new InputSource(new StringReader(sw.toString())));

		return (ReplaceResponder) current_trigger.getResponders().get(0);
	}

	@Test
	public void replaceResponderRoundTripsWithDefaults() throws Exception {
		ReplaceResponder in = new ReplaceResponder();
		in.setWith("");
		ReplaceResponder out = roundTrip(in);
		assertEquals(in, out);
	}

	@Test
	public void replaceResponderRoundTripsWithRetarget() throws Exception {
		ReplaceResponder in = new ReplaceResponder();
		in.setWith("replacement text");
		in.setRetarget("otherwindow");
		in.setFireType(FIRE_WHEN.WINDOW_CLOSED);
		ReplaceResponder out = roundTrip(in);
		assertEquals(in, out);
	}
}
