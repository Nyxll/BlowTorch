package com.innovateanyway.btp.service.function;

import com.innovateanyway.btp.service.Colorizer;
import com.innovateanyway.btp.service.Connection;

public class ReconnectCommand extends SpecialCommand {
	public ReconnectCommand() {
		this.commandName = "reconnect";
	}
	public Object execute(Object o,Connection c) {
		String msg = "\n" + Colorizer.getRedColor() + "Reconnecting . . ." + Colorizer.getWhiteColor() + "\n";
		c.sendDataToWindow(msg);
		c.startReconnect();
		return null;
	}
}
