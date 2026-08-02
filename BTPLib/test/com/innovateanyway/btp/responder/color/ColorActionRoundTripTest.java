package com.innovateanyway.btp.responder.color;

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
public class ColorActionRoundTripTest {

	private ColorAction roundTrip(ColorAction in) throws Exception {
		StringWriter sw = new StringWriter();
		XmlSerializer out = Xml.newSerializer();
		out.setOutput(sw);
		out.startDocument("UTF-8", true);
		out.startTag("", "root");
		ColorActionParser.saveColorActionToXML(out, in);
		out.endTag("", "root");
		out.endDocument();

		TriggerData current_trigger = new TriggerData();
		RootElement root = new RootElement("root");
		ColorActionParser.registerListeners(root, current_trigger);

		SAXParserFactory spf = SAXParserFactory.newInstance();
		spf.setNamespaceAware(true);
		XMLReader reader = spf.newSAXParser().getXMLReader();
		reader.setContentHandler(root.getContentHandler());
		reader.parse(new InputSource(new StringReader(sw.toString())));

		return (ColorAction) current_trigger.getResponders().get(0);
	}

	@Test
	public void colorActionRoundTrips() throws Exception {
		ColorAction in = new ColorAction();
		in.setColor(42);
		in.setBackgroundColor(17);
		in.setFireType(FIRE_WHEN.WINDOW_CLOSED);
		ColorAction out = roundTrip(in);
		assertEquals(in, out);
	}
}
