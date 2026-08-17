package com.innovateanyway.btp.responder.notification;

import java.io.IOException;
import java.math.BigInteger;

import org.xml.sax.Attributes;
import org.xmlpull.v1.XmlSerializer;

import com.innovateanyway.btp.responder.TriggerResponder;
import com.innovateanyway.btp.responder.TriggerResponder.FIRE_WHEN;
import com.innovateanyway.btp.service.plugin.settings.BasePluginParser;
import com.innovateanyway.btp.service.plugin.settings.PluginSettings;
import com.innovateanyway.btp.timer.TimerData;
import com.innovateanyway.btp.trigger.TriggerData;

import android.sax.Element;
import android.sax.StartElementListener;

public final class NotificationResponderParser {
	public static void registerListeners(Element root,Object obj,TriggerData current_trigger,TimerData current_timer) {
		Element note = root.getChild(BasePluginParser.TAG_NOTIFICATIONRESPONDER);
		note.setStartElementListener(new NotificationElementListener(obj,current_trigger,current_timer));
	}
	
	public static void saveNotificationResponderToXML(XmlSerializer out,NotificationResponder r) throws IllegalArgumentException, IllegalStateException, IOException {
		out.startTag("", BasePluginParser.TAG_NOTIFICATIONRESPONDER);
		out.attribute("", BasePluginParser.ATTR_NOTIFICATIONTITLE,r.getTitle());
		out.attribute("", BasePluginParser.ATTR_NOTIFICATIONMESSAGE, r.getMessage());
		out.attribute("", BasePluginParser.ATTR_FIRETYPE, r.getFireType().getString() );
		if(r.isUseDefaultSound()) {
			out.attribute("", BasePluginParser.ATTR_USEDEFAULTSOUND, "true");
			out.attribute("", BasePluginParser.ATTR_SOUNDPATH, r.getSoundPath());
		} else {
			out.attribute("", BasePluginParser.ATTR_USEDEFAULTSOUND, "false");
		}
		
		if(r.isUseDefaultLight()) {
			out.attribute("", BasePluginParser.ATTR_USEDEFAULTLIGHT, "true");
			out.attribute("", BasePluginParser.ATTR_LIGHTCOLOR, Integer.toHexString(r.getColorToUse()));
		} else {
			out.attribute("", BasePluginParser.ATTR_USEDEFAULTLIGHT, "false");
		}
		
		if(r.isUseDefaultVibrate()) {
			out.attribute("", BasePluginParser.ATTR_USEDEFAULTVIBRATE, "true");
			out.attribute("", BasePluginParser.ATTR_VIBRATELENGTH, Integer.toString(r.getVibrateLength()));
		} else {
			out.attribute("", BasePluginParser.ATTR_USEDEFAULTVIBRATE, "false");
		}
		
		out.attribute("", BasePluginParser.ATTR_NEWNOTIFICATION, (r.isSpawnNewNotification()) ? "true" : "false");
		out.attribute("", BasePluginParser.ATTR_USEONGOING, (r.isUseOnGoingNotification()) ? "true" : "false");
		
		out.endTag("", BasePluginParser.TAG_NOTIFICATIONRESPONDER);
	}
}
