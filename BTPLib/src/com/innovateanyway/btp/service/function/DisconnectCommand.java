package com.innovateanyway.btp.service.function;

import java.io.UnsupportedEncodingException;

import android.os.RemoteException;

import com.innovateanyway.btp.service.Colorizer;
import com.innovateanyway.btp.service.Connection;

public class DisconnectCommand extends SpecialCommand {
	
	public DisconnectCommand() {
		this.commandName = "disconnect";
	}
	public Object execute(Object o,Connection c) {
		
		
		//myhandler.sendEmptyMessage(MESSAGE_DODISCONNECT);
		String msg = "\n" + Colorizer.getRedColor() + "Disconnected." + Colorizer.getWhiteColor() + "\n";
		c.sendDataToWindow(msg);
		return null;
	}
}
