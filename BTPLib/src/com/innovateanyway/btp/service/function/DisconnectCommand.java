package com.innovateanyway.btp.service.function;

import com.innovateanyway.btp.service.Colorizer;
import com.innovateanyway.btp.service.Connection;

public class DisconnectCommand extends SpecialCommand {
	
	public DisconnectCommand() {
		this.commandName = "disconnect";
	}
	public Object execute(Object o,Connection c) {
		String msg = "\n" + Colorizer.getRedColor() + "Disconnected." + Colorizer.getWhiteColor() + "\n";
		c.sendDataToWindow(msg);
		c.disconnectByUser();
		return null;
	}
}
