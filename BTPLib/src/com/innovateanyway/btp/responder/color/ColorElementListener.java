package com.innovateanyway.btp.responder.color;

import org.xml.sax.Attributes;

import com.innovateanyway.btp.responder.TriggerResponder;
import com.innovateanyway.btp.service.plugin.settings.BasePluginParser;
import com.innovateanyway.btp.service.plugin.settings.PluginSettings;
import com.innovateanyway.btp.timer.TimerData;
import com.innovateanyway.btp.trigger.TriggerData;

import android.sax.StartElementListener;
import android.sax.TextElementListener;

public class ColorElementListener implements TextElementListener{

	//PluginSettings settings = null;
	TriggerData current_trigger = null;
	//TimerData current_timer = null;
	//Object selector = null;
	
	public ColorElementListener(TriggerData current_trigger) {
		//this.settings = settings;
		//this.selector = selector;
		//this.current_timer = current_timer;
		this.current_trigger = current_trigger;
	}
	
	public void start(Attributes a) {
		ColorAction tmp = new ColorAction();
		if(a.getValue("","text") != null) {
			tmp.setColor(Integer.parseInt(a.getValue("","text")));
		}
		
		if(a.getValue("","background") != null) {
			tmp.setBackgroundColor(Integer.parseInt(a.getValue("","background")));
		}

		String fireType = a.getValue("", BasePluginParser.ATTR_FIRETYPE);
		if(fireType == null) fireType = "";
		if(fireType.equals(TriggerResponder.FIRE_WINDOW_OPEN)) {
			tmp.setFireType(TriggerResponder.FIRE_WHEN.WINDOW_OPEN);
		} else if (fireType.equals(TriggerResponder.FIRE_WINDOW_CLOSED)) {
			tmp.setFireType(TriggerResponder.FIRE_WHEN.WINDOW_CLOSED);
		} else if (fireType.equals(TriggerResponder.FIRE_ALWAYS)) {
			tmp.setFireType(TriggerResponder.FIRE_WHEN.WINDOW_BOTH);
		} else if (fireType.equals(TriggerResponder.FIRE_NEVER)) {
			tmp.setFireType(TriggerResponder.FIRE_WHEN.WINDOW_NEVER);
		} else {
			tmp.setFireType(TriggerResponder.FIRE_WHEN.WINDOW_BOTH);
		}

		current_trigger.getResponders().add(tmp.copy());
	}

	public void end(String body) {
		
	
	}

}
