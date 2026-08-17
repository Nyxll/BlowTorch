package com.innovateanyway.btp.responder.toast;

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
import com.innovateanyway.btp.timer.TimerData;
import com.innovateanyway.btp.trigger.TriggerData;

@RunWith(RobolectricTestRunner.class)
public class ToastRoundTripTest {

	private ToastResponder roundTrip(ToastResponder in) throws Exception {
		StringWriter sw = new StringWriter();
		XmlSerializer out = Xml.newSerializer();
		out.setOutput(sw);
		out.startDocument("UTF-8", true);
		out.startTag("", "root");
		ToastResponderParser.saveToastResponderToXML(out, in);
		out.endTag("", "root");
		out.endDocument();

		TriggerData current_trigger = new TriggerData();
		TimerData current_timer = new TimerData();
		RootElement root = new RootElement("root");
		// selector = current_trigger so the listener routes into current_trigger.getResponders()
		ToastResponderParser.registerListeners(root, current_trigger, current_trigger, current_timer);

		SAXParserFactory spf = SAXParserFactory.newInstance();
		spf.setNamespaceAware(true);
		XMLReader reader = spf.newSAXParser().getXMLReader();
		reader.setContentHandler(root.getContentHandler());
		reader.parse(new InputSource(new StringReader(sw.toString())));

		return (ToastResponder) current_trigger.getResponders().get(0);
	}

	@Test
	public void toastResponderRoundTrips() throws Exception {
		ToastResponder in = new ToastResponder();
		in.setMessage("hello $1");
		in.setDelay(1);
		in.setFireType(FIRE_WHEN.WINDOW_CLOSED);
		ToastResponder out = roundTrip(in);
		assertEquals(in, out);
	}

	@Test
	public void toastResponderRoutesToTimerWhenSelectorIsTimer() throws Exception {
		StringWriter sw = new StringWriter();
		XmlSerializer xmlOut = Xml.newSerializer();
		xmlOut.setOutput(sw);
		xmlOut.startDocument("UTF-8", true);
		xmlOut.startTag("", "root");
		ToastResponder in = new ToastResponder();
		in.setMessage("timer toast");
		ToastResponderParser.saveToastResponderToXML(xmlOut, in);
		xmlOut.endTag("", "root");
		xmlOut.endDocument();

		TriggerData current_trigger = new TriggerData();
		TimerData current_timer = new TimerData();
		RootElement root = new RootElement("root");
		ToastResponderParser.registerListeners(root, current_timer, current_trigger, current_timer);

		SAXParserFactory spf = SAXParserFactory.newInstance();
		spf.setNamespaceAware(true);
		XMLReader reader = spf.newSAXParser().getXMLReader();
		reader.setContentHandler(root.getContentHandler());
		reader.parse(new InputSource(new StringReader(sw.toString())));

		assertEquals(0, current_trigger.getResponders().size());
		assertEquals(1, current_timer.getResponders().size());
	}
}
