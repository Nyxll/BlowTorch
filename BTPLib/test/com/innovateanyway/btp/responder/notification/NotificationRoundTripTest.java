package com.innovateanyway.btp.responder.notification;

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
public class NotificationRoundTripTest {

	private NotificationResponder roundTrip(NotificationResponder in) throws Exception {
		StringWriter sw = new StringWriter();
		XmlSerializer out = Xml.newSerializer();
		out.setOutput(sw);
		out.startDocument("UTF-8", true);
		out.startTag("", "root");
		NotificationResponderParser.saveNotificationResponderToXML(out, in);
		out.endTag("", "root");
		out.endDocument();

		TriggerData current_trigger = new TriggerData();
		TimerData current_timer = new TimerData();
		RootElement root = new RootElement("root");
		NotificationResponderParser.registerListeners(root, current_trigger, current_trigger, current_timer);

		SAXParserFactory spf = SAXParserFactory.newInstance();
		spf.setNamespaceAware(true);
		XMLReader reader = spf.newSAXParser().getXMLReader();
		reader.setContentHandler(root.getContentHandler());
		reader.parse(new InputSource(new StringReader(sw.toString())));

		return (NotificationResponder) current_trigger.getResponders().get(0);
	}

	@Test
	public void notificationResponderRoundTripsWithDefaultsOff() throws Exception {
		NotificationResponder in = new NotificationResponder();
		in.setMessage("custom $1");
		in.setTitle("custom title");
		in.setFireType(FIRE_WHEN.WINDOW_CLOSED);
		in.setUseDefaultSound(false);
		in.setUseDefaultLight(false);
		in.setUseDefaultVibrate(false);
		in.setSpawnNewNotification(false);
		in.setUseOnGoingNotification(true);
		NotificationResponder out = roundTrip(in);
		assertEquals(in, out);
	}

	@Test
	public void notificationResponderRoundTripsWithDefaultsOn() throws Exception {
		NotificationResponder in = new NotificationResponder();
		in.setMessage("custom $1");
		in.setTitle("custom title");
		in.setUseDefaultSound(true);
		in.setSoundPath("/sdcard/sound.mp3");
		in.setUseDefaultLight(true);
		in.setColorToUse(0xFF00FF00);
		in.setUseDefaultVibrate(true);
		in.setVibrateLength(3);
		NotificationResponder out = roundTrip(in);
		assertEquals(in, out);
	}

	@Test
	public void notificationResponderRoutesToTimerWhenSelectorIsTimer() throws Exception {
		StringWriter sw = new StringWriter();
		XmlSerializer xmlOut = Xml.newSerializer();
		xmlOut.setOutput(sw);
		xmlOut.startDocument("UTF-8", true);
		xmlOut.startTag("", "root");
		NotificationResponder in = new NotificationResponder();
		in.setMessage("timer notification");
		NotificationResponderParser.saveNotificationResponderToXML(xmlOut, in);
		xmlOut.endTag("", "root");
		xmlOut.endDocument();

		TriggerData current_trigger = new TriggerData();
		TimerData current_timer = new TimerData();
		RootElement root = new RootElement("root");
		NotificationResponderParser.registerListeners(root, current_timer, current_trigger, current_timer);

		SAXParserFactory spf = SAXParserFactory.newInstance();
		spf.setNamespaceAware(true);
		XMLReader reader = spf.newSAXParser().getXMLReader();
		reader.setContentHandler(root.getContentHandler());
		reader.parse(new InputSource(new StringReader(sw.toString())));

		assertEquals(0, current_trigger.getResponders().size());
		assertEquals(1, current_timer.getResponders().size());
	}
}
