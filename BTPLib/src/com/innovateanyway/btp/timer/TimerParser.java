package com.innovateanyway.btp.timer;

import java.io.IOException;
import java.util.ArrayList;

import org.xml.sax.Attributes;
import org.xmlpull.v1.XmlSerializer;

import com.innovateanyway.btp.responder.TriggerResponder;
import com.innovateanyway.btp.responder.ack.AckResponderParser;
import com.innovateanyway.btp.responder.notification.NotificationResponderParser;
import com.innovateanyway.btp.responder.script.ScriptResponderParser;
import com.innovateanyway.btp.responder.toast.ToastResponderParser;
import com.innovateanyway.btp.service.plugin.settings.BasePluginParser;
import com.innovateanyway.btp.service.plugin.settings.PluginParser;
import com.innovateanyway.btp.service.plugin.settings.PluginSettings;
import com.innovateanyway.btp.trigger.TriggerData;

import android.sax.Element;
import android.sax.EndElementListener;
import android.sax.StartElementListener;

public final class TimerParser {
	public static void registerListeners(Element root,PluginParser.NewItemCallback callback,Object obj,TriggerData current_trigger,TimerData current_timer) {
		Element timer = root.getChild(BasePluginParser.TAG_TIMER);
		//Element timer = timers.getChild(BasePluginParser.TAG_TIMER);
		timer.setElementListener(new TimerElementListener(callback,current_timer));
		
		AckResponderParser.registerListeners(timer, obj, current_timer, current_trigger);
		ToastResponderParser.registerListeners(timer, obj, current_trigger, current_timer);
		NotificationResponderParser.registerListeners(timer, obj, current_trigger, current_timer);
		ScriptResponderParser.registerListeners(timer, obj, current_trigger, current_timer);
		
	}

	public static void saveTimerToXML(XmlSerializer out, TimerData timer) throws IllegalArgumentException, IllegalStateException, IOException {
		//not implemented yet. simple serialization routine.
		out.startTag("", BasePluginParser.TAG_TIMER);
		//out.startTag("", BasePluginParser.TAG_TIMER);
		out.attribute("", BasePluginParser.ATTR_TIMERNAME, timer.getName());
		out.attribute("", BasePluginParser.ATTR_ORDINAL, timer.getOrdinal().toString());
		out.attribute("", BasePluginParser.ATTR_SECONDS, timer.getSeconds().toString());
		out.attribute("", BasePluginParser.ATTR_REPEAT, (timer.isRepeat()) ? "true" : "false");
		out.attribute("", BasePluginParser.ATTR_PLAYING, (timer.isPlaying()) ? "true" : "false");
		for(TriggerResponder r : timer.getResponders()){
			r.saveResponderToXML(out);
		}
		out.endTag("", BasePluginParser.TAG_TIMER);
	}
}
