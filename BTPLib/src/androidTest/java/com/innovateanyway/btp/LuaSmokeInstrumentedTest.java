package com.innovateanyway.btp;

import static org.junit.Assert.assertEquals;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.keplerproject.luajava.LuaState;
import org.keplerproject.luajava.LuaStateFactory;

@RunWith(AndroidJUnit4.class)
public class LuaSmokeInstrumentedTest
{
	@Test
	public void luaJitRunsOnDevice() throws Exception
	{
		LuaState L = LuaStateFactory.newLuaState();
		try
		{
			int result = L.LdoString("return 1+1");
			assertEquals(0, result);
			assertEquals(2.0, L.toNumber(-1), 0.0);
		}
		finally
		{
			L.close();
		}
	}
}
