package com.innovateanyway.btp.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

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
import android.widget.RelativeLayout;

import com.innovateanyway.btp.alias.AliasData;
import com.innovateanyway.btp.service.plugin.settings.PluginParser.NewItemCallback;
import com.innovateanyway.btp.timer.TimerData;
import com.innovateanyway.btp.trigger.TriggerData;

@RunWith(RobolectricTestRunner.class)
public class WindowTokenRoundTripTest {

	private WindowToken roundTrip(WindowToken in) throws Exception {
		StringWriter sw = new StringWriter();
		XmlSerializer out = Xml.newSerializer();
		out.setOutput(sw);
		out.startDocument("UTF-8", true);
		out.startTag("", "root");
		WindowTokenParser.saveToXml(out, in);
		out.endTag("", "root");
		out.endDocument();

		WindowToken currentWindow = new WindowToken();
		final WindowToken[] captured = new WindowToken[1];
		RootElement root = new RootElement("root");
		android.sax.Element window = root.getChild("window");
		WindowTokenParser.registerListeners(window, currentWindow, new NewItemCallback() {
			public void addAlias(String key, AliasData a) { }
			public void addTrigger(String key, TriggerData t) { }
			public void addTimer(String key, TimerData t) { }
			public void addScript(String name, String body, boolean execute) { }
			public void addWindow(String name, WindowToken w) {
				captured[0] = w;
			}
		});

		SAXParserFactory spf = SAXParserFactory.newInstance();
		spf.setNamespaceAware(true);
		XMLReader reader = spf.newSAXParser().getXMLReader();
		reader.setContentHandler(root.getContentHandler());
		reader.parse(new InputSource(new StringReader(sw.toString())));

		return captured[0];
	}

	private void assertWindowEquals(WindowToken in, WindowToken out) {
		assertEquals(in.getName(), out.getName());
		assertEquals(in.getId(), out.getId());
		assertEquals(in.getScriptName(), out.getScriptName());
		assertEquals(in.isBufferText(), out.isBufferText());

		String[] keys = {"hyperlinks_enabled", "hyperlink_mode", "hyperlink_color", "word_wrap",
				"color_option", "font_size", "line_extra", "buffer_size", "font_path"};
		for (String key : keys) {
			assertEquals("option " + key, in.getSettings().getOptionValue(key), out.getSettings().getOptionValue(key));
		}

		LayoutGroup inGroup = in.getLayouts().get(LayoutGroup.LAYOUT_TYPE.normal);
		LayoutGroup outGroup = out.getLayouts().get(LayoutGroup.LAYOUT_TYPE.normal);
		if (inGroup == null) {
			assertEquals(null, outGroup);
			return;
		}
		RelativeLayout.LayoutParams inLandscape = inGroup.getLandscapeParams();
		RelativeLayout.LayoutParams outLandscape = outGroup.getLandscapeParams();
		assertEquals(inLandscape.width, outLandscape.width);
		assertEquals(inLandscape.height, outLandscape.height);
		assertEquals(inLandscape.topMargin, outLandscape.topMargin);
		assertEquals(inLandscape.getRules()[RelativeLayout.ABOVE], outLandscape.getRules()[RelativeLayout.ABOVE]);

		RelativeLayout.LayoutParams inPortrait = inGroup.getPortraitParams();
		RelativeLayout.LayoutParams outPortrait = outGroup.getPortraitParams();
		assertEquals(inPortrait.width, outPortrait.width);
		assertEquals(inPortrait.height, outPortrait.height);
		assertEquals(inPortrait.topMargin, outPortrait.topMargin);
		assertEquals(inPortrait.leftMargin, outPortrait.leftMargin);
		assertEquals(inPortrait.getRules()[RelativeLayout.ALIGN_PARENT_BOTTOM], outPortrait.getRules()[RelativeLayout.ALIGN_PARENT_BOTTOM]);
	}

	@Test
	public void windowTokenRoundTripsWithDefaults() throws Exception {
		WindowToken in = new WindowToken();
		in.setName("mainDisplay");
		WindowToken out = roundTrip(in);
		assertWindowEquals(in, out);
		assertNull(out.getScriptName());
	}

	@Test
	public void windowTokenRoundTripsWithNonDefaults() throws Exception {
		WindowToken in = new WindowToken();
		in.setName("customWindow");
		in.setId(42);
		in.setScriptName("myscript.lua");
		in.setBufferText(true);

		LayoutGroup normal = new LayoutGroup();
		normal.setType(LayoutGroup.LAYOUT_TYPE.normal);
		normal.getLandscapeParams().width = 200;
		normal.getLandscapeParams().height = RelativeLayout.LayoutParams.WRAP_CONTENT;
		normal.getLandscapeParams().addRule(RelativeLayout.ABOVE, 55);
		normal.getLandscapeParams().topMargin = 5;
		normal.getPortraitParams().width = RelativeLayout.LayoutParams.FILL_PARENT;
		normal.getPortraitParams().height = 300;
		normal.getPortraitParams().leftMargin = 8;
		normal.getPortraitParams().addRule(RelativeLayout.ALIGN_PARENT_BOTTOM, -1);
		in.getLayouts().put(LayoutGroup.LAYOUT_TYPE.normal, normal);

		in.getSettings().updateBoolean("hyperlinks_enabled", false);
		in.getSettings().updateInteger("hyperlink_mode", 1);
		in.getSettings().updateInteger("hyperlink_color", 0xFFFF0000);
		in.getSettings().updateBoolean("word_wrap", false);
		in.getSettings().updateInteger("color_option", 2);
		in.getSettings().updateInteger("font_size", 22);
		in.getSettings().updateInteger("line_extra", 5);
		in.getSettings().updateInteger("buffer_size", 500);
		in.getSettings().updateString("font_path", "sans serrif");

		WindowToken out = roundTrip(in);
		assertWindowEquals(in, out);
	}
}
