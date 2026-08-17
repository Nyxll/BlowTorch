package com.innovateanyway.btp.responder.script;

import java.io.IOException;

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

public class ScriptResponderParser {
	public static void registerListeners(Element root,Object obj,TriggerData current_trigger,TimerData current_timer) {
		Element script = root.getChild(BasePluginParser.TAG_SCRIPTRESPONDER);
		script.setStartElementListener(new ScriptElementListener(obj,current_trigger,current_timer));
	}
	
	public static void saveScriptResponderToXML(XmlSerializer out,ScriptResponder r) throws IllegalArgumentException, IllegalStateException, IOException {
		out.startTag("", BasePluginParser.TAG_SCRIPTRESPONDER);
		out.attribute("", BasePluginParser.ATTR_FUNCTION, r.getFunction());
		out.attribute("", BasePluginParser.ATTR_FIRETYPE, r.getFireType().getString());
		out.endTag("", BasePluginParser.TAG_SCRIPTRESPONDER);
	}
}
