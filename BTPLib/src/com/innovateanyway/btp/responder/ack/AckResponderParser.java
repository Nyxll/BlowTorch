package com.innovateanyway.btp.responder.ack;

import java.io.IOException;

import org.xml.sax.Attributes;
import org.xmlpull.v1.XmlSerializer;

import com.innovateanyway.btp.responder.TriggerResponder;
import com.innovateanyway.btp.responder.TriggerResponder.FIRE_WHEN;
import com.innovateanyway.btp.service.plugin.settings.BasePluginParser;
import com.innovateanyway.btp.service.plugin.settings.PluginParser;
import com.innovateanyway.btp.service.plugin.settings.PluginSettings;
import com.innovateanyway.btp.timer.TimerData;
import com.innovateanyway.btp.trigger.TriggerData;

import android.sax.Element;
import android.sax.StartElementListener;

public final class AckResponderParser {
	public static void registerListeners(Element root,Object obj,TimerData current_timer,TriggerData current_trigger) {
		Element ack = root.getChild(BasePluginParser.TAG_ACKRESPONDER);
		ack.setStartElementListener(new AckElementListener(obj,current_trigger,current_timer));
	}
	
	public static void saveResponderToXML(XmlSerializer out,AckResponder r) throws IllegalArgumentException, IllegalStateException, IOException {
		out.startTag("", BasePluginParser.TAG_ACKRESPONDER);
		out.attribute("", BasePluginParser.ATTR_ACKWITH, r.getAckWith());
		out.attribute("", BasePluginParser.ATTR_FIRETYPE, r.getFireType().getString());
		out.endTag("",BasePluginParser.TAG_ACKRESPONDER);
	}
}
